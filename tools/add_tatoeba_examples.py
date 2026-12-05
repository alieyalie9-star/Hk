#!/usr/bin/env python3
"""Attach Tatoeba English/Persian sentence pairs to dictionary entries.

Tatoeba sentences are CC BY 2.0 FR. Only sentences that contain a dictionary
word are kept, and each gets a real human Persian translation from Tatoeba.
"""
import argparse
import bz2
import os
import re
import sqlite3
import sys
import tarfile

TOKEN = re.compile(r"[a-z]+(?:'[a-z]+)?")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--db", required=True)
    parser.add_argument("--eng", required=True)
    parser.add_argument("--pes", required=True)
    parser.add_argument("--links", required=True)
    parser.add_argument("--per-word", type=int, default=2)
    args = parser.parse_args()

    db = sqlite3.connect(args.db)
    entries = db.execute("SELECT id, word FROM entries").fetchall()
    word_to_ids = {}
    for entry_id, word in entries:
        if " " in word:
            continue
        word_to_ids.setdefault(word, []).append(entry_id)
    target = set(word_to_ids)
    print(f"target words: {len(target):,}", file=sys.stderr)

    persian = {}
    with bz2.open(args.pes, "rt", encoding="utf-8") as handle:
        for line in handle:
            parts = line.rstrip("\n").split("\t")
            if len(parts) >= 3 and parts[1] == "pes":
                persian[parts[0]] = parts[2].strip()
    print(f"persian sentences: {len(persian):,}", file=sys.stderr)

    candidates = {}
    with bz2.open(args.eng, "rt", encoding="utf-8", errors="ignore") as handle:
        for line in handle:
            parts = line.rstrip("\n").split("\t")
            if len(parts) < 3 or parts[1] != "eng":
                continue
            text = parts[2].strip()
            if len(text) < 12 or len(text) > 150:
                continue
            words = {token for token in TOKEN.findall(text.lower()) if token in target}
            if words:
                candidates[parts[0]] = (text, words)
    print(f"english candidates: {len(candidates):,}", file=sys.stderr)

    best = {}
    with tarfile.open(args.links, "r:bz2") as archive:
        member = next(m for m in archive.getmembers() if m.name.endswith("links.csv"))
        stream = archive.extractfile(member)
        for raw in stream:
            try:
                left, right = raw.decode("utf-8").strip().split("\t")
            except ValueError:
                continue
            if left in candidates and right in persian:
                english, words = candidates[left]
                persian_text = persian[right]
            elif right in candidates and left in persian:
                english, words = candidates[right]
                persian_text = persian[left]
            else:
                continue
            if not (5 <= len(persian_text) <= 180):
                continue
            for word in words:
                bucket = best.setdefault(word, [])
                if any(existing == english for existing, _ in bucket):
                    continue
                bucket.append((english, persian_text))

    inserted = 0
    for word, pairs in best.items():
        # Prefer short, clearly translated sentences.
        pairs.sort(key=lambda p: (len(p[0]) + len(p[1])))
        for english, persian_text in pairs[: args.per_word]:
            for entry_id in word_to_ids.get(word, []):
                exists = db.execute(
                    "SELECT 1 FROM examples WHERE entry_id=? AND en=? LIMIT 1",
                    (entry_id, english),
                ).fetchone()
                if exists:
                    continue
                db.execute(
                    "INSERT INTO examples(entry_id,sense_id,en,fa,source) "
                    "VALUES(?,NULL,?,?,'tatoeba')",
                    (entry_id, english, persian_text),
                )
                inserted += 1
    db.commit()
    db.execute("VACUUM")
    db.close()
    print(f"inserted {inserted:,} translated examples for {len(best):,} words",
          file=sys.stderr)
    if inserted == 0:
        sys.exit(2)


if __name__ == "__main__":
    main()
