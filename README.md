# Sahayog

AI-assisted relief coordination for disasters in Nepal. EKYA capstone, Team Third Degree.

Messages about disasters arrive from many channels: the website, SMS, pasted social media posts and hotline calls. Sahayog classifies each message with a machine learning model, finds the place, merges duplicates, scores how trustworthy it is, and puts the result in one prioritised list for coordinators.

| Part | Folder | Built with | Owner |
|---|---|---|---|
| Website (reporters, volunteers, coordinators, admin) | `web/` | PHP 8 MVC (no framework), MySQL, PDO, vanilla JS, Leaflet | Ishan |
| Relief Desk (desktop app for coordinators and hotline operators) | `desk/` | Java 17, Swing, JDBC, JUnit 5, Maven | Samyak |
| Message classifier | `ai/` | Python, pandas, scikit-learn | Bishesh |
| Shared database | `database/` | MySQL / MariaDB | everyone |

## How the parts connect

```
 website form ─┐
 SMS (/api/sms) ┼──> PHP IntakeService ──> MySQL <── JDBC ── Java Relief Desk
 bulk paste ────┤      │ Classifier (model JSON)            │
 hotline ───────┘      │ rules, places, duplicates, trust   │
   (Java calls /api/hotline) <──────────────────────────────┘
                       ▲
   ai/src/train.py ────┘ exports web/storage/model/sahayog_model.json
```

- The model is trained in Python and exported to JSON. PHP runs the same maths, so no Python is needed on the server. `php web/scripts/check_model.php` shows that PHP and Python give the same probabilities.
- The Java app reads and writes the same database over JDBC. For AI, it calls the PHP API, so both apps always agree.

## Setup (Windows + XAMPP)

1. Start **MySQL** in the XAMPP Control Panel.
2. Double-click `database\setup.bat`. It creates the `sahayog` database, loads 822 Nepal places, the demo accounts and 16 demo messages.
   It **deletes** any existing `sahayog` database.
3. Start the website:
   ```
   C:\xampp\php\php.exe -S 127.0.0.1:8000 -t web/public web/public/index.php
   ```
   Open http://127.0.0.1:8000. Use `127.0.0.1`, not `localhost`: on Windows, `php -S localhost` only listens on IPv6 and the Java app cannot reach it.
   (Or with Apache: put the project in `C:\xampp\htdocs\sahayog` and open http://localhost/sahayog/web/public/. Then set `api.base` in `desk/config.properties` to that address.)
4. Open `desk/` in IntelliJ as a Maven project and run `sahayog.App`. The working directory must be `desk/` so it finds `config.properties`.
5. Optional, for photo resizing and duplicate-photo detection: in `C:\xampp\php\php.ini` remove the `;` in front of `extension=gd`, then restart. Without GD, photos are still saved, but only exact copies are detected.

### If something does not work

- **The AI box says "not available" or pages show an error:** MySQL is not running. Start it in XAMPP. The AI needs the database to look up places. The details are in `web/storage/logs/error.log`.
- **The Relief Desk cannot reach the AI or hotline:** the website must run on `127.0.0.1:8000`, or you must change `api.base` in `desk/config.properties`.

### Demo accounts

Every account uses the password `Sahayog@123`.

| Email | Role | Can use |
|---|---|---|
| admin@sahayog.test | admin | everything, plus the Admin pages |
| coordinator@sahayog.test | coordinator | website and Relief Desk: verify, assign, supplies |
| operator@sahayog.test | operator | Relief Desk hotline, bulk paste |
| volunteer@sahayog.test | volunteer | My tasks, confirm on the ground |
| reporter@sahayog.test | reporter | report, my reports |

New accounts get an email code. There is no mail server, so the code is written to `web/storage/logs/mail.log`.

### Trying the API

```
curl -X POST http://127.0.0.1:8000/api/classify -H "Content-Type: application/json" -d "{\"text\":\"Need food for 20 families in Gorkha\"}"
curl -X POST http://127.0.0.1:8000/api/sms -H "Content-Type: application/json" -H "X-Api-Key: dev-sahayog-key-change-me" -d "{\"from\":\"9800000000\",\"text\":\"House collapsed in Barhabise, 2 people trapped\"}"
```

## Tests

| What | Command | Result now |
|---|---|---|
| Java unit + database tests | `mvn test` in `desk/` (or right-click `src/test/java` in IntelliJ → Run tests) | 51 tests pass |
| PHP model = Python model | `php web/scripts/check_model.php` | 6/6 sentences match exactly (probabilities and rule) |
| AI evaluation | `python src/train.py` in `ai/` | see `ai/README.md` |

The two database tests in `DatabaseIntegrationTest` need MySQL running. If it isn't, they are skipped.

## Features

**Website.** Register, login and roles, with secure sessions, CSRF tokens, password hashing, rate limiting and an audit log. It also has:

- Quick report with a live AI suggestion as you type, plus optional photo and GPS.
- Tracking by report number.
- Incident list with search, filters and pagination.
- Incident page with messages, AI key words, trust breakdown, history and comments.
- Live map that polls every 15 s, with a public view that shows district counts only.
- Bulk paste, SMS endpoint, volunteer portal and confirm-on-the-ground.
- Dashboard built on an SQL view and a CTE.
- Admin pages for users, organisations, disaster zones, moderation, AI feedback export and the audit log.

**Relief Desk.** Login with the website's passwords (bcrypt). It has:

- A triage queue (`PriorityQueue` + `Comparator`).
- An incident window with status changes (enum rules plus optimistic locking).
- Team assignment with three strategies, safe when two coordinators click at once.
- Supplies sent in one transaction (all or nothing), with low-stock alerts and CSV import.
- Trust breakdown and recalculation, hotline screen, teams, and a situation report (2D array) with CSV export.

**AI.**

- 5 classes: request, people_affected, damage, help_offered and not_actionable.
- A prototype trained on foreign disaster tweets (CrisisBench + HumAID), English only. It is tested on 6 whole disasters never used in training, and on 125 direct test messages.
- 3-model comparison, grouped cross-validation, GridSearchCV, explainable key words, and retraining from coordinator corrections.
- A small request rule corrects the model when a message clearly asks for help, and the page shows when it did. Need type, urgency, people count, place and trust score are **rules**, not ML, and the code says so.

## Known limitations (be honest about these in the viva)

- The model is a prototype trained on foreign English tweets. On real tweets from new disasters it reaches macro-F1 0.47, and "request" precision is very low (0.04). On clear, direct messages it reaches 0.89. Low-confidence answers are marked "unsure", coordinators check everything, and their corrections retrain the model.
- Place matching only knows the 753 local levels and 75 districts. Neighbourhood names such as Balaju are not found, and the coordinator calls back.
- Duplicate detection needs a place. Without one, a human decides.
- SMS and email are simulated (no paid gateway).

## Folder guide

```
ai/         Python: prepare data, EDA, train, export, retrain (see ai/README.md)
database/   schema.sql (tables, view, indexes), seeds, setup.bat
web/        app/core (router, DB, auth, CSRF), app/controllers, app/models,
            app/services (AI pipeline), app/views, public/ (only folder the browser can reach)
desk/       src/main/java/sahayog/{model, trust, strategy, db, service, ui}, src/test/java
```
