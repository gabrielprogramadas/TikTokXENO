"""Give a patched apk a version code the device has not seen yet.

Vivo's installer refuses to replace an app that carries the very same
version code: it stops with a "the same version is installed" dialog and
asks the user to confirm a reinstall.  Every build of the mod used the
version code of the patched TikTok, so every update of the mod hit that
dialog.

The visible version (the one the app and the store show) stays the TikTok
version; only the numeric install counter moves, and it only ever moves
up, so an update is always an update and never a downgrade.
"""

from __future__ import annotations

import os
from typing import Optional

from .apkzip import Apk
from .axml import Axml
from . import manifest as manifest_module

COUNTER = "versioncode.txt"


def _read_counter(directory: str) -> int:
    path = os.path.join(directory, COUNTER)
    try:
        with open(path, "r", encoding="utf-8") as handle:
            return int(handle.read().strip() or "0")
    except (OSError, ValueError):
        return 0


def _write_counter(directory: str, value: int) -> None:
    path = os.path.join(directory, COUNTER)
    try:
        os.makedirs(directory, exist_ok=True)
        with open(path, "w", encoding="utf-8") as handle:
            handle.write(str(value))
    except OSError:
        pass


def next_code(base_code: int, directory: str, floor: int = 0) -> int:
    """The next free version code: above the last build and above the floor."""
    used = _read_counter(directory)
    code = max(base_code, used, floor) + 1
    _write_counter(directory, code)
    return code


def stamp_apk(apk: Apk, directory: str, floor: int = 0) -> int:
    """Raise the version code of an open apk, ready to be written out."""
    axml = Axml.parse(apk.read("AndroidManifest.xml"))
    base = manifest_module.version_code(axml)
    code = next_code(base, directory, floor)
    manifest_module.set_version_code(axml, code)
    apk.replace("AndroidManifest.xml", axml.build())
    return code


def stamp(apk_path: str, out_path: Optional[str] = None,
          directory: Optional[str] = None, floor: int = 0) -> int:
    """Raise the version code of an apk and write it out again.

    The file is written beside itself and moved over the old one: the
    writer opens the apk for writing, and the old one is still being read
    from at that moment, so writing over it in place leaves half an apk
    behind.
    """
    apk = Apk(apk_path)
    where = directory or os.path.dirname(os.path.abspath(apk_path))
    code = stamp_apk(apk, where, floor)
    target = out_path or apk_path
    if os.path.abspath(target) == os.path.abspath(apk_path):
        part = target + ".stamped"
        apk.write(part)
        os.replace(part, target)
    else:
        apk.write(target)
    return code


def main(argv: list) -> int:
    if not argv:
        print("usage: stamp <apk> [out] [floor]")
        return 2
    apk_path = argv[0]
    out_path = argv[1] if len(argv) > 1 else None
    floor = int(argv[2]) if len(argv) > 2 else 0
    code = stamp(apk_path, out_path, None, floor)
    print(code)
    return 0


if __name__ == "__main__":
    import sys
    raise SystemExit(main(sys.argv[1:]))
