# Raw datasets (downloaded 2026-11-30, do not edit)

| Folder | Source | Licence |
|---|---|---|
| `crisisbench/humanitarian`, `crisisbench/informativeness` | https://huggingface.co/datasets/QCRI/CrisisBench-all-lang | CC BY-NC-SA 4.0 |
| `humaid/flood`, `humaid/earthquake` | https://huggingface.co/datasets/QCRI/HumAID-event-type | CC BY-NC-SA 4.0 |

Cite: Alam et al., CrisisBench (ICWSM 2021, arXiv:2004.06774); Alam et al., HumAID (ICWSM 2021, arXiv:2104.03090).
Non-commercial use only; attribution required.

## What is inside (checked 2026-11-30)
- CrisisBench humanitarian: 141,533 rows across all events. Fields: id, event, source, text, lang, lang_conf, class_label.
- `2015_nepal_earthquake`: 11,032 rows, all English, almost no Devanagari.
- Nepal humanitarian labels: not_humanitarian 5795, other_relevant_information 1343, donation_and_volunteering 963,
  sympathy_and_support 888, response_efforts 855, injured_or_dead_people 399, infrastructure_and_utilities_damage 310,
  missing_and_found_people 233, requests_or_needs 92, displaced_and_evacuations 86, caution_and_advice 40, personal_update 28.
- requests_or_needs across all events: 7,004 rows, of which 6,789 come from `disaster_events` (Figure Eight).
- HumAID event-type has no per-event name; flood 11,166 rows and earthquake 8,932 rows, with 10 humanitarian labels.
