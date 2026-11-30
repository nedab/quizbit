# QuizBit for learning groups – one-pager (1 page)

**The idea:** the group creates **its own** question sets (CSV/Markdown – also with AI) and quizzes each other: offline, no account, no ads.

## 1. Create a question set (phone or PC)

CSV template in the app: **Menu → "📋 CSV template for PC …" → copy or share as file** (e.g. via WhatsApp to the group).

```csv
Set;Topic;Question;Opt1|Opt2|Opt3;Correct answer
"Grade 7 history";"WWII";"When did WWII start?";"1914|1939|1945";1939
```

- Separator `;`, text in quotes, options separated by `|`, answer = text or 1–3
- **At least 10 questions per set, 20–30 is better** – all options should be **similar in length/plausibility** (otherwise the correct one is guessable)
- Math/chemistry with `$…$`: `$7*8$`, `$\frac{1}{2} \cdot 10$` → `1/2 · 10`; `$H_2O$` → H₂O
- **File name schema:** `topic__q<QR count>__v<version>__<level>.csv`, e.g. `history-wwii__q2__v1__b1.csv`
- **Also with AI:** "Generate 20 quiz questions (3 options, one correct, similar-length options) as CSV on …" → paste into the template

## 2. Load into the app

**"Load CSV/Markdown file"** (file) or **"Paste text"** (straight from WhatsApp/notes). The app shows a preview with warnings before saving.

## 3. Share sets (phone to phone, no internet)

- **QR code:** set detail → "As QR code(s)" – other phone scans ("Scan QR code") → import preview. Small sets = 1 code.
- **File:** "Export/share set" → CSV/Markdown via WhatsApp/mail/Threema.
- **Online (only after consent):** Menu → "🌐 More questions …" → 77+ community sets or your own GitHub source.
- **Back up everything:** Menu → "Back up / share ALL sets (ZIP)" – restorable on any device.

## 4. Learn & compete

- Level system L0–L4 (card box): correct → +1 level, wrong → back to L0
- Round size selectable (3/5/10/20), rounds can be paused across days, "review mistakes", per-guest stats
- **Guests & leaderboard:** several profiles per device (e.g. "Anna", "Ben") – 🥇🥈🥉 local, shareable as image

## 5. For teachers: distribute

- Hand out this one-pager as **PDF** (repo: `docs/lerngruppen-handbuch.en.md`) or **printed on paper**
- Template CSV and sample sets are in the repo / in the app
- Community sets to load: [github.com/nedab/quizbit-sets](https://github.com/nedab/quizbit-sets) (contribute via PR – see CONTRIBUTING.md there)

*QuizBit: GPL-3.0, offline, no account/ads. App: [github.com/nedab/quizbit](https://github.com/nedab/quizbit)*
