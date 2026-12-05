"""Step 3: compare three models, tune the best one, test it and export it.

1. Naive Bayes, Logistic Regression and Linear SVM, all on the same TF-IDF features
2. Grouped 5-fold cross-validation (a whole event is kept together in one fold,
   so the model is always tested on a disaster it has not seen)
3. GridSearchCV to pick the C value of Logistic Regression
4. Final test on two sets that were never used for training:
   - 6 held-out disaster events (real tweets, different countries and disaster types)
   - data/direct_test.csv: 125 messages written like the reports Sahayog receives
5. Export to JSON so PHP can make predictions without Python

Run: python src/train.py
"""
import json
from datetime import date

import joblib
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (classification_report, confusion_matrix, f1_score,
                             ConfusionMatrixDisplay)
from sklearn.model_selection import GroupKFold, GridSearchCV, cross_val_score
from sklearn.naive_bayes import MultinomialNB
from sklearn.pipeline import Pipeline
from sklearn.svm import LinearSVC
from sklearn.dummy import DummyClassifier

from common import (DATA_DIR, PROCESSED_DIR, FIGURES_DIR, REPORTS_DIR, MODELS_DIR,
                    WEB_MODEL_PATH, CLASSES, ASK_WORDS, clean_text, is_clear_request)

MODEL_VERSION = "lr-" + date.today().isoformat()


def make_vectorizer():
    # Keep these settings simple: PHP has to copy them exactly
    return TfidfVectorizer(ngram_range=(1, 2), min_df=3, max_features=20000,
                           sublinear_tf=True)


def actionable_recall(y_true, y_pred):
    """Of the messages that need action, how many did we NOT throw away as not_actionable?"""
    y_true = np.array(y_true)
    y_pred = np.array(y_pred)
    actionable = y_true != "not_actionable"
    return float((y_pred[actionable] != "not_actionable").mean())


def with_rule(texts, predictions):
    """Apply the request rule after the model, the same way PHP does."""
    return np.array(["request" if is_clear_request(t) else p for t, p in zip(texts, predictions)])


def save_confusion_matrix(y_true, y_pred, title, filename):
    cm = confusion_matrix(y_true, y_pred, labels=CLASSES)
    ConfusionMatrixDisplay(cm, display_labels=CLASSES).plot(cmap="Blues", xticks_rotation=30, colorbar=False)
    plt.title(title)
    plt.tight_layout()
    plt.savefig(FIGURES_DIR / filename, dpi=120)
    plt.close()


def main():
    train = pd.read_csv(PROCESSED_DIR / "train.csv").dropna(subset=["clean_text"])
    test = pd.read_csv(PROCESSED_DIR / "test_events.csv").dropna(subset=["clean_text"])
    direct = pd.read_csv(DATA_DIR / "direct_test.csv")
    direct["clean_text"] = direct["text"].apply(clean_text)

    X, y, groups = train["clean_text"], train["label"], train["event"]
    X_test, y_test = test["clean_text"], test["label"]
    X_direct, y_direct = direct["clean_text"], direct["label"]

    cv = GroupKFold(n_splits=5)

    # ---- 1. compare models ----
    candidates = {
        "Baseline (always most common class)": DummyClassifier(strategy="most_frequent"),
        "Naive Bayes": MultinomialNB(alpha=0.5),
        "Logistic Regression": LogisticRegression(max_iter=1000, class_weight="balanced"),
        "Linear SVM": LinearSVC(class_weight="balanced"),
    }
    comparison = []
    for name, clf in candidates.items():
        pipe = Pipeline([("tfidf", make_vectorizer()), ("clf", clf)])
        scores = cross_val_score(pipe, X, y, cv=cv, groups=groups, scoring="f1_macro", n_jobs=-1)
        pipe.fit(X, y)
        events_f1 = f1_score(y_test, pipe.predict(X_test), average="macro")
        direct_f1 = f1_score(y_direct, pipe.predict(X_direct), average="macro")
        comparison.append({"model": name, "cv_macro_f1": round(scores.mean(), 3), "cv_std": round(scores.std(), 3),
                           "events_macro_f1": round(events_f1, 3), "direct_macro_f1": round(direct_f1, 3)})
        print(f"{name:38s} CV {scores.mean():.3f} (+/- {scores.std():.3f})  events {events_f1:.3f}  direct {direct_f1:.3f}")

    # ---- 2. tune Logistic Regression ----
    # We pick LR (not SVM) because it gives probabilities, which we show as "confidence"
    pipe = Pipeline([("tfidf", make_vectorizer()),
                     ("clf", LogisticRegression(max_iter=1000, class_weight="balanced"))])
    grid = GridSearchCV(pipe, {"clf__C": [0.3, 1.0, 3.0]}, cv=cv, scoring="f1_macro", n_jobs=-1)
    grid.fit(X, y, groups=groups)
    print("\nBest C:", grid.best_params_, " CV macro-F1:", round(grid.best_score_, 3))
    best = grid.best_estimator_

    # ---- 3a. test on the 6 held-out events ----
    y_pred = best.predict(X_test)
    events_f1 = f1_score(y_test, y_pred, average="macro")
    events_rule_f1 = f1_score(y_test, with_rule(X_test, y_pred), average="macro")
    act_recall = actionable_recall(y_test, y_pred)
    print("\nHeld-out events:\n", classification_report(y_test, y_pred, labels=CLASSES, zero_division=0))
    print(f"Actionable recall {act_recall:.3f}   with request rule: macro-F1 {events_f1:.3f} -> {events_rule_f1:.3f}")

    per_event = []
    for event, part in test.groupby("event"):
        f1 = f1_score(part["label"], best.predict(part["clean_text"]), average="macro")
        per_event.append({"event": event, "messages": len(part), "macro_f1": round(f1, 3)})
        print(f"  {event:38s} {len(part):6d} messages  macro-F1 {f1:.3f}")

    # ---- 3b. test on the direct messages ----
    d_pred = best.predict(X_direct)
    d_rule = with_rule(X_direct, d_pred)
    direct_f1 = f1_score(y_direct, d_pred, average="macro")
    direct_rule_f1 = f1_score(y_direct, d_rule, average="macro")
    print("\nDirect messages (model + rule):\n", classification_report(y_direct, d_rule, labels=CLASSES, zero_division=0))
    print(f"Direct macro-F1: model {direct_f1:.3f}, model + rule {direct_rule_f1:.3f}")

    FIGURES_DIR.mkdir(parents=True, exist_ok=True)
    save_confusion_matrix(y_test, y_pred, "Confusion matrix - 6 held-out events", "confusion_matrix_events.png")
    save_confusion_matrix(y_direct, d_rule, "Confusion matrix - direct messages", "confusion_matrix_direct.png")

    pd.DataFrame(comparison).plot(x="model", y=["cv_macro_f1", "events_macro_f1", "direct_macro_f1"], kind="barh",
                                  figsize=(8, 4), color=["#3d5a80", "#ee6c4d", "#98c1d9"])
    plt.xlabel("Macro-F1")
    plt.title("Model comparison")
    plt.tight_layout()
    plt.savefig(FIGURES_DIR / "model_comparison.png", dpi=120)
    plt.close()

    REPORTS_DIR.mkdir(parents=True, exist_ok=True)
    metrics = {
        "model_version": MODEL_VERSION,
        "comparison": comparison,
        "best_params": grid.best_params_,
        "best_cv_macro_f1": round(grid.best_score_, 3),
        "events_macro_f1": round(events_f1, 3),
        "events_macro_f1_with_rule": round(events_rule_f1, 3),
        "events_actionable_recall": round(act_recall, 3),
        "per_event": per_event,
        "events_report": classification_report(y_test, y_pred, labels=CLASSES, zero_division=0, output_dict=True),
        "direct_macro_f1": round(direct_f1, 3),
        "direct_macro_f1_with_rule": round(direct_rule_f1, 3),
        "direct_report": classification_report(y_direct, d_rule, labels=CLASSES, zero_division=0, output_dict=True),
    }
    with open(REPORTS_DIR / "metrics.json", "w") as f:
        json.dump(metrics, f, indent=2)

    # ---- 4. retrain on train + test events for the live app and export ----
    # the direct messages are never trained on, so they stay a fair check after retraining
    test_clean = test[~((test["label"] == "request") & ~test["clean_text"].str.contains(ASK_WORDS))]
    final_X = pd.concat([X, test_clean["clean_text"]])
    final_y = pd.concat([y, test_clean["label"]])
    feedback_path = PROCESSED_DIR / "feedback.csv"
    if feedback_path.exists():
        fb = pd.read_csv(feedback_path)
        print("Adding", len(fb), "coordinator corrections from feedback.csv")
        final_X = pd.concat([final_X, fb["clean_text"]])
        final_y = pd.concat([final_y, fb["label"]])
    best.fit(final_X, final_y)
    MODELS_DIR.mkdir(parents=True, exist_ok=True)
    joblib.dump(best, MODELS_DIR / "sahayog_lr.joblib")
    export_to_json(best, events_f1, direct_rule_f1)


def export_to_json(pipe, events_f1, direct_f1):
    tfidf = pipe.named_steps["tfidf"]
    clf = pipe.named_steps["clf"]

    # PHP needs: the word list, the IDF of each word, and one weight per word per class
    vocab = {term: int(i) for term, i in tfidf.vocabulary_.items()}
    model = {
        "version": MODEL_VERSION,
        "events_macro_f1": round(events_f1, 3),
        "direct_macro_f1": round(direct_f1, 3),
        "classes": [str(c) for c in clf.classes_],
        "ngram_max": 2,
        "sublinear_tf": True,
        "vocab": vocab,
        "idf": [round(float(v), 5) for v in tfidf.idf_],
        "coef": [[round(float(v), 5) for v in row] for row in clf.coef_],
        "intercept": [round(float(v), 5) for v in clf.intercept_],
    }
    WEB_MODEL_PATH.parent.mkdir(parents=True, exist_ok=True)
    with open(WEB_MODEL_PATH, "w") as f:
        json.dump(model, f)
    print("Model exported to", WEB_MODEL_PATH)

    # a few sentences with Python's answers, so we can check PHP gives the same numbers and the same rule result
    samples = [
        "Need food and water urgently in Gorkha, 20 families stuck",
        "2 people trapped under collapsed house in Barhabise, please send rescue team now",
        "Bridge destroyed and road blocked near Melamchi",
        "We are collecting donations for flood victims, contact us to volunteer",
        "We have a truck of drinking water ready to send, tell us where",
        "Praying for everyone affected by the earthquake",
    ]
    cleaned = [clean_text(s) for s in samples]
    probs = pipe.predict_proba(cleaned)
    check = [{"text": s, "rule": is_clear_request(c), "probs": {k: round(float(p), 4) for k, p in zip(clf.classes_, row)}}
             for s, c, row in zip(samples, cleaned, probs)]
    with open(WEB_MODEL_PATH.parent / "parity_samples.json", "w") as f:
        json.dump(check, f, indent=2)


if __name__ == "__main__":
    main()
