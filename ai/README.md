# Sahayog AI module

Sorts a disaster message into one of 5 classes:

| Class | Meaning | Example |
|---|---|---|
| request | someone asks for help | "Need food and water for 20 families in Gorkha" |
| people_affected | injured, dead, missing or displaced people | "Elderly woman injured after wall fell" |
| damage | buildings, roads, bridges, power | "Bridge destroyed near Melamchi" |
| help_offered | donations, volunteers, relief work | "Our club is collecting blankets" |
| not_actionable | prayers, news, opinions | "Praying for everyone affected" |

## Run it

```
cd ai
.venv\Scripts\activate          (first time: python -m venv .venv, then pip install -r requirements.txt)
python src/build_places.py      # geojson -> database/places.csv + seed_places.sql
python src/prepare_data.py      # raw JSON -> data/processed/train.csv, test_events.csv
python src/eda.py               # charts -> reports/figures/
python src/train.py             # compare, tune, test, export -> web/storage/model/sahayog_model.json
```

To retrain with coordinator corrections: in the website go to Admin → AI feedback → Download CSV, save the file as `ai/data/feedback_export.csv`, then run `python src/retrain_from_feedback.py`.

## Data

This is a **prototype trained on foreign disaster data**. It is English only. Real Nepali reports would need retraining, and coordinator corrections are collected for exactly that.

- **Training data:** CrisisBench (English, without the crisislext6 source, which only has on-topic/off-topic labels) and HumAID. That is 126,791 messages after cleaning.
- **Label cleaning (training only):** 4,245 rows labelled "request" did not ask for anything. They were news, e.g. "UNHCR is supplying non-food items". They are dropped if they contain no asking word (`ASK_WORDS` in `src/common.py`). The test sets are not changed.
- **Test set 1, held-out events:** 6 whole disasters that are never used for training or tuning (22,829 tweets): Nepal 2015 earthquake, Philippines 2014 typhoon, Chile 2014 earthquake, Alberta 2013 floods, Colorado 2012 wildfires and Joplin 2011 tornado.
- **Test set 2, direct messages (`data/direct_test.csv`):** 125 messages (25 per class) written the way people report to Sahayog, e.g. "please send rescue team", "bridge washed away". They were written and frozen *before* the model was changed and are never trained on. They are written by the team, not real reports, so treat this as a sanity check, not proof.
- **Label mapping:** in `src/common.py`. For example, `injured_or_dead_people`, `missing_and_found_people` and `displaced_and_evacuations` all become `people_affected`.
- **Sources and licence:** see `data/raw/SOURCES.md` (CC BY-NC-SA 4.0, non-commercial, attribution required).

## Method

1. **Clean:** lowercase, remove links and @mentions, keep only letters and digits, and shorten "helppppp" to "helpp". PHP does exactly the same in `Classifier::clean()`.
2. **Features:** TF-IDF on single words and word pairs (min_df=3, 20,000 terms, sublinear tf).
3. **Compare** Naive Bayes, Logistic Regression and Linear SVM with **grouped 5-fold cross-validation**. A whole disaster event stays in one fold, so the score shows how the model does on a disaster it has never seen.
4. **GridSearchCV** for the C value of Logistic Regression.
5. **Test** once on both test sets.
6. **Request rule after the model:** the tweets taught the model that "rescue" means a rescue that already happened (weight +7.4 for help_offered). So the rule says: if a message has a clear asking phrase ("please send", "we need", "need an ambulance"…) and a need word, and no offer words ("ready to", "donate", "available"…), it is a request. The website shows when the rule changed the answer. On the held-out tweets it changes 4 of 22,829 messages.
7. **Unsure:** if the model is below 50% sure, the website says "unsure, a coordinator will check".
8. **Export** the vocabulary, IDF values, weights and intercepts to JSON. PHP computes TF-IDF, then the scores, then softmax. `php web/scripts/check_model.php` checks that PHP gives the same probabilities and the same rule result.

## Results (run of 5 Dec 2026)

| Model | CV macro-F1 | Held-out events | Direct messages |
|---|---|---|---|
| Baseline (always "not_actionable") | 0.142 | 0.178 | 0.067 |
| Naive Bayes | 0.588 | 0.450 | 0.763 |
| **Logistic Regression** | **0.677** | 0.465 | **0.877** |
| Linear SVM | 0.670 | 0.462 | 0.797 |

The best C was 1.0. With the request rule, the direct-message score goes to **0.885**. Logistic Regression wins on both tests and gives probabilities, which we show as "confidence".

**Before vs after the label cleaning** (same test sets): held-out events 0.460 → 0.465, direct messages 0.838 → 0.877. (The CV number went up more, but part of that is because the noisy rows were removed from CV too, so we don't quote it as an improvement.)

**Held-out events per disaster:** Nepal earthquake 0.476, Chile earthquake 0.467, Colorado wildfires 0.408, Alberta floods 0.394, Joplin tornado 0.372, Philippines typhoon 0.347.

| Class | Events precision | Events recall | Direct F1 |
|---|---|---|---|
| request | 0.04 | 0.26 | 0.92 |
| people_affected | 0.34 | 0.67 | 0.82 |
| damage | 0.33 | 0.45 | 0.89 |
| help_offered | 0.59 | 0.50 | 0.87 |
| not_actionable | 0.91 | 0.83 | 0.92 |

**Why the two test sets disagree so much:** the tweet test is very hard for "request". Only 151 of 22,829 tweets are requests, and the published labels are noisy, so a few wrong guesses make precision tiny. Direct messages say what they need, which is what Sahayog actually receives. The honest summary: the model is good at clear reports, weak at noisy social media, and every incident is still checked by a person.

Charts are in `reports/figures/`: class counts, message length, top words per class, model comparison and both confusion matrices. All numbers are in `reports/metrics.json`.

## What is ML and what is rules

| Part | How | Where |
|---|---|---|
| Message class | ML (Logistic Regression) | `train.py` → `web/app/services/Classifier.php` |
| Request correction | rule after the model (asking phrase + need, no offer words) | `is_clear_request()` / `TextRules::isClearRequest()` |
| Need type (rescue/medical/food/shelter) | keyword rules | `TextRules::needs()` |
| Urgency | keyword + category + people rules | `TextRules::urgency()` |
| People count | regular expressions | `TextRules::peopleCount()` |
| Place | exact + fuzzy (levenshtein) match on 822 places | `PlaceMatcher.php` |
| Duplicates | same place + open in last 48 h + same need + word overlap (Jaccard) | `DuplicateFinder.php` |
| Trust score | weighted signals, starts at 50 | `TrustScorer.php` / `TrustScorer.java` |
