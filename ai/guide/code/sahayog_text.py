"""Shared text cleaning for Sahayog. PHP must do exactly the same steps."""
import re


def clean_text(text):
    """Lowercase, strip links/mentions/RT, keep only a-z 0-9, squash repeats."""
    t = text.lower()
    t = re.sub(r"https?://\S+|www\.\S+", " ", t, flags=re.ASCII)  # links
    t = re.sub(r"@[a-z0-9_]+", " ", t)                           # @mentions
    t = re.sub(r"\brt\b", " ", t, flags=re.ASCII)                 # retweet marker
    t = re.sub(r"[^a-z0-9]+", " ", t)                            # everything else -> space
    t = re.sub(r"([a-z])\1{2,}", r"\1\1", t)                     # helppp -> helpp
    return t.strip()
