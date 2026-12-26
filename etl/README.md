# Kamus Offline Dictionary ETL Toolkit

This folder builds a compact **100,000+ entry Indonesian–English SQLite pack** (`dict_full.db.gz` + `manifest.json`) for Kamus's optional downloadable pack manager.

## 1. Download Open-Source Corpora

| Corpus | License | URL |
| :--- | :--- | :--- |
| Kaikki.org (Wiktionary JSONL, EN & ID) | CC BY-SA 4.0 | https://kaikki.org/ |
| WordNet Bahasa (`wn-msa-all.tab`) | MIT | https://github.com/wn-msa/wn-msa |
| FreeDict (`eng-ind`, `ind-eng` TEI XML) | GPL / CC BY-SA | https://freedict.org/ |

> **Important:** The ETL script strictly filters WordNet Bahasa to `I` (Indonesian) and `B` (Both) tags, dropping Malay-only (`M`) and flagged low-accuracy rows.

## 2. Build the Pack

Requires Python 3.9+ (standard library only, no `pip install` needed):

```bash
python3 etl/build_kamus_pack.py \
  --kaikki-en data/kaikki-en.jsonl \
  --kaikki-id data/kaikki-id.jsonl \
  --freedict-en-id data/eng-ind.tei \
  --freedict-id-en data/ind-eng.tei \
  --wordnet-bahasa data/wn-msa-all.tab \
  --custom-csv etl/custom_terms_template.csv \
  --max-en 70000 \
  --max-id 45000 \
  --version 2.0.0 \
  --download-url https://YOUR_HOST/dict_full.db.gz \
  --out-dir etl/out
```

Outputs:
- `etl/out/dict_full.db` — uncompressed SQLite pack (you can import this directly on-device!)
- `etl/out/dict_full.db.gz` — GZIP-compressed downloadable pack (~15–28 MB for 100k+ entries)
- `etl/out/manifest.json` — version, entry counts, byte sizes, SHA-256 checksum, and download URL

## 3. Validate Before Publishing

```bash
python3 etl/validate_pack.py etl/out/dict_full.db
```

## 4. Test or Host

- **Immediate local test (no server needed):** Copy `dict_full.db` or `dict_full.db.gz` to your Android phone, open **Kamus → Menu → About & Settings → Offline Dictionary Pack → Import Pack File**.
- **Remote OTA hosting:** Upload `dict_full.db.gz` and `manifest.json` to GitHub Releases, Cloudflare R2, Firebase Storage, or any HTTPS CDN, then paste the `manifest.json` URL into Kamus's **Download Full Pack** field.
