"""Check a finished Tik Tok Star apk without a device.

Run after the build:
    py -3 check_build.py build/tiktokstar.apk
"""

from __future__ import annotations

import sys
import zipfile

from margyt import axml as axml_module
from margyt import manifest as manifest_module


def strings_in(data: bytes, needle: str) -> int:
    raw = needle.encode("utf-8")
    wide = needle.encode("utf-16-le")
    return data.count(raw) + data.count(wide)


def main(path: str) -> int:
    try:
        sys.stdout.reconfigure(encoding="utf-8")
    except Exception:
        pass
    apk = zipfile.ZipFile(path)
    bad = 0

    def ok(condition: bool, message: str) -> None:
        nonlocal bad
        print(("  ok   " if condition else "  FAIL ") + message)
        if not condition:
            bad += 1

    print("apk: %s" % path)
    names = apk.namelist()
    print("entries: %d" % len(names))

    manifest_raw = apk.read("AndroidManifest.xml")
    manifest = axml_module.Axml.parse(manifest_raw)
    package = manifest_module.package_name(manifest)
    print("package: %s" % package)
    ok(package == "com.zhiliaoapp.musically", "TikTok package name unchanged")

    ok(manifest_module.has_activity(manifest, "cat.narezany.margyt.SettingsActivity"),
       "Xeno settings activity declared")

    providers = {manifest.attr_string(node, "name"): node for node in manifest.elements("provider")}
    startup = providers.get("cat.narezany.margyt.MargyProvider")
    ok(startup is not None, "MargyProvider starts lifecycle hooks")
    if startup is not None:
        ok(manifest.attr_string(startup, "authorities") == package + ".margyt",
           "startup provider authority is package-scoped")
        exported = manifest.attr(startup, "exported")
        ok(exported is not None and exported.data == 0, "startup provider is not exported")

    for component in ("StoreActivity", "PluginEditorActivity", "StreakAlarm"):
        ok(strings_in(manifest_raw, component) == 0, "no %s in the manifest" % component)

    stars = {"res/margyt/night.png", "res/margyt/light.png"}
    for entry in names:
        if entry.startswith("assets/margyt/") or (
                entry.startswith("res/margyt/") and entry not in stars):
            ok(False, "unexpected MargyT asset %s" % entry)
            break
    else:
        ok(True, "only the two star icons under res/margyt")

    for alias in ("cat.narezany.margyt.Icon0", "cat.narezany.margyt.Icon1"):
        ok(strings_in(manifest_raw, alias) > 0, "%s declared in the manifest" % alias)
    ok(strings_in(manifest_raw, "Xeno") > 0, "aliases carry the app name")

    # Enabled is a typed boolean, so it needs reading rather than searching.
    enabled = {}
    for node in manifest.nodes:
        if node.kind != axml_module.RES_XML_START_ELEMENT:
            continue
        if manifest.pool.get(node.name) not in ("activity", "activity-alias"):
            continue
        name = manifest.attr_string(node, "name")
        if not name:
            continue
        flag = manifest.attr(node, "enabled")
        enabled[name] = bool(flag.data) if flag is not None else True
    ok(enabled.get("cat.narezany.margyt.Icon0") is True,
       "the dark Xeno icon is the default launcher entry")
    ok(enabled.get("cat.narezany.margyt.Icon1") is False,
       "the light icon is off until it is chosen")
    ok(enabled.get("com.ss.android.ugc.aweme.splash.SplashActivity") is False,
       "TikTok's own launcher entry is off")

    dexes = [n for n in names if n.endswith(".dex")]
    needles = [
        "Lcat/narezany/margyt/SettingsActivity;",
        "Lcat/narezany/margyt/Region;",
        "Lcat/narezany/margyt/SettingsCell;",
        "Lcat/narezany/margyt/VectorPath;",
        "Lcat/narezany/margyt/Feed;",
        "Lcat/narezany/margyt/Launcher;",
        "Xeno",
        "Настройки",
        "Appearance",
        "Сменить регион",
        "Страна",
        "Убирать рекламу",
        "Скрыть трансляции",
        "Скрыть фото-посты",
        "Иконка",
    ]
    hits = {needle: 0 for needle in needles}
    holders = {needle: [] for needle in needles}
    nav_hits = {needle: 0 for needle in (
        "Lcat/narezany/margyt/NavBar;", "Lcat/narezany/margyt/NavPlan;", "nav_capsule")}
    for name in dexes:
        data = apk.read(name)
        for needle in needles:
            seen = strings_in(data, needle)
            if seen:
                hits[needle] += seen
                holders[needle].append(name)
        for needle in nav_hits:
            nav_hits[needle] += strings_in(data, needle)
        del data
    for needle in needles:
        ok(hits[needle] > 0, "dex carries %s" % needle)
    for needle, count in nav_hits.items():
        ok(count > 0, "MargyT bottom bar implementation is present: %s" % needle)

    # A patched TikTok dex must now name the mod's Region class; the class did
    # not exist in the original dex at all. Same for the settings row.
    for needle, wanted in (
        ("Lcat/narezany/margyt/Region;", 2),
        ("Lcat/narezany/margyt/SettingsCell;", 2),
    ):
        ok(len(holders[needle]) >= wanted,
           "%s in %d dex files: %s" % (needle, len(holders[needle]),
                                       ", ".join(sorted(holders[needle]))))

    print("\n%s" % ("all checks passed" if not bad else "%d check(s) failed" % bad))
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1] if len(sys.argv) > 1 else "build/tiktokstar.apk"))
