"""Shared helpers for all AI scripts: paths, text cleaning and label mapping."""
import re
from pathlib import Path

AI_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = AI_DIR / "data"
RAW_DIR = DATA_DIR / "raw"
PROCESSED_DIR = AI_DIR / "data" / "processed"
REPORTS_DIR = AI_DIR / "reports"
FIGURES_DIR = REPORTS_DIR / "figures"
MODELS_DIR = AI_DIR / "models"

# The PHP site reads the model from here
WEB_MODEL_PATH = AI_DIR.parent / "web" / "storage" / "model" / "sahayog_model.json"

CLASSES = ["request", "people_affected", "damage", "help_offered", "not_actionable"]

# CrisisBench humanitarian labels -> our 5 classes
CRISISBENCH_MAP = {
    "requests_or_needs": "request",
    "injured_or_dead_people": "people_affected",
    "missing_and_found_people": "people_affected",
    "displaced_and_evacuations": "people_affected",
    "infrastructure_and_utilities_damage": "damage",
    "donation_and_volunteering": "help_offered",
    "response_efforts": "help_offered",
    "not_humanitarian": "not_actionable",
    "other_relevant_information": "not_actionable",
    "sympathy_and_support": "not_actionable",
    "caution_and_advice": "not_actionable",
    "personal_update": "not_actionable",
}

# HumAID labels -> our 5 classes
HUMAID_MAP = {
    "requests_or_urgent_needs": "request",
    "injured_or_dead_people": "people_affected",
    "missing_or_found_people": "people_affected",
    "displaced_people_and_evacuations": "people_affected",
    "infrastructure_and_utility_damage": "damage",
    "rescue_volunteering_or_donation_effort": "help_offered",
    "not_humanitarian": "not_actionable",
    "other_relevant_information": "not_actionable",
    "sympathy_and_support": "not_actionable",
    "caution_and_advice": "not_actionable",
}

# Whole events kept out of training and used only for the final test.
# Different disaster types and countries, so the test shows how the model does on a new disaster.
TEST_EVENTS = [
    "2015_nepal_earthquake",
    "2014_philippines_typhoon-hagupit",
    "2014_chile_earthquake",
    "2013_alberta_floods",
    "2012_colorado_wildfires",
    "2011_joplin_tornado-a121571",
]

# Some training rows labelled "request" are really news ("UNHCR is supplying...").
# A real request almost always has one of these words, so request rows without any are dropped.
ASK_WORDS = re.compile(r"\b(need|needs|needed|needing|please|pls|plz|help|send|require|required|"
                       r"requesting|request|want|urgent|urgently|lack|lacking|short of|running out|"
                       r"no food|no water|hungry|starving|asking)\b")

# The request rule used after the model (same rule in PHP: TextRules::isClearRequest).
# The tweets taught the model that "rescue" means a rescue that already happened,
# so "please send rescue team" can come out as help_offered. This rule fixes that.
ASK_PHRASE = re.compile(r"\b(please send|pls send|send (a |an |the )?(rescue|ambulance|doctor|boat|boats|helicopter)|"
                        r"we need|i need|we urgently need|need (a |an )?(rescue|ambulance|doctor)|rescue us|evacuate us)\b")
NEED_WORD = re.compile(r"\b(rescue|ambulance|doctor|medicine|medical|first aid|food|water|rice|tent|tents|tarpaulin|"
                       r"blanket|blankets|shelter|boat|boats|helicopter|evacuate|blood|insulin|help|trapped|stuck|stranded)\b")
OFFER_WORD = re.compile(r"\b(offering|offer|we can|i can|available|ready to|donate|donated|donation|free|"
                        r"volunteers welcome|distributed|delivering|deployed|reached|arrived|rescued|anyone who)\b")


def is_clear_request(cleaned):
    """True if the message clearly asks for help: an asking phrase + a need, and it is not an offer."""
    return bool(ASK_PHRASE.search(cleaned) and NEED_WORD.search(cleaned) and not OFFER_WORD.search(cleaned))


def clean_text(text):
    """Same steps as Classifier::clean() in PHP. If you change one, change both."""
    text = str(text).lower()
    text = re.sub(r"https?://\S+|www\.\S+", " ", text)   # links
    text = re.sub(r"@\w+", " ", text)                    # @mentions
    text = re.sub(r"&amp;", " and ", text)
    text = re.sub(r"[^a-z0-9\s]", " ", text)             # keep letters, digits, spaces (drops # and emojis)
    text = re.sub(r"(.)\1{2,}", r"\1\1", text)           # "helppppp" -> "helpp"
    text = re.sub(r"\s+", " ", text).strip()
    return text
