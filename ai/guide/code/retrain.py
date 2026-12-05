"""Retrain the category model with coordinator corrections.

Run from the ai folder:   python retrain.py
Input : data/feedback/label_feedback.csv   (columns: text,new_label), exported from MySQL
Output: a new models/category_model.joblib + sahayog_model.json + parity_cases.json, only if it is not worse
"""
import json
import sys
from datetime import datetime
from pathlib import Path

import numpy as np
import pandas as pd
import joblib
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import f1_score
from sklearn.pipeline import Pipeline

sys.path.append("src")
from sahayog_text import clean_text

FEEDBACK_WEIGHT = 3.0          # one coordinator correction counts like 3 tweets
MODELS = Path("models")

train = pd.read_csv("data/processed/train.csv")
test = pd.read_csv("data/processed/test_nepal.csv")
fb = pd.read_csv("data/feedback/label_feedback.csv")
fb = fb[fb["new_label"].isin(train["label"].unique())].drop_duplicates("text")
print("usable feedback rows:", len(fb))
if len(fb) < 50:
    sys.exit("Not enough feedback yet (need at least 50). Nothing changed.")

# keep 20% of the feedback aside: it tells us how well each model does on REAL Sahayog messages
fb_test = fb.sample(frac=0.2, random_state=0)
fb_train = fb.drop(fb_test.index)

X = pd.concat([train["text"], fb_train["text"]]).map(clean_text)
y = pd.concat([train["label"], fb_train["new_label"]])
weights = np.concatenate([np.ones(len(train)), np.full(len(fb_train), FEEDBACK_WEIGHT)])

new = Pipeline([
    ("tfidf", TfidfVectorizer(ngram_range=(1, 2), min_df=2, max_features=50000, sublinear_tf=True)),
    ("clf", LogisticRegression(max_iter=3000, class_weight="balanced")),
])
new.fit(X, y, clf__sample_weight=weights)
old = joblib.load(MODELS / "category_model.joblib")

def scores(model):
    nepal = f1_score(test["label"], model.predict(test["text"].map(clean_text)), average="macro")
    real = f1_score(fb_test["new_label"], model.predict(fb_test["text"].map(clean_text)), average="macro")
    return nepal, real

old_nepal, old_real = scores(old)
new_nepal, new_real = scores(new)
print(f"old model: Nepal macro-F1 {old_nepal:.3f} | Sahayog-message macro-F1 {old_real:.3f}")
print(f"new model: Nepal macro-F1 {new_nepal:.3f} | Sahayog-message macro-F1 {new_real:.3f}")

# accept only if better on real messages and not clearly worse on Nepal
if not (new_real >= old_real and new_nepal >= old_nepal - 0.01):
    sys.exit("REJECTED: keeping the old model.")

version = "v" + datetime.now().strftime("%Y%m%d-%H%M")
joblib.dump(old, MODELS / f"category_model_before_{version}.joblib")     # backup, so you can roll back
joblib.dump(new, MODELS / "category_model.joblib")

vec, clf = new.named_steps["tfidf"], new.named_steps["clf"]
export = {
    "model_version": version,
    "classes": [str(c) for c in clf.classes_],
    "intercept": [round(float(b), 6) for b in clf.intercept_],
    "ngram_max": vec.ngram_range[1],
    "sublinear_tf": bool(vec.sublinear_tf),
    "terms": {t: [round(float(vec.idf_[j]), 6)] + [round(float(w), 6) for w in clf.coef_[:, j]]
              for t, j in vec.vocabulary_.items()},
}
with open(MODELS / "sahayog_model.json", "w", encoding="utf-8") as f:
    json.dump(export, f, separators=(",", ":"))

cases = []
for t in test.sample(500, random_state=2)["text"].tolist() + fb_test["text"].tolist():
    c = clean_text(t)
    p = new.predict_proba([c])[0]
    cases.append({"text": t, "clean": c, "label": str(new.classes_[p.argmax()]),
                  "proba": {str(k): float(v) for k, v in zip(new.classes_, p)}})
with open(MODELS / "parity_cases.json", "w", encoding="utf-8") as f:
    json.dump(cases, f, ensure_ascii=False)

print(f"ACCEPTED: model {version} saved. Now run:  php php/parity_test.php")
