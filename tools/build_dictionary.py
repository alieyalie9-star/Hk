#!/usr/bin/env python3
"""
Build WordPath's bundled offline dictionary (English -> Persian).

Inputs (see tools/fetch_sources.sh):
  --kaikki   kaikki.org English JSONL extract of English Wiktionary
  --hf-fa    English->Persian SQLite extract of Wiktionary translations
             (hudaiapa88/dict, CC BY-SA 4.0)
  --cmudict  CMU Pronouncing Dictionary (US IPA fallback)
  --freq     hermitdave FrequencyWords en_50k.txt (ordering only)

Only entries that already have a Persian translation are kept. Nothing is
machine translated and missing fields stay missing.

Licensing: see THIRD_PARTY_NOTICES.md.
"""

import argparse
import json
import os
import re
import sqlite3
import sys
from datetime import date

FA_RE = re.compile(r"[\u0600-\u06FF]")
WORD_RE = re.compile(r"^[a-z][a-z' -]{0,40}$")
ARABIC_COMMA = re.compile(r"[,،;؛]")


def clean_ipa(value):
    if not value:
        return None
    value = value.strip()
    if not value:
        return None
    if not value.startswith("/"):
        value = "/" + value.strip("/") + "/"
    return value


ARPA = {
    "AA": "ɑː", "AE": "æ", "AH": "ʌ", "AO": "ɔː", "AW": "aʊ", "AY": "aɪ",
    "B": "b", "CH": "tʃ", "D": "d", "DH": "ð", "EH": "ɛ", "ER": "ɝ",
    "EY": "eɪ", "F": "f", "G": "ɡ", "HH": "h", "IH": "ɪ", "IY": "iː",
    "JH": "dʒ", "K": "k", "L": "l", "M": "m", "N": "n", "NG": "ŋ",
    "OW": "oʊ", "OY": "ɔɪ", "P": "p", "R": "ɹ", "S": "s", "SH": "ʃ",
    "T": "t", "TH": "θ", "UH": "ʊ", "UW": "uː", "V": "v", "W": "w",
    "Y": "j", "Z": "z", "ZH": "ʒ",
}


def arpa_to_ipa(pron):
    out, has_vowel = [], False
    for token in pron.split():
        match = re.match(r"^([A-Z]+)([0-2])?$", token)
        if not match:
            continue
        phone, stress = match.group(1), match.group(2)
        if phone not in ARPA:
            continue
        symbol = ARPA[phone]
        vowel = phone in ("AA", "AE", "AH", "AO", "AW", "AY", "EH", "ER",
                          "EY", "IH", "IY", "OW", "OY", "UH", "UW")
        if vowel:
            if stress == "1":
                out.append("ˈ")
            elif stress == "2":
                out.append("ˌ")
            if phone == "AH" and stress == "0":
                symbol = "ə"
            if phone == "ER" and stress == "0":
                symbol = "ɚ"
            has_vowel = True
        out.append(symbol)
    return "/" + "".join(out) + "/" if out and has_vowel else None


def load_cmudict(path):
    result = {}
    if not path or not os.path.exists(path):
        return result
    with open(path, encoding="utf-8", errors="ignore") as handle:
        for line in handle:
            line = line.strip()
            if not line or line.startswith(";;;") or "  " not in line:
                continue
            word, pron = line.split("  ", 1)
            word = word.split("(")[0].lower()
            result.setdefault(word, pron)
    return result


def load_frequency(path):
    ranks = {}
    if not path or not os.path.exists(path):
        return ranks
    with open(path, encoding="utf-8", errors="ignore") as handle:
        for index, line in enumerate(handle, start=1):
            parts = line.split()
            if parts:
                ranks.setdefault(parts[0].lower(), index)
    return ranks


def valid_persian(value):
    if not value:
        return False
    value = value.strip()
    if not value or len(value) > 60:
        return False
    if not FA_RE.search(value):
        return False
    if re.search(r"[A-Za-z]", value):
        return False
    return True


def persian_list(values):
    result = []
    for value in values:
        for part in ARABIC_COMMA.split(value or ""):
            part = part.strip()
            if valid_persian(part) and part not in result:
                result.append(part)
    return result


def load_hf_fa(path):
    mapping = {}
    if not path or not os.path.exists(path):
        return mapping
    db = sqlite3.connect(path)
    for written, trans in db.execute("SELECT written_rep, trans_list FROM entries"):
        word = (written or "").strip().lower()
        if not WORD_RE.match(word):
            continue
        values = persian_list([trans or ""])
        if values:
            bucket = mapping.setdefault(word, [])
            for value in values:
                if value not in bucket:
                    bucket.append(value)
    db.close()
    return mapping


def kaikki_fa(items, sense_gloss=None):
    result = []
    for item in items or []:
        if item.get("lang_code") not in ("fa", "pes"):
            continue
        word = (item.get("word") or "").strip()
        if not valid_persian(word):
            continue
        if sense_gloss is not None:
            item_sense = (item.get("sense") or "").strip()
            if item_sense and item_sense.lower() != sense_gloss.lower():
                continue
        if word not in result:
            result.append(word)
    return result


def extract_ipa(entry, cmu):
    us, uk = None, None
    for sound in entry.get("sounds", []) or []:
        ipa = clean_ipa(sound.get("ipa"))
        if not ipa:
            continue
        tags = set(sound.get("tags", []) or [])
        if not us and tags & {"US", "General-American", "California"}:
            us = ipa
        if not uk and tags & {"Received-Pronunciation", "UK", "RP", "British"}:
            uk = ipa
    if not us:
        us = arpa_to_ipa(cmu.get(entry.get("word", "").lower(), ""))
    return us, uk


def parse_entry(entry, hf_map, cmu):
    pos = entry.get("pos") or ""
    word = (entry.get("word") or "").strip().lower()
    if not word or pos in ("name", "character", "symbol", "punct"):
        return None
    if not WORD_RE.match(word) or word.startswith("-"):
        return None
    if entry.get("lang_code") != "en":
        return None

    general_fa = persian_list([t.get("word") for t in (entry.get("translations") or [])
                               if t.get("lang_code") in ("fa", "pes")])
    if word in hf_map:
        for value in hf_map[word]:
            if value not in general_fa:
                general_fa.append(value)

    senses_payload = []
    for sense in (entry.get("senses", []) or [])[:8]:
        if sense.get("form_of") or sense.get("alt_of"):
            continue
        glosses = sense.get("glosses") or []
        if not glosses:
            continue
        gloss = glosses[0].strip()
        if re.search(r"\b(form of|alternative form|misspelling|plural of)\b", gloss, re.I):
            continue
        examples = []
        for example in (sense.get("examples") or []):
            text = (example.get("text") or "").strip()
            if not text or len(text) < 8:
                continue
            if example.get("type") == "quotation" and len(text) > 220:
                continue
            if example.get("type") not in (None, "example", "quotation"):
                continue
            if text not in examples:
                examples.append(text)
            if len(examples) >= 3:
                break
        sense_fa = kaikki_fa(sense.get("translations"), gloss)
        if not sense_fa:
            sense_fa = kaikki_fa(sense.get("translations"))
        for value in sense_fa:
            if value not in general_fa:
                general_fa.append(value)
        senses_payload.append({"gloss": gloss[:500], "examples": examples, "fa": sense_fa})
        if len(senses_payload) >= 6:
            break

    if not general_fa:
        return None
    if not senses_payload:
        senses_payload = [{"gloss": "", "examples": [], "fa": general_fa[:6]}]

    ipa_us, ipa_uk = extract_ipa(entry, cmu)
    return {
        "word": word,
        "pos": pos,
        "ipa_us": ipa_us,
        "ipa_uk": ipa_uk,
        "rank": None,
        "translations": general_fa[:10],
        "senses": senses_payload,
        "synonyms": [(x.get("word") or "").strip().lower()
                     for x in (entry.get("synonyms", []) or [])][:10],
        "antonyms": [(x.get("word") or "").strip().lower()
                     for x in (entry.get("antonyms", []) or [])][:8],
        "derived": [(x.get("word") or "").strip().lower()
                    for x in (entry.get("derived", []) or [])][:10],
        "related": [(x.get("word") or "").strip().lower()
                    for x in (entry.get("related", []) or [])][:8],
        "forms": [f.get("form", "").strip() for f in (entry.get("forms", []) or [])
                  if f.get("form") and f.get("source") != "declension"][:8],
    }


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--kaikki", required=True)
    parser.add_argument("--hf-fa", required=True)
    parser.add_argument("--cmudict", default="")
    parser.add_argument("--freq", default="")
    parser.add_argument("--out", default="app/src/main/assets/dictionary.db")
    parser.add_argument("--max-entries", type=int, default=45000)
    args = parser.parse_args()

    cmu = load_cmudict(args.cmudict)
    ranks = load_frequency(args.freq)
    hf_map = load_hf_fa(args.hf_fa)
    print(f"hf-fa words: {len(hf_map):,}, frequency: {len(ranks):,}, "
          f"cmudict: {len(cmu):,}", file=sys.stderr)

    merged = {}
    seen_words = set()
    scanned = 0
    with open(args.kaikki, encoding="utf-8", errors="ignore") as handle:
        for line in handle:
            scanned += 1
            if scanned % 100000 == 0:
                print(f"  scanned {scanned:,}, merged {len(merged):,}", file=sys.stderr)
            try:
                entry = json.loads(line)
            except json.JSONDecodeError:
                continue
            parsed = parse_entry(entry, hf_map, cmu)
            if not parsed:
                continue
            key = (parsed["word"], parsed["pos"])
            seen_words.add(parsed["word"])
            if key not in merged:
                merged[key] = parsed
                continue
            # Merge repeated etymologies / homographs of the same part of speech.
            target = merged[key]
            existing_glosses = {s["gloss"] for s in target["senses"]}
            for sense in parsed["senses"]:
                if sense["gloss"] not in existing_glosses:
                    target["senses"].append(sense)
            for value in parsed["translations"]:
                if value not in target["translations"]:
                    target["translations"].append(value)
            for field in ("synonyms", "antonyms", "derived", "related", "forms"):
                for value in parsed[field]:
                    if value and value not in target[field]:
                        target[field].append(value)
            if not target["ipa_us"]:
                target["ipa_us"] = parsed["ipa_us"]
            if not target["ipa_uk"]:
                target["ipa_uk"] = parsed["ipa_uk"]

    # Words that have a Persian translation but no English Wiktionary entry in
    # this extract still get a dictionary entry; the UI marks the missing fields.
    for word, translations in hf_map.items():
        if word in seen_words:
            continue
        if word not in ranks and len(word) < 3:
            continue
        merged[(word, "")] = {
            "word": word,
            "pos": "",
            "ipa_us": arpa_to_ipa(cmu.get(word, "")),
            "ipa_uk": None,
            "rank": None,
            "translations": translations[:10],
            "senses": [],
            "synonyms": [], "antonyms": [], "derived": [], "related": [],
            "forms": [],
        }
        seen_words.add(word)

    rows = list(merged.values())
    for row in rows:
        row["rank"] = ranks.get(row["word"])
    # Common words first; keep all entries that have a Persian translation.
    rows.sort(key=lambda r: (r["rank"] is None, r["rank"] or 0, r["word"], r["pos"]))
    rows = rows[:args.max_entries]
    print(f"scanned {scanned:,} lines; keeping {len(rows):,} entries "
          f"({sum(1 for r in rows if r['rank']):,} in frequency list)", file=sys.stderr)

    os.makedirs(os.path.dirname(args.out) or ".", exist_ok=True)
    if os.path.exists(args.out):
        os.remove(args.out)
    db = sqlite3.connect(args.out)
    db.executescript(
        """
        PRAGMA journal_mode=OFF;
        PRAGMA synchronous=OFF;
        CREATE TABLE entries (
            id INTEGER PRIMARY KEY,
            word TEXT NOT NULL,
            pos TEXT NOT NULL,
            ipa_us TEXT,
            ipa_uk TEXT,
            cefr TEXT,
            freq_rank INTEGER
        );
        CREATE INDEX idx_entries_word ON entries(word);
        CREATE TABLE senses (
            id INTEGER PRIMARY KEY,
            entry_id INTEGER NOT NULL REFERENCES entries(id),
            sense_order INTEGER NOT NULL,
            definition_en TEXT NOT NULL
        );
        CREATE INDEX idx_senses_entry ON senses(entry_id);
        CREATE TABLE translations (
            id INTEGER PRIMARY KEY,
            entry_id INTEGER NOT NULL REFERENCES entries(id),
            sense_id INTEGER REFERENCES senses(id),
            fa TEXT NOT NULL
        );
        CREATE INDEX idx_translations_entry ON translations(entry_id);
        CREATE TABLE examples (
            id INTEGER PRIMARY KEY,
            entry_id INTEGER NOT NULL REFERENCES entries(id),
            sense_id INTEGER REFERENCES senses(id),
            en TEXT NOT NULL,
            fa TEXT,
            source TEXT NOT NULL
        );
        CREATE INDEX idx_examples_entry ON examples(entry_id);
        CREATE TABLE relations (
            id INTEGER PRIMARY KEY,
            entry_id INTEGER NOT NULL REFERENCES entries(id),
            kind TEXT NOT NULL,
            value TEXT NOT NULL
        );
        CREATE INDEX idx_relations_entry ON relations(entry_id);
        CREATE TABLE forms (
            id INTEGER PRIMARY KEY,
            entry_id INTEGER NOT NULL REFERENCES entries(id),
            form TEXT NOT NULL
        );
        CREATE INDEX idx_forms_entry ON forms(entry_id);
        CREATE VIRTUAL TABLE entries_fts USING fts4(word, content="entries");
        """
    )

    entry_count = sense_count = example_count = translation_count = 0
    for row in rows:
        cursor = db.execute(
            "INSERT INTO entries(word,pos,ipa_us,ipa_uk,cefr,freq_rank) VALUES(?,?,?,?,NULL,?)",
            (row["word"], row["pos"], row["ipa_us"], row["ipa_uk"], row["rank"]),
        )
        entry_id = cursor.lastrowid
        entry_count += 1
        sense_ids = []
        for index, sense in enumerate(row["senses"]):
            sense_cursor = db.execute(
                "INSERT INTO senses(entry_id,sense_order,definition_en) VALUES(?,?,?)",
                (entry_id, index, sense["gloss"]),
            )
            sense_id = sense_cursor.lastrowid
            sense_ids.append(sense_id)
            sense_count += 1
            for text in sense["examples"]:
                db.execute(
                    "INSERT INTO examples(entry_id,sense_id,en,fa,source) "
                    "VALUES(?,?,?,NULL,'wiktionary')",
                    (entry_id, sense_id, text),
                )
                example_count += 1
            for fa in sense["fa"]:
                db.execute(
                    "INSERT INTO translations(entry_id,sense_id,fa) VALUES(?,?,?)",
                    (entry_id, sense_id, fa),
                )
                translation_count += 1
        # General translations are stored without a sense. They are real
        # equivalents, but not necessarily tied to one particular definition.
        general = [fa for fa in row["translations"]
                   if not any(fa in s["fa"] for s in row["senses"])]
        for fa in general:
            db.execute(
                "INSERT INTO translations(entry_id,sense_id,fa) VALUES(?,NULL,?)",
                (entry_id, fa),
            )
            translation_count += 1
        for kind, values in (
            ("synonym", row["synonyms"]),
            ("antonym", row["antonyms"]),
            ("derivative", row["derived"]),
            ("related", row["related"]),
        ):
            for value in dict.fromkeys(values):
                if value and WORD_RE.match(value) and value != row["word"]:
                    db.execute(
                        "INSERT INTO relations(entry_id,kind,value) VALUES(?,?,?)",
                        (entry_id, kind, value),
                    )
        for form in dict.fromkeys(row["forms"]):
            if form and form.lower() != row["word"]:
                db.execute("INSERT INTO forms(entry_id,form) VALUES(?,?)",
                           (entry_id, form))
    db.execute("INSERT INTO entries_fts(entries_fts) VALUES('rebuild')")
    db.commit()
    db.execute("VACUUM")
    db.close()

    size = os.path.getsize(args.out)
    print(f"wrote {args.out}: {entry_count:,} entries, {sense_count:,} senses, "
          f"{example_count:,} examples, {translation_count:,} translations, "
          f"{size / 1024 / 1024:.1f} MiB", file=sys.stderr)
    meta = {
        "built": date.today().isoformat(),
        "entries": entry_count,
        "senses": sense_count,
        "examples": example_count,
        "translations": translation_count,
        "sources": [
            "English Wiktionary, CC BY-SA 4.0 (via kaikki.org)",
            "Persian translations from Wiktionary, CC BY-SA 4.0 (via hudaiapa88/dict)",
            "CMUdict, BSD-style (US IPA fallback)",
            "FrequencyWords, MIT (ordering only)",
        ],
        "note": "Only entries with an existing Persian translation are included. "
                "No machine translation and no invented fields.",
    }
    with open(os.path.join(os.path.dirname(args.out) or ".", "dictionary_meta.json"),
              "w", encoding="utf-8") as handle:
        json.dump(meta, handle, ensure_ascii=False, indent=2)
    if entry_count < 10000:
        print(f"ERROR: only {entry_count} entries; the 10k requirement is not met",
              file=sys.stderr)
        sys.exit(2)


if __name__ == "__main__":
    main()
