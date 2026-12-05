"""Step 2: exploratory data analysis. Saves charts to reports/figures/.

Run: python src/eda.py
"""
from collections import Counter

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import pandas as pd

from common import PROCESSED_DIR, FIGURES_DIR, CLASSES

STOP_WORDS = set("""the a an and or of to in on for is are was were be been it its this that with at by from
as rt we our you your i my me they them he she his her us not no so if but do does did have has had will can
just all about there their what who how when up out more than via amp new after""".split())


def bar_chart(counts, title, filename, color="#3d5a80"):
    plt.figure(figsize=(7, 3.5))
    counts.plot(kind="barh", color=color)
    plt.title(title)
    plt.xlabel("Number of messages")
    plt.gca().invert_yaxis()
    plt.tight_layout()
    plt.savefig(FIGURES_DIR / filename, dpi=120)
    plt.close()


def top_words(texts, n=15):
    counter = Counter()
    for t in texts:
        for w in str(t).split():
            if w not in STOP_WORDS and len(w) > 2 and not w.isdigit():
                counter[w] += 1
    return counter.most_common(n)


def main():
    FIGURES_DIR.mkdir(parents=True, exist_ok=True)
    train = pd.read_csv(PROCESSED_DIR / "train.csv")
    test = pd.read_csv(PROCESSED_DIR / "test_events.csv")

    print("Train shape:", train.shape, " Test shape:", test.shape)
    print("Missing values:\n", train.isna().sum())

    # 1. class balance
    bar_chart(train["label"].value_counts().reindex(CLASSES), "Training data: messages per class", "class_counts_train.png")
    bar_chart(test["label"].value_counts().reindex(CLASSES), "Test data (6 held-out events): messages per class", "class_counts_test.png", "#ee6c4d")

    # 2. message length
    train["words"] = train["clean_text"].str.split().str.len()
    print("\nAverage words per message by class:")
    print(train.groupby("label")["words"].mean().round(1))
    plt.figure(figsize=(7, 3.5))
    train["words"].clip(upper=40).hist(bins=40, color="#3d5a80")
    plt.title("Message length (words)")
    plt.xlabel("Words (40+ grouped)")
    plt.tight_layout()
    plt.savefig(FIGURES_DIR / "message_length.png", dpi=120)
    plt.close()

    # 3. most common words per class
    fig, axes = plt.subplots(1, 5, figsize=(16, 4))
    for ax, label in zip(axes, CLASSES):
        words = top_words(train[train["label"] == label]["clean_text"], 10)
        ax.barh([w for w, _ in words][::-1], [c for _, c in words][::-1], color="#3d5a80")
        ax.set_title(label)
    plt.tight_layout()
    plt.savefig(FIGURES_DIR / "top_words_per_class.png", dpi=120)
    plt.close()

    # 4. events in the training data
    print("\nTop 10 events in training data:")
    print(train["event"].value_counts().head(10))

    print("\nCharts saved in", FIGURES_DIR)


if __name__ == "__main__":
    main()
