#!/usr/bin/env python3
"""
Kamus Offline Dictionary ETL Pipeline (Patched v2)
Builds a compact, indexed SQLite dictionary pack (`dict_full.db` + `dict_full.db.gz`
+ `manifest.json`) from open-source corpora:
  - Kaikki.org / Wiktionary JSONL or JSONL.GZ (CC BY-SA 4.0)
  - WordNet Bahasa `wn-msa-all.tab` TSV (MIT) — strictly filtered to tags I / B
  - FreeDict TEI XML `eng-ind` / `ind-eng` (GPL / CC BY-SA) — short glosses & POS
  - Optional word frequency list & custom CSV for slang, idioms, and domain terms

Key fixes over v1:
  1. Extracts Indonesian (`id`) translations directly from Kaikki `translations`
     (both sense-level and entry-level), populating `short_gloss` & `Sense.translation`.
  2. Fixes English verb V2/V3 extraction when Kaikki tags shared forms with both
     `past` and `participle` (e.g., bought/made/walked), and filters archaic forms.
  3. Filters out Wiktionary inflection-stub (`form-of`/`alt-of`) and non-lexical
     entries while streaming to keep RAM low on the 3.2 GB Kaikki dump.
  4. Replaces length-biased fallback ranking with translation- and richness-aware
     scoring so common long words are never pruned when `--freq-list` is omitted.
  5. Reverse-bootstraps Indonesian -> English entries from EN->ID translations so
     bidirectional lookup and WordNet Bahasa synonyms work even without `kaikki-id`.

Pure Python 3 standard library — no external pip dependencies required.
"""

from __future__ import annotations

import argparse
import csv
import datetime
import gzip
import hashlib
import json
import os
import re
import sqlite3
import sys
import xml.etree.ElementTree as ET
from collections import defaultdict
from dataclasses import dataclass, field
from typing import Dict, Iterable, List, Optional, Set, TextIO, Tuple

# Separator characters mirroring Kotlin PackedSensesCodec
RS = "\u001e"  # record separator between senses
US = "\u001f"  # unit separator between fields
GS = "\u001d"  # group separator between examples

SCHEMA_VERSION = 1
MAX_SENSES_PER_ENTRY = 6
MAX_EXAMPLES_PER_SENSE = 2
MAX_RELATED_IDS = 12

ALLOWED_REGISTERS = {
    "slang": "slang",
    "informal": "informal",
    "colloquial": "informal",
    "formal": "formal",
    "idiom": "idiom",
    "idiomatic": "idiom",
    "figurative": "idiom",
    "computing": "tech",
    "software": "tech",
    "internet": "tech",
    "technology": "tech",
    "tech": "tech",
    "business": "business",
    "finance": "business",
    "commerce": "business",
    "economics": "business",
    "travel": "travel",
    "tourism": "travel",
    "transport": "travel",
    "aviation": "travel",
}

POS_MAP = {
    "noun": "n",
    "n": "n",
    "verb": "v",
    "v": "v",
    "adj": "adj",
    "adjective": "adj",
    "adv": "adv",
    "adverb": "adv",
    "prep": "prep",
    "preposition": "prep",
    "pron": "pron",
    "pronoun": "pron",
    "conj": "conj",
    "conjunction": "conj",
    "intj": "intj",
    "interjection": "intj",
    "phrase": "phr",
    "idiom": "phr",
    "prep_phrase": "phr",
    "adv_phrase": "phr",
    "proverb": "phr",
    "det": "det",
    "article": "det",
    "num": "num",
}

SKIP_POS = {
    "character",
    "symbol",
    "punct",
    "punctuation",
    "prefix",
    "suffix",
    "infix",
    "interfix",
    "circumfix",
    "affix",
    "combining_form",
    "morpheme",
    "letter",
    "romanization",
}

BAD_FORM_TAGS = {
    "table-tags",
    "inflection-template",
    "archaic",
    "obsolete",
    "dated",
    "rare",
    "nonstandard",
    "dialectal",
    "misspelling",
    "eye-dialect",
    "proscribed",
}

WHITESPACE_RE = re.compile(r"\s+")
HAS_LETTER_RE = re.compile(r"[a-zA-Z]")
CLEAN_ALPHA_RE = re.compile(r"^[a-zA-Z][a-zA-Z' -]*$")


def norm_word(text: str) -> str:
    return WHITESPACE_RE.sub(" ", text.strip().lower())


def clean_text(text: str, max_len: int = 240) -> str:
    t = WHITESPACE_RE.sub(" ", text.replace(RS, " ").replace(US, " ").replace(GS, " ")).strip()
    if len(t) > max_len:
        t = t[: max_len - 1].rstrip() + "…"
    return t


def open_text_maybe_gz(path: str) -> TextIO:
    if path.lower().endswith(".gz"):
        return gzip.open(path, "rt", encoding="utf-8", errors="ignore")
    return open(path, "r", encoding="utf-8", errors="ignore")


def dedupe_preserve(items: Iterable[str], limit: Optional[int] = None) -> List[str]:
    seen: Set[str] = set()
    out: List[str] = []
    for item in items:
        k = norm_word(item)
        if not k or k in seen:
            continue
        seen.add(k)
        out.append(item.strip())
        if limit is not None and len(out) >= limit:
            break
    return out


@dataclass
class Sense:
    definition: str
    translation: str
    examples: List[Tuple[str, str]] = field(default_factory=list)


@dataclass
class Entry:
    headword: str
    lang: int  # 0 = ID, 1 = EN
    pos: str
    short_gloss: str = ""
    freq_rank: int = 500_000
    in_freq_list: bool = False
    is_curated: bool = False
    has_translation: bool = False
    ipa: str = ""
    respelling: str = ""
    v1: Optional[str] = None
    v2: Optional[str] = None
    v3: Optional[str] = None
    v_ing: Optional[str] = None
    v_s: Optional[str] = None
    senses: List[Sense] = field(default_factory=list)
    synonyms: Set[str] = field(default_factory=set)
    antonyms: Set[str] = field(default_factory=set)
    registers: Set[str] = field(default_factory=set)
    inflections: List[Tuple[str, str, str]] = field(default_factory=list)  # (surface, tag, note)


def encode_senses(senses: List[Sense]) -> str:
    blocks = []
    for s in senses[:MAX_SENSES_PER_ENTRY]:
        ex_str = GS.join(
            f"{clean_text(src, 180)}{US}{clean_text(dst, 180)}"
            for src, dst in s.examples[:MAX_EXAMPLES_PER_SENSE]
        )
        blocks.append(f"{clean_text(s.definition, 240)}{US}{clean_text(s.translation, 120)}{US}{ex_str}")
    return RS.join(blocks)


def map_pos(raw_pos: str) -> str:
    return POS_MAP.get(raw_pos.strip().lower(), raw_pos.strip().lower()[:6] or "n")


def load_frequency_ranks(path: Optional[str]) -> Dict[str, int]:
    """Optional TSV/CSV/TXT: word<tab>rank, word<space>count, or ordered word list."""
    ranks: Dict[str, int] = {}
    if not path or not os.path.exists(path):
        return ranks
    with open_text_maybe_gz(path) as f:
        for idx, line in enumerate(f, start=1):
            stripped = line.strip()
            if not stripped or stripped.startswith("#"):
                continue
            # Support tab/comma/semicolon or space-separated (e.g. FrequencyWords `word count`)
            parts = re.split(r"[\t,;\s]+", stripped)
            if not parts or not parts[0]:
                continue
            w = norm_word(parts[0])
            if not w:
                continue
            # Always use line position if second column looks like a descending frequency count
            ranks.setdefault(w, idx)
    print(f"[info] Loaded {len(ranks):,} frequency ranks from {path}")
    return ranks


def _extract_id_translations(trans_list: Optional[list]) -> List[str]:
    """Extract clean Indonesian translation terms from a Kaikki `translations` array."""
    if not trans_list:
        return []
    found: List[str] = []
    for tr in trans_list:
        if not isinstance(tr, dict):
            continue
        code = str(tr.get("code") or tr.get("lang_code") or "").lower()
        lang_name = str(tr.get("lang") or "").lower()
        if code != "id" and lang_name != "indonesian":
            continue
        word = str(tr.get("word") or "").strip()
        if not word or len(word) > 64:
            continue
        if any(ch in word for ch in ("\n", "\r", "\t")):
            continue
        found.append(clean_text(word, 64))
    return dedupe_preserve(found, limit=6)


def _extract_id_translations_by_sense(trans_list: Optional[list]) -> Tuple[Dict[str, List[str]], List[str]]:
    """Group entry-level Kaikki Indonesian translations by sense gloss hint + flat list."""
    by_sense: Dict[str, List[str]] = defaultdict(list)
    flat: List[str] = []
    if not trans_list:
        return by_sense, flat
    for tr in trans_list:
        if not isinstance(tr, dict):
            continue
        code = str(tr.get("code") or tr.get("lang_code") or "").lower()
        lang_name = str(tr.get("lang") or "").lower()
        if code != "id" and lang_name != "indonesian":
            continue
        word = str(tr.get("word") or "").strip()
        if not word or len(word) > 64 or any(ch in word for ch in ("\n", "\r", "\t")):
            continue
        cleaned = clean_text(word, 64)
        flat.append(cleaned)
        sense_hint = norm_word(str(tr.get("sense") or ""))
        if sense_hint:
            by_sense[sense_hint].append(cleaned)
    return by_sense, dedupe_preserve(flat, limit=8)


def _match_sense_translation(gloss_text: str, by_sense: Dict[str, List[str]]) -> List[str]:
    """Match an entry-level translation sense hint against a sense gloss via token overlap."""
    if not by_sense:
        return []
    g_norm = norm_word(gloss_text)
    if g_norm in by_sense:
        return dedupe_preserve(by_sense[g_norm], limit=3)
    g_tokens = {tok for tok in re.findall(r"[a-z]{3,}", g_norm)}
    if not g_tokens:
        return []
    best_score = 0
    best_words: List[str] = []
    for hint, words in by_sense.items():
        h_tokens = {tok for tok in re.findall(r"[a-z]{3,}", hint)}
        if not h_tokens:
            continue
        overlap = len(g_tokens & h_tokens)
        if overlap > best_score:
            best_score = overlap
            best_words = words
    return dedupe_preserve(best_words, limit=3) if best_score >= 1 else []


def parse_kaikki_jsonl(
    path: str,
    target_lang: int,
    entries: Dict[Tuple[str, int], Entry],
    freq_ranks: Dict[str, int],
    max_entries: int,
    en_to_id_pairs: Dict[str, List[Tuple[str, str]]],
) -> None:
    if not os.path.exists(path):
        print(f"[warn] Kaikki file not found: {path}", file=sys.stderr)
        return
    lang_code = "en" if target_lang == 1 else "id"
    lines_read = 0
    kept = 0
    skipped_stubs = 0
    with_id_tr = 0

    with open_text_maybe_gz(path) as f:
        for line in f:
            lines_read += 1
            if lines_read % 200_000 == 0:
                print(
                    f"[progress] Kaikki ({lang_code}): {lines_read:,} lines scanned, "
                    f"{len(entries):,} entries in memory, {with_id_tr:,} with ID translations..."
                )
            line = line.strip()
            if not line:
                continue
            try:
                obj = json.loads(line)
            except json.JSONDecodeError:
                continue

            obj_lang = str(obj.get("lang_code") or obj.get("lang") or "").lower()
            if target_lang == 1 and obj_lang not in ("en", "english"):
                continue
            if target_lang == 0 and obj_lang not in ("id", "indonesian"):
                continue

            raw_pos = str(obj.get("pos") or "n").strip().lower()
            if raw_pos in SKIP_POS:
                continue

            raw_head = str(obj.get("word") or "").strip()
            if not raw_head or len(raw_head) > 64 or not HAS_LETTER_RE.search(raw_head):
                continue
            if any(ch in raw_head for ch in ("\n", "\r", "\t")):
                continue

            nw = norm_word(raw_head)
            in_freq = nw in freq_ranks

            # Entry-level Indonesian translations (present in English Wiktionary dumps)
            by_sense_id, flat_id_tr = (
                _extract_id_translations_by_sense(obj.get("translations"))
                if target_lang == 1
                else ({}, [])
            )

            # RAM guard: drop proper names and long multi-word phrases unless common or translated
            if target_lang == 1 and raw_pos == "name" and not in_freq and not flat_id_tr:
                skipped_stubs += 1
                continue
            word_count = len(raw_head.split())
            if word_count > 3 and not in_freq and not flat_id_tr:
                skipped_stubs += 1
                continue

            senses_raw = obj.get("senses") or []
            parsed_senses: List[Sense] = []
            tags_seen: Set[str] = set()
            syns: Set[str] = set()
            ants: Set[str] = set()
            all_sense_id_tr: List[str] = list(flat_id_tr)

            for sr in senses_raw:
                s_tags = {str(t).lower() for t in (sr.get("tags") or [])}
                if s_tags & {"obsolete", "archaic", "misspelling", "eye-dialect"}:
                    continue
                # Skip pure inflection/alternative-spelling stubs (they belong in inflection_map)
                if (sr.get("form_of") or sr.get("alt_of") or "form-of" in s_tags or "alt-of" in s_tags):
                    continue

                for t in s_tags:
                    if t in ALLOWED_REGISTERS:
                        tags_seen.add(ALLOWED_REGISTERS[t])
                for topic in (sr.get("topics") or []):
                    tl = str(topic).lower()
                    if tl in ALLOWED_REGISTERS:
                        tags_seen.add(ALLOWED_REGISTERS[tl])

                glosses = sr.get("glosses") or sr.get("raw_glosses") or []
                gloss_text = clean_text(str(glosses[0]), 220) if glosses else ""
                if not gloss_text:
                    continue

                examples: List[Tuple[str, str]] = []
                for ex in (sr.get("examples") or []):
                    ex_text = clean_text(str(ex.get("text") or ""), 180)
                    ex_tr = clean_text(str(ex.get("translation") or ex.get("english") or ""), 180)
                    if ex_text:
                        examples.append((ex_text, ex_tr))
                    if len(examples) >= MAX_EXAMPLES_PER_SENSE:
                        break

                sense_tr = ""
                if target_lang == 1:
                    s_id_list = _extract_id_translations(sr.get("translations"))
                    if not s_id_list and by_sense_id:
                        s_id_list = _match_sense_translation(gloss_text, by_sense_id)
                    if s_id_list:
                        all_sense_id_tr.extend(s_id_list)
                        sense_tr = clean_text(", ".join(s_id_list[:3]), 120)
                else:
                    # For Indonesian Kaikki entries, the English Wiktionary gloss IS the English translation
                    sense_tr = clean_text(gloss_text, 120)

                parsed_senses.append(Sense(definition=gloss_text, translation=sense_tr, examples=examples))

                for s in (sr.get("synonyms") or []):
                    w = s.get("word") if isinstance(s, dict) else s
                    if w:
                        syns.add(norm_word(str(w)))
                for a in (sr.get("antonyms") or []):
                    w = a.get("word") if isinstance(a, dict) else a
                    if w:
                        ants.add(norm_word(str(w)))

                if len(parsed_senses) >= MAX_SENSES_PER_ENTRY:
                    break

            if not parsed_senses:
                skipped_stubs += 1
                continue

            unique_id_tr = dedupe_preserve(all_sense_id_tr, limit=6)
            if target_lang == 1 and unique_id_tr:
                with_id_tr += 1
                top_id_gloss = clean_text(", ".join(unique_id_tr[:3]), 96)
                if not parsed_senses[0].translation:
                    parsed_senses[0].translation = top_id_gloss
                for id_term in unique_id_tr[:4]:
                    en_to_id_pairs[norm_word(id_term)].append((raw_head, map_pos(raw_pos)))
            else:
                top_id_gloss = ""

            pos = map_pos(raw_pos)
            key = (nw, target_lang)
            entry = entries.get(key)
            if entry is None:
                rank = freq_ranks.get(nw, 500_000)
                short_g = (
                    top_id_gloss
                    if (target_lang == 1 and top_id_gloss)
                    else clean_text(parsed_senses[0].definition, 80)
                )
                entry = Entry(
                    headword=raw_head,
                    lang=target_lang,
                    pos=pos,
                    short_gloss=short_g,
                    freq_rank=rank,
                    in_freq_list=in_freq,
                    has_translation=bool(top_id_gloss) if target_lang == 1 else True,
                )
                entries[key] = entry
                kept += 1
            else:
                if target_lang == 1 and top_id_gloss and not entry.has_translation:
                    entry.short_gloss = top_id_gloss
                    entry.has_translation = True

            # Sounds / IPA (prefer standard US/UK IPA if available)
            if not entry.ipa:
                fallback_ipa = ""
                for snd in (obj.get("sounds") or []):
                    ipa = snd.get("ipa")
                    if not ipa:
                        continue
                    snd_tags = {str(t).lower() for t in (snd.get("tags") or [])}
                    if snd_tags & {"us", "general-american", "received-pronunciation", "uk"}:
                        entry.ipa = clean_text(str(ipa), 64)
                        break
                    if not fallback_ipa:
                        fallback_ipa = clean_text(str(ipa), 64)
                if not entry.ipa and fallback_ipa:
                    entry.ipa = fallback_ipa

            # Merge senses, synonyms, antonyms, registers
            for s in parsed_senses:
                if len(entry.senses) >= MAX_SENSES_PER_ENTRY:
                    break
                entry.senses.append(s)
            entry.synonyms.update(syns)
            entry.antonyms.update(ants)
            entry.registers.update(tags_seen)

            for s in (obj.get("synonyms") or []):
                w = s.get("word") if isinstance(s, dict) else s
                if w:
                    entry.synonyms.add(norm_word(str(w)))
            for a in (obj.get("antonyms") or []):
                w = a.get("word") if isinstance(a, dict) else a
                if w:
                    entry.antonyms.add(norm_word(str(w)))

            # Inflections & English verb forms (V1, V2, V3, V-ing, V-s)
            verb_v2: Optional[str] = None
            verb_v3: Optional[str] = None
            verb_v2_v3_shared: Optional[str] = None

            for fm in (obj.get("forms") or []):
                surface = str(fm.get("form") or "").strip()
                if not surface or surface == "-" or len(surface) > 64:
                    continue
                ftags = {str(t).lower() for t in (fm.get("tags") or [])}
                if ftags & BAD_FORM_TAGS:
                    continue
                snorm = norm_word(surface)
                if not snorm or snorm == nw:
                    continue
                if target_lang == 1 and pos == "v":
                    if "past" in ftags and "participle" in ftags:
                        # In Wiktionary, ["participle", "past"] often denotes both V2 and V3
                        if not verb_v3:
                            verb_v3 = surface
                        if not verb_v2_v3_shared:
                            verb_v2_v3_shared = surface
                        entry.inflections.append((snorm, "V3", f"Past participle of {entry.headword}"))
                    elif "past" in ftags:
                        if not verb_v2:
                            verb_v2 = surface
                        entry.inflections.append((snorm, "V2", f"Past tense of {entry.headword}"))
                    elif "participle" in ftags and "present" in ftags:
                        entry.v_ing = entry.v_ing or surface
                        entry.inflections.append((snorm, "V-ing", f"Present participle of {entry.headword}"))
                    elif "third-person" in ftags and "singular" in ftags:
                        entry.v_s = entry.v_s or surface
                        entry.inflections.append((snorm, "V-s", f"3rd person singular of {entry.headword}"))
                elif "plural" in ftags:
                    entry.inflections.append((snorm, "plural", f"Plural of {entry.headword}"))
                elif target_lang == 0:
                    label = next(iter(ftags), "affix")
                    entry.inflections.append((snorm, label[:16], f"Bentuk dari {entry.headword}"))

            if target_lang == 1 and pos == "v":
                entry.v1 = entry.v1 or entry.headword
                if verb_v2 and not entry.v2:
                    entry.v2 = verb_v2
                if verb_v3 and not entry.v3:
                    entry.v3 = verb_v3
                # Fill shared V2/V3 (e.g., regular -ed verbs or bought/made)
                if not entry.v2 and verb_v2_v3_shared:
                    entry.v2 = verb_v2_v3_shared
                elif not entry.v3 and entry.v2 and entry.v2.endswith("ed"):
                    entry.v3 = entry.v2

    print(
        f"[info] Parsed Kaikki ({lang_code}): {kept:,} entries kept "
        f"(skipped {skipped_stubs:,} stubs/proper-names, {with_id_tr:,} EN entries got Kaikki ID translations; "
        f"will cap to {max_entries:,})."
    )

def parse_freedict_tei(
    path: str,
    src_lang: int,
    entries: Dict[Tuple[str, int], Entry],
    freq_ranks: Dict[str, int],
    en_to_id_pairs: Dict[str, List[Tuple[str, str]]],
) -> None:
    """Enrich concise 1-line `short_gloss` and translations from FreeDict TEI XML."""
    if not path or not os.path.exists(path):
        print(f"[warn] FreeDict file not found: {path}", file=sys.stderr)
        return
    tree = ET.parse(path)
    root = tree.getroot()
    ns = {"tei": "http://www.tei-c.org/ns/1.0"}
    added = 0
    enriched = 0

    for ent in root.findall(".//tei:entry", ns) or root.findall(".//entry"):
        orth_el = ent.find(".//tei:orth", ns)
        if orth_el is None:
            orth_el = ent.find(".//orth")
        if orth_el is None or not orth_el.text:
            continue
        hw = orth_el.text.strip()
        if not hw or len(hw) > 64:
            continue
        nw = norm_word(hw)

        pos_el = ent.find(".//tei:gramGrp/tei:pos", ns)
        if pos_el is None:
            pos_el = ent.find(".//pos")
        pos = map_pos(pos_el.text) if (pos_el is not None and pos_el.text) else "n"

        quotes = dedupe_preserve(
            [
                q.text.strip()
                for q in (ent.findall(".//tei:cit[@type='trans']/tei:quote", ns) or ent.findall(".//quote"))
                if q.text and q.text.strip()
            ],
            limit=5,
        )
        if not quotes:
            continue

        short_gloss = clean_text(", ".join(quotes[:3]), 96)
        if src_lang == 1:
            for id_term in quotes[:4]:
                en_to_id_pairs[norm_word(id_term)].append((hw, pos))

        key = (nw, src_lang)
        if key in entries:
            existing = entries[key]
            # Prefer concise FreeDict gloss for 1-line display, or fill if missing
            if not existing.has_translation:
                existing.short_gloss = short_gloss
                existing.has_translation = True
            elif len(short_gloss) < len(existing.short_gloss):
                existing.short_gloss = short_gloss
            if existing.senses and not existing.senses[0].translation:
                existing.senses[0].translation = short_gloss
            enriched += 1
        else:
            in_freq = nw in freq_ranks
            rank = freq_ranks.get(nw, 500_000)
            entries[key] = Entry(
                headword=hw,
                lang=src_lang,
                pos=pos,
                short_gloss=short_gloss,
                freq_rank=rank,
                in_freq_list=in_freq,
                has_translation=True,
                senses=[Sense(definition=short_gloss, translation=short_gloss)],
            )
            added += 1
    print(f"[info] FreeDict (lang={src_lang}): enriched={enriched:,}, added={added:,}")


def bootstrap_id_from_en_translations(
    en_to_id_pairs: Dict[str, List[Tuple[str, str]]],
    entries: Dict[Tuple[str, int], Entry],
) -> None:
    """
    Create or enrich Indonesian -> English (lang=0) entries by inverting verified
    EN->ID translations from Kaikki & FreeDict. Ensures ID search and WordNet Bahasa
    synonym linking work even if `--kaikki-id` / `--freedict-id-en` were not provided.
    """
    added = 0
    enriched = 0
    for id_norm, en_hits in en_to_id_pairs.items():
        if not id_norm or len(id_norm) > 48 or len(id_norm.split()) > 3:
            continue
        if not HAS_LETTER_RE.search(id_norm):
            continue
        en_words = dedupe_preserve([w for w, _ in en_hits], limit=6)
        if not en_words:
            continue
        short_gloss = clean_text(", ".join(en_words[:3]), 96)
        primary_pos = en_hits[0][1] or "n"
        key = (id_norm, 0)
        if key in entries:
            existing = entries[key]
            if not existing.short_gloss:
                existing.short_gloss = short_gloss
            existing.has_translation = True
            enriched += 1
        else:
            # More EN words mapping to this ID term = more common Indonesian word
            inferred_rank = max(10_000, 180_000 - len(en_words) * 15_000)
            entries[key] = Entry(
                headword=id_norm,
                lang=0,
                pos=primary_pos,
                short_gloss=short_gloss,
                freq_rank=inferred_rank,
                has_translation=True,
                senses=[Sense(definition=clean_text(", ".join(en_words), 220), translation=short_gloss)],
            )
            added += 1
    print(f"[info] Reverse EN->ID bootstrap: added={added:,} ID entries, enriched={enriched:,}")


def parse_wordnet_bahasa(
    path: str,
    entries: Dict[Tuple[str, int], Entry],
) -> None:
    """
    Parse WordNet Bahasa `wn-msa-all.tab`.
    STRICT FILTER: Keep ONLY rows where lang tag is 'I' (Indonesian) or 'B' (Both).
    Drop 'M' (Malay-only) and low-confidence rows.
    """
    if not path or not os.path.exists(path):
        print(f"[warn] WordNet Bahasa file not found: {path}", file=sys.stderr)
        return
    synset_words: Dict[str, List[str]] = defaultdict(list)
    kept_rows = 0
    with open_text_maybe_gz(path) as f:
        for line in f:
            if line.startswith("#") or not line.strip():
                continue
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 4:
                continue
            synset = parts[0].strip()
            lang_tag = parts[1].strip().upper()
            goodness = parts[2].strip().upper()
            lemma = parts[3].strip()
            if lang_tag not in ("I", "B"):
                continue
            # Keep verified / good rows (drop O/L/X/BAD low-accuracy rows)
            if goodness in ("O", "L", "X", "BAD"):
                continue
            lemma_clean = lemma.replace("_", " ").strip()
            if not lemma_clean or len(lemma_clean) > 64:
                continue
            synset_words[synset].append(norm_word(lemma_clean))
            kept_rows += 1

    linked = 0
    for words in synset_words.values():
        unique = list(dict.fromkeys(words))
        if len(unique) < 2:
            continue
        for w in unique:
            ent = entries.get((w, 0))
            if ent is not None:
                for peer in unique:
                    if peer != w:
                        ent.synonyms.add(peer)
                linked += 1
    print(f"[info] WordNet Bahasa: kept_rows={kept_rows:,}, entries_linked={linked:,}")


def parse_custom_csv(path: Optional[str], entries: Dict[Tuple[str, int], Entry]) -> None:
    """
    Optional CSV override for curated slang, idioms, informal Indonesian, and domain terms.
    Columns: headword,lang,pos,short_gloss,ipa,register_tags,definition,translation,example_src,example_dst,synonyms,antonyms,inflections
    `inflections` format: surface:tag:note|surface2:tag2:note2
    """
    if not path or not os.path.exists(path):
        return
    count = 0
    with open(path, "r", encoding="utf-8", errors="ignore") as f:
        reader = csv.DictReader(f)
        for row in reader:
            hw = (row.get("headword") or "").strip()
            if not hw:
                continue
            lang = 1 if (row.get("lang") or "EN").strip().upper() == "EN" else 0
            nw = norm_word(hw)
            key = (nw, lang)
            ent = entries.get(key) or Entry(
                headword=hw,
                lang=lang,
                pos=map_pos(row.get("pos") or "n"),
                short_gloss=clean_text(row.get("short_gloss") or "", 96),
                freq_rank=1_000,
            )
            ent.is_curated = True
            ent.has_translation = True
            ent.freq_rank = min(ent.freq_rank, 1_000)
            if row.get("short_gloss"):
                ent.short_gloss = clean_text(row["short_gloss"], 96)
            if row.get("ipa"):
                ent.ipa = clean_text(row["ipa"], 64)
            for tag in (row.get("register_tags") or "").split("|"):
                t = tag.strip().lower()
                if t:
                    ent.registers.add(t)
            defn = clean_text(row.get("definition") or "", 220)
            tr = clean_text(row.get("translation") or ent.short_gloss, 120)
            ex_s = clean_text(row.get("example_src") or "", 180)
            ex_d = clean_text(row.get("example_dst") or "", 180)
            if defn:
                exs = [(ex_s, ex_d)] if ex_s else []
                ent.senses.insert(0, Sense(definition=defn, translation=tr, examples=exs))
            for syn in (row.get("synonyms") or "").split("|"):
                if syn.strip():
                    ent.synonyms.add(norm_word(syn))
            for ant in (row.get("antonyms") or "").split("|"):
                if ant.strip():
                    ent.antonyms.add(norm_word(ant))
            for inf in (row.get("inflections") or "").split("|"):
                bits = inf.split(":")
                if len(bits) >= 2 and bits[0].strip():
                    surface = norm_word(bits[0])
                    tag = bits[1].strip()
                    note = bits[2].strip() if len(bits) >= 3 else f"Form of {hw}"
                    ent.inflections.append((surface, tag, note))
            entries[key] = ent
            count += 1
    print(f"[info] Custom CSV overrides applied: {count:,}")

def _compute_effective_rank(e: Entry) -> int:
    """
    Compute a quality-aware ranking score (lower is better) so common long words
    are preserved even when `--freq-list` is not supplied.
    """
    if e.is_curated:
        return min(e.freq_rank, 1_000)
    if e.in_freq_list:
        # Preserve exact frequency order, slightly favoring entries that have ID translations
        return e.freq_rank if e.has_translation else e.freq_rank + 15_000

    # Richness signals strongly correlate with high-frequency real vocabulary in Wiktionary
    richness = 0
    richness += min(len(e.senses), MAX_SENSES_PER_ENTRY) * 2_500
    richness += sum(len(s.examples) for s in e.senses) * 2_000
    richness += min(len(e.synonyms) + len(e.antonyms), 12) * 1_000
    if e.ipa:
        richness += 8_000
    if e.v2 or e.v3:
        richness += 6_000
    if e.inflections:
        richness += 4_000
    if e.registers:
        richness += 3_000

    # Mild penalty only for weird punctuation/multi-word phrases, NOT for normal long words
    penalty = 0
    if not CLEAN_ALPHA_RE.match(e.headword):
        penalty += 30_000
    if " " in e.headword:
        penalty += 12_000
    if e.headword.isupper() and len(e.headword) <= 6:
        penalty += 20_000

    if e.has_translation:
        base = 120_000
    else:
        base = 300_000

    return max(5_000, base - richness + penalty)


def prune_entries(entries: Dict[Tuple[str, int], Entry], max_en: int, max_id: int) -> List[Entry]:
    for e in entries.values():
        e.freq_rank = _compute_effective_rank(e)

    en_list = sorted(
        (e for e in entries.values() if e.lang == 1),
        key=lambda e: (e.freq_rank, e.headword.lower()),
    )[:max_en]
    id_list = sorted(
        (e for e in entries.values() if e.lang == 0),
        key=lambda e: (e.freq_rank, e.headword.lower()),
    )[:max_id]
    combined = sorted(en_list + id_list, key=lambda e: (e.freq_rank, e.lang, e.headword.lower()))

    en_with_tr = sum(1 for e in en_list if e.has_translation)
    en_verbs = [e for e in en_list if e.pos == "v"]
    en_verbs_v23 = sum(1 for e in en_verbs if e.v2 and e.v3)
    id_with_syn = sum(1 for e in id_list if e.synonyms)
    en_pct = (en_with_tr / len(en_list) * 100.0) if en_list else 0.0

    print(
        f"[info] Selected {len(en_list):,} EN + {len(id_list):,} ID = {len(combined):,} total entries.\n"
        f"[stat] EN with ID translation : {en_with_tr:,} / {len(en_list):,} ({en_pct:.1f}%)\n"
        f"[stat] EN verbs with V2 & V3  : {en_verbs_v23:,} / {len(en_verbs):,}\n"
        f"[stat] ID entries w/ synonyms : {id_with_syn:,} / {len(id_list):,}"
    )
    return combined


def build_sqlite(
    selected: List[Entry],
    out_db_path: str,
    pack_version: str,
    source_summary: str,
) -> Tuple[int, int]:
    if os.path.exists(out_db_path):
        os.remove(out_db_path)

    conn = sqlite3.connect(out_db_path)
    cur = conn.cursor()
    cur.execute("PRAGMA page_size = 4096;")
    cur.execute("PRAGMA journal_mode = OFF;")
    cur.execute("PRAGMA synchronous = OFF;")

    cur.executescript(
        """
        CREATE TABLE entries_index (
            id INTEGER PRIMARY KEY NOT NULL,
            norm_word TEXT NOT NULL,
            headword TEXT NOT NULL,
            lang INTEGER NOT NULL,
            pos TEXT NOT NULL,
            short_gloss TEXT NOT NULL,
            freq_rank INTEGER NOT NULL
        );

        CREATE TABLE inflection_map (
            surface_norm TEXT PRIMARY KEY NOT NULL,
            root_entry_id INTEGER NOT NULL,
            form_tag TEXT NOT NULL,
            display_note TEXT NOT NULL
        );

        CREATE TABLE entries_detail (
            entry_id INTEGER PRIMARY KEY NOT NULL,
            ipa TEXT NOT NULL,
            phonetic_respelling TEXT NOT NULL,
            v1 TEXT,
            v2 TEXT,
            v3 TEXT,
            v_ing TEXT,
            v_s TEXT,
            senses_packed TEXT NOT NULL,
            synonym_ids_csv TEXT NOT NULL,
            antonym_ids_csv TEXT NOT NULL,
            register_tags TEXT NOT NULL DEFAULT ''
        );

        CREATE VIRTUAL TABLE entries_fts USING fts4(
            headword,
            short_gloss,
            tokenize=unicode61
        );

        CREATE TABLE pack_meta (
            key TEXT PRIMARY KEY NOT NULL,
            value TEXT NOT NULL
        );
        """
    )

    id_lookup: Dict[Tuple[str, int], int] = {
        (norm_word(e.headword), e.lang): idx for idx, e in enumerate(selected, start=1)
    }

    index_rows = []
    detail_rows = []
    fts_rows = []
    inflection_seen: Set[str] = set()
    inflection_rows = []

    for idx, e in enumerate(selected, start=1):
        nw = norm_word(e.headword)
        gloss = e.short_gloss or (e.senses[0].definition[:80] if e.senses else "")
        index_rows.append((idx, nw, e.headword, e.lang, e.pos, gloss, e.freq_rank))
        fts_rows.append((idx, e.headword, gloss))

        syn_ids = []
        for s in sorted(e.synonyms):
            sid = id_lookup.get((s, e.lang))
            if sid and sid != idx:
                syn_ids.append(sid)
            if len(syn_ids) >= MAX_RELATED_IDS:
                break

        ant_ids = []
        syn_set = set(syn_ids)
        for a in sorted(e.antonyms):
            aid = id_lookup.get((a, e.lang))
            if aid and aid != idx and aid not in syn_set:
                ant_ids.append(aid)
            if len(ant_ids) >= MAX_RELATED_IDS:
                break

        reg_csv = ",".join(sorted(e.registers))
        detail_rows.append(
            (
                idx,
                e.ipa,
                e.respelling,
                e.v1,
                e.v2,
                e.v3,
                e.v_ing,
                e.v_s,
                encode_senses(e.senses),
                ",".join(str(x) for x in syn_ids),
                ",".join(str(x) for x in ant_ids),
                reg_csv,
            )
        )

        for surface, tag, note in e.inflections:
            sn = norm_word(surface)
            if sn and sn != nw and sn not in inflection_seen:
                inflection_seen.add(sn)
                inflection_rows.append((sn, idx, tag, note))

    cur.executemany("INSERT INTO entries_index VALUES (?,?,?,?,?,?,?)", index_rows)
    cur.executemany("INSERT INTO entries_detail VALUES (?,?,?,?,?,?,?,?,?,?,?,?)", detail_rows)
    cur.executemany("INSERT INTO inflection_map VALUES (?,?,?,?)", inflection_rows)
    cur.executemany("INSERT INTO entries_fts(rowid, headword, short_gloss) VALUES (?,?,?)", fts_rows)

    cur.executescript(
        """
        CREATE INDEX index_entries_index_norm_word ON entries_index(norm_word);
        CREATE INDEX index_entries_index_lang_norm_word ON entries_index(lang, norm_word);
        CREATE INDEX index_entries_index_freq_rank ON entries_index(freq_rank);
        CREATE INDEX index_inflection_map_root_entry_id ON inflection_map(root_entry_id);
        """
    )

    built_at = datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds")
    meta_rows = [
        ("pack_version", pack_version),
        ("schema_version", str(SCHEMA_VERSION)),
        ("entry_count", str(len(index_rows))),
        ("inflection_count", str(len(inflection_rows))),
        ("source_summary", source_summary),
        ("built_at", built_at),
    ]
    cur.executemany("INSERT INTO pack_meta VALUES (?,?)", meta_rows)

    conn.commit()
    cur.execute("ANALYZE;")
    cur.execute("VACUUM;")
    conn.close()
    return len(index_rows), len(inflection_rows)


def sha256_file(path: str) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def main() -> None:
    ap = argparse.ArgumentParser(description="Build Kamus offline SQLite pack + manifest")
    ap.add_argument("--kaikki-en", default="", help="Path to Kaikki English JSONL (.jsonl or .jsonl.gz)")
    ap.add_argument("--kaikki-id", default="", help="Path to Kaikki Indonesian JSONL (.jsonl or .jsonl.gz)")
    ap.add_argument("--freedict-en-id", default="", help="Path to FreeDict eng-ind TEI XML")
    ap.add_argument("--freedict-id-en", default="", help="Path to FreeDict ind-eng TEI XML")
    ap.add_argument("--wordnet-bahasa", default="", help="Path to WordNet Bahasa wn-msa-all.tab")
    ap.add_argument("--freq-list", default="", help="Optional word frequency TSV/TXT")
    ap.add_argument("--custom-csv", default="", help="Optional curated slang/domain override CSV")
    ap.add_argument("--max-en", type=int, default=70_000)
    ap.add_argument("--max-id", type=int, default=45_000)
    ap.add_argument("--version", default="2.0.0")
    ap.add_argument("--download-url", default="", help="HTTPS URL where dict_full.db.gz will be hosted")
    ap.add_argument("--out-dir", default="out")
    args = ap.parse_args()

    os.makedirs(args.out_dir, exist_ok=True)
    freq_ranks = load_frequency_ranks(args.freq_list or None)
    entries: Dict[Tuple[str, int], Entry] = {}
    en_to_id_pairs: Dict[str, List[Tuple[str, str]]] = defaultdict(list)

    if args.kaikki_en:
        parse_kaikki_jsonl(args.kaikki_en, 1, entries, freq_ranks, args.max_en, en_to_id_pairs)
    if args.kaikki_id:
        parse_kaikki_jsonl(args.kaikki_id, 0, entries, freq_ranks, args.max_id, en_to_id_pairs)
    if args.freedict_en_id:
        parse_freedict_tei(args.freedict_en_id, 1, entries, freq_ranks, en_to_id_pairs)
    if args.freedict_id_en:
        parse_freedict_tei(args.freedict_id_en, 0, entries, freq_ranks, en_to_id_pairs)
    if en_to_id_pairs:
        bootstrap_id_from_en_translations(en_to_id_pairs, entries)
    if args.wordnet_bahasa:
        parse_wordnet_bahasa(args.wordnet_bahasa, entries)
    if args.custom_csv:
        parse_custom_csv(args.custom_csv, entries)

    if not entries:
        print("[error] No input entries parsed. Provide at least one corpus file.", file=sys.stderr)
        sys.exit(1)

    selected = prune_entries(entries, args.max_en, args.max_id)
    db_path = os.path.join(args.out_dir, "dict_full.db")
    gz_path = os.path.join(args.out_dir, "dict_full.db.gz")
    manifest_path = os.path.join(args.out_dir, "manifest.json")

    sources_used = [
        name
        for name, val in [
            ("Kaikki/Wiktionary (CC BY-SA 4.0)", args.kaikki_en or args.kaikki_id),
            ("FreeDict (GPL/CC BY-SA)", args.freedict_en_id or args.freedict_id_en),
            ("WordNet Bahasa I/B (MIT)", args.wordnet_bahasa),
            ("Custom slang & domain CSV", args.custom_csv),
        ]
        if val
    ]
    source_summary = ", ".join(sources_used)

    entry_count, inflection_count = build_sqlite(selected, db_path, args.version, source_summary)

    with open(db_path, "rb") as src, gzip.open(gz_path, "wb", compresslevel=9) as dst:
        for chunk in iter(lambda: src.read(1024 * 1024), b""):
            dst.write(chunk)

    raw_bytes = os.path.getsize(db_path)
    gz_bytes = os.path.getsize(gz_path)
    gz_sha256 = sha256_file(gz_path)
    raw_sha256 = sha256_file(db_path)

    manifest = {
        "packVersion": args.version,
        "schemaVersion": SCHEMA_VERSION,
        "entryCount": entry_count,
        "inflectionCount": inflection_count,
        "compressedBytes": gz_bytes,
        "uncompressedBytes": raw_bytes,
        "sha256": gz_sha256,
        "uncompressedSha256": raw_sha256,
        "downloadUrl": args.download_url,
        "sourceSummary": source_summary,
    }
    with open(manifest_path, "w", encoding="utf-8") as mf:
        json.dump(manifest, mf, indent=2)

    print(
        f"[done] Built {entry_count:,} entries, {inflection_count:,} inflections\n"
        f"       Raw DB : {raw_bytes / (1024 * 1024):.2f} MB ({db_path})\n"
        f"       GZIP   : {gz_bytes / (1024 * 1024):.2f} MB ({gz_path})\n"
        f"       SHA-256: {gz_sha256}\n"
        f"       Manifest: {manifest_path}"
    )


if __name__ == "__main__":
    main()
