"""Step 4 (repeat any time): retrain the model with the coordinators' corrections.

1. In the website go to Admin > Feedback and click "Download CSV"
2. Save the file as ai/data/feedback_export.csv
3. Run: python src/retrain_from_feedback.py

Corrections are added to the training data and the model is exported again.
Messages marked as fake are skipped (fake does not mean the category was wrong).
"""
import pandas as pd

from common import AI_DIR, PROCESSED_DIR, CLASSES, clean_text
import train

EXPORT_PATH = AI_DIR / "data" / "feedback_export.csv"


def main():
    if not EXPORT_PATH.exists():
        print("No file at", EXPORT_PATH, "- download it from Admin > Feedback first.")
        return
    fb = pd.read_csv(EXPORT_PATH)
    fb = fb[fb["verdict"] != "fake"]
    fb = fb[fb["new_category"].isin(CLASSES)]
    fb["clean_text"] = fb["raw_text"].apply(clean_text)
    fb = fb.rename(columns={"new_category": "label"})[["clean_text", "label"]]
    PROCESSED_DIR.mkdir(parents=True, exist_ok=True)
    fb.to_csv(PROCESSED_DIR / "feedback.csv", index=False)
    print(len(fb), "corrections saved. Retraining...")
    train.main()


if __name__ == "__main__":
    main()
