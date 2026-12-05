"""Step 1: load the raw datasets, keep English rows, map labels to our 5 classes,
and split into train and test. The test set is 6 whole events (see TEST_EVENTS in common.py).

Run: python src/prepare_data.py
"""
import pandas as pd

from common import (RAW_DIR, PROCESSED_DIR, CRISISBENCH_MAP, HUMAID_MAP,
                    TEST_EVENTS, ASK_WORDS, clean_text)


def load_crisisbench():
    parts = []
    for split in ["train", "dev", "test"]:
        df = pd.read_json(RAW_DIR / "crisisbench" / "humanitarian" / f"{split}.json")
        parts.append(df)
    df = pd.concat(parts, ignore_index=True)
    df = df[df["lang"] == "en"]
    # crisislext6 was only labelled on-topic/off-topic, so it adds nothing useful for our classes
    df = df[df["source"] != "crisislext6"]
    df["label"] = df["class_label"].map(CRISISBENCH_MAP)
    df["dataset"] = "crisisbench"
    return df[["text", "label", "event", "dataset"]]


def load_humaid():
    parts = []
    for event_type in ["earthquake", "flood", "fire", "hurricane"]:
        for split in ["train", "dev", "test"]:
            df = pd.read_json(RAW_DIR / "humaid" / event_type / f"{split}.json")
            df = df.rename(columns={"tweet_text": "text"})
            df["event"] = "humaid_" + event_type   # HumAID has no event name, only the type
            parts.append(df)
    df = pd.concat(parts, ignore_index=True)
    df["label"] = df["class_label"].map(HUMAID_MAP)
    df["dataset"] = "humaid"
    return df[["text", "label", "event", "dataset"]]


def main():
    df = pd.concat([load_crisisbench(), load_humaid()], ignore_index=True)
    print("Rows loaded:", len(df))

    df = df.dropna(subset=["label"])
    df["clean_text"] = df["text"].apply(clean_text)
    df = df[df["clean_text"].str.len() > 3]

    # same tweet often appears in more than one source
    df = df.drop_duplicates(subset=["clean_text"])
    print("Rows after cleaning and removing duplicates:", len(df))

    test = df[df["event"].isin(TEST_EVENTS)]
    train = df[~df["event"].isin(TEST_EVENTS)]

    # clean the training labels only (the test set is left exactly as published)
    news_like = (train["label"] == "request") & ~train["clean_text"].str.contains(ASK_WORDS)
    train = train[~news_like]
    print("Dropped", int(news_like.sum()), "'request' rows that do not ask for anything (news)")

    PROCESSED_DIR.mkdir(parents=True, exist_ok=True)
    train.to_csv(PROCESSED_DIR / "train.csv", index=False)
    test.to_csv(PROCESSED_DIR / "test_events.csv", index=False)

    print("\nTrain rows:", len(train))
    print(train["label"].value_counts())
    print("\nTest rows (6 held-out events):", len(test))
    print(test["label"].value_counts())
    print(test["event"].value_counts())


if __name__ == "__main__":
    main()
