#!/usr/bin/env bash
# Downloads the public sources used to build app/src/main/assets/dictionary.db.
# Run from the repository root; then run tools/build_dictionary.py and
# tools/add_tatoeba_examples.py with the files below.
set -euo pipefail
DEST="${1:-/tmp/wordpath-sources}"
mkdir -p "$DEST/tatoeba"
cd "$DEST"

curl -fL --retry 3 -o kaikki-en.jsonl \
  "https://kaikki.org/dictionary/English/kaikki.org-dictionary-English.jsonl"
curl -fL --retry 3 -o en-fa.sqlite3 \
  "https://huggingface.co/datasets/hudaiapa88/dict/resolve/main/en-fa.sqlite3"
curl -fL --retry 3 -o cmudict.dict \
  "https://raw.githubusercontent.com/cmusphinx/cmudict/master/cmudict.dict"
curl -fL --retry 3 -o en_50k.txt \
  "https://raw.githubusercontent.com/hermitdave/FrequencyWords/master/content/2018/en/en_50k.txt"

cd tatoeba
curl -fL --retry 3 -o pes.tsv.bz2 \
  "https://downloads.tatoeba.org/exports/per_language/pes/pes_sentences.tsv.bz2"
curl -fL --retry 3 -o eng.tsv.bz2 \
  "https://downloads.tatoeba.org/exports/per_language/eng/eng_sentences.tsv.bz2"
curl -fL --retry 3 -o links.tar.bz2 \
  "https://downloads.tatoeba.org/exports/links.tar.bz2"

echo "Sources downloaded to $DEST"
