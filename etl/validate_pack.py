#!/usr/bin/env python3
"""
Kamus SQLite Pack Validator & Golden Query Regression Suite
Verifies schema integrity, zero broken links, FTS4 search, and prefix query latency.
"""

from __future__ import annotations

import argparse
import sqlite3
import sys
import time

REQUIRED_TABLES = {"entries_index", "inflection_map", "entries_detail", "entries_fts", "pack_meta"}

GOLDEN_QUERIES = [
    "air",
    "bank",
    "jam",
    "went",
    "eaten",
    "eat",
    "go",
    "makan",
    "rumah",
    "water",
    "run",
    "mempertanggungjawabkan",
]


def main() -> None:
    ap = argparse.ArgumentParser(description="Validate a built Kamus dict_full.db pack")
    ap.add_argument("db_path", help="Path to dict_full.db")
    args = ap.parse_args()

    conn = sqlite3.connect(f"file:{args.db_path}?mode=ro", uri=True)
    cur = conn.cursor()

    # 1. SQLite integrity
    integrity = cur.execute("PRAGMA quick_check;").fetchone()[0]
    if integrity != "ok":
        print(f"[fail] PRAGMA quick_check failed: {integrity}", file=sys.stderr)
        sys.exit(1)

    # 2. Required tables
    tables = {r[0] for r in cur.execute("SELECT name FROM sqlite_master WHERE type='table'").fetchall()}
    missing = REQUIRED_TABLES - tables
    if missing:
        print(f"[fail] Missing tables: {missing}", file=sys.stderr)
        sys.exit(1)

    entry_count = cur.execute("SELECT COUNT(*) FROM entries_index").fetchone()[0]
    inflection_count = cur.execute("SELECT COUNT(*) FROM inflection_map").fetchone()[0]
    meta = dict(cur.execute("SELECT key, value FROM pack_meta").fetchall())
    print(f"[ok] Schema valid — entries={entry_count:,}, inflections={inflection_count:,}, version={meta.get('pack_version')}")

    # 3. Referential integrity: inflection_map -> entries_index
    orphan_inf = cur.execute(
        """
        SELECT COUNT(*) FROM inflection_map i
        LEFT JOIN entries_index e ON i.root_entry_id = e.id
        WHERE e.id IS NULL
        """
    ).fetchone()[0]
    if orphan_inf > 0:
        print(f"[fail] Found {orphan_inf} broken inflection redirects!", file=sys.stderr)
        sys.exit(1)
    print("[ok] Zero broken inflection links")

    # 4. Prefix latency benchmark & golden queries
    times_ms = []
    hits = 0
    for q in GOLDEN_QUERIES:
        t0 = time.perf_counter()
        rows = cur.execute(
            """
            SELECT headword, lang, short_gloss FROM entries_index
            WHERE norm_word LIKE ?
            ORDER BY CASE WHEN norm_word = ? THEN 0 ELSE 1 END, LENGTH(norm_word) ASC, freq_rank ASC
            LIMIT 10
            """,
            (f"{q}%", q),
        ).fetchall()
        dt = (time.perf_counter() - t0) * 1000.0
        times_ms.append(dt)
        if rows:
            hits += 1
        status = f"{len(rows)} hits" if rows else "miss"
        print(f"     query '{q}': {status} ({dt:.2f} ms)")

    avg_ms = sum(times_ms) / max(1, len(times_ms))
    print(f"[ok] Golden queries matched {hits}/{len(GOLDEN_QUERIES)} (avg prefix latency {avg_ms:.2f} ms)")

    # 5. FTS4 sanity check
    try:
        fts_sample = cur.execute(
            "SELECT e.headword FROM entries_index e JOIN entries_fts f ON e.id = f.rowid WHERE entries_fts MATCH 'water*' LIMIT 5"
        ).fetchall()
        print(f"[ok] FTS4 operational (sample hits for 'water*': {len(fts_sample)})")
    except sqlite3.OperationalError as e:
        print(f"[fail] FTS4 query error: {e}", file=sys.stderr)
        sys.exit(1)

    conn.close()


if __name__ == "__main__":
    main()
