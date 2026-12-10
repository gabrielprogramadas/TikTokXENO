"""Small source readers shared by runtime-focused tests."""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[1]


def method(file, signature):
    text = (ROOT / "inject/java/cat/narezany/margyt" / file).read_text(encoding="utf-8")
    start = text.index(signature)
    opening = text.index("{", start)
    depth = 1
    end = opening + 1
    while depth:
        if text[end] == "{":
            depth += 1
        elif text[end] == "}":
            depth -= 1
        end += 1
    return text[start:end]
