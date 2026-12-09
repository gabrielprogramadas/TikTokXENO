"""Private deployment settings for the optional Xeno server components."""

import os

HERE = os.path.dirname(os.path.abspath(__file__))


def _owner_id():
    value = os.environ.get("XENO_OWNER_ID", "").strip()
    try:
        owner = int(value)
        return owner if owner > 0 else 0
    except (TypeError, ValueError):
        return 0


OWNER_ID = _owner_id()
TOKEN_FILE = os.environ.get(
    "XENO_BOT_TOKEN_FILE", os.path.join(HERE, "bot.txt"))


def bot_token():
    """Read a token from the process environment or a local ignored file."""
    token = os.environ.get("XENO_BOT_TOKEN", "").strip()
    if token:
        return token
    try:
        with open(TOKEN_FILE, encoding="utf-8") as handle:
            return handle.read().strip()
    except OSError:
        return ""
