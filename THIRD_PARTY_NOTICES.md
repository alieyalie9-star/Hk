# Third-Party Notices — WordPath

WordPath ships an offline dictionary and uses open-source libraries. This file lists the sources, the license of each, and the changes made.

## 1. Dictionary data (`app/src/main/assets/dictionary.db`)

The database is a **derivative work** built by the scripts in `tools/` from the sources below. It is distributed under **Creative Commons Attribution-ShareAlike 4.0 International (CC BY-SA 4.0)**. The full license text is in [`LICENSES/CC-BY-SA-4.0.txt`](LICENSES/CC-BY-SA-4.0.txt).

### 1.1 Wiktionary — CC BY-SA 4.0

- Source: <https://en.wiktionary.org/> and the parsed extracts at <https://kaikki.org/dictionary/English/>
- Used for: headwords, parts of speech, English definitions, IPA (US/UK), English examples, synonyms, antonyms, derived/related terms and forms.
- License: CC BY-SA 4.0 — <https://creativecommons.org/licenses/by-sa/4.0/>
- Changes: extracted a subset of the 45,000 most frequent English lemmas, normalized fields, merged senses, converted IPA/ARPAbet, limited example counts, and combined with the sources below into a SQLite database. The result is not endorsed by Wiktionary or kaikki.org.

### 1.2 hudaiapa88/dict — CC BY-SA 4.0

- Source: <https://huggingface.co/datasets/hudaiapa88/dict>
- Used for: Persian translations of English headwords. The dataset is described as derived from Wiktionary data and is treated as CC BY-SA 4.0.
- Changes: matched entries by headword, removed duplicates and empty values, merged with Wiktionary translations, and stored in the `translations` table.

### 1.3 CMU Pronouncing Dictionary (CMUdict) — BSD-style

- Source: <https://github.com/cmusphinx/cmudict>
- Used for: fallback IPA when Wiktionary has no pronunciation. ARPAbet phones are converted to IPA in `tools/build_dictionary.py`.
- License: BSD-style (CMUdict license), full text in [`LICENSES/CMUdict-LICENSE.txt`](LICENSES/CMUdict-LICENSE.txt).
- Changes: converted ARPAbet to IPA and merged as a fallback only.

### 1.4 FrequencyWords — MIT

- Source: <https://github.com/hermitdave/FrequencyWords>
- Used for: frequency ranking to select the 45,000 most common English words and to order suggestions.
- License: MIT, full text in [`LICENSES/FrequencyWords-MIT.txt`](LICENSES/FrequencyWords-MIT.txt).

### 1.5 Tatoeba — CC BY 2.0 FR

- Source: <https://tatoeba.org/> (English–Persian sentence pairs)
- Used for: example sentences that have a real Persian translation. Examples from Wiktionary without a Persian translation are shown as English-only; the app never invents a translation.
- License: CC BY 2.0 FR — <https://creativecommons.org/licenses/by/2.0/fr/>
- Changes: sentence pairs were filtered for quality/length, matched to dictionary entries by the target word, deduplicated, and limited per entry. Attribution is also shown inside the app next to Tatoeba examples.

## 2. Fonts

### Vazirmatn — SIL Open Font License 1.1

- Source: <https://github.com/rastikerdar/vazirmatn>
- Files: `app/src/main/res/font/vazirmatn_regular.ttf`, `vazirmatn_medium.ttf`, `vazirmatn_bold.ttf`
- License: OFL 1.1, full text in [`LICENSES/Vazirmatn-OFL.txt`](LICENSES/Vazirmatn-OFL.txt). The font is embedded unmodified and is not sold on its own.

## 3. Software libraries

| Library | License | Use |
|---|---|---|
| AndroidX Core, Activity, Lifecycle, Navigation, WorkManager, DataStore | Apache 2.0 | Android runtime and architecture |
| Jetpack Compose (UI, Material 3, Foundation) | Apache 2.0 | User interface |
| Kotlin, Kotlin Coroutines | Apache 2.0 | Language and concurrency |
| Room | Apache 2.0 | Local user database |
| Google ML Kit Text Recognition (bundled Latin model) | Google APIs Terms of Service / ML Kit Terms | On-device OCR |
| Gson | Apache 2.0 | JSON backup |
| sqlite-jdbc (test only, not shipped in APK) | Apache 2.0 | JVM validation of the dictionary asset |

Apache 2.0 text: [`LICENSES/Apache-2.0.txt`](LICENSES/Apache-2.0.txt).

### ML Kit

ML Kit is provided by Google under the [Google APIs Terms of Service](https://developers.google.com/terms) and the [ML Kit Terms](https://developers.google.com/ml-kit/terms). WordPath uses the bundled text-recognition model, which runs on-device. The app has no `INTERNET` permission.

## 4. Data license summary

- Application source code: MIT (see `LICENSE`).
- Dictionary database and its contents derived from Wiktionary: **CC BY-SA 4.0**. If you redistribute the database or a modified version, you must keep the same license, credit the sources above, and indicate changes.
- Example sentences from Tatoeba: CC BY 2.0 FR, attributed in-app and here.
- Fonts: OFL 1.1.
