#!/usr/bin/env python3
"""Создать дельту ХламOS и манифест с контрольными суммами в release/."""

import argparse
import json
import lzma
from pathlib import Path
import tempfile

from restore import (ARCHIVE, BASE, BLOCK, CLEAR, FORMAT, PATCH, RELEASE,
                     SAME, XOR, ZERO, metadata, verify, xor_block)


def encode(src, target, delta):
    for _ in range(BASE["size"] // BLOCK):
        block = target.read(BLOCK)
        old = src.read(BLOCK)
        if len(block) != BLOCK or len(old) != BLOCK:
            raise ValueError("неполный блок образа")
        if block == old:
            delta.write(SAME)
        elif block == ZERO:
            delta.write(CLEAR)
        else:
            delta.write(XOR + xor_block(old, block))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base", type=Path, help="исходный несжатый system.img")
    parser.add_argument("image", type=Path, help="готовая ХламOS .img")
    args = parser.parse_args()
    verify(args.base, BASE)
    if args.image.stat().st_size != BASE["size"]:
        raise ValueError("размер образа должен совпадать с базовым")
    RELEASE.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=RELEASE) as dirname:
        patch = Path(dirname) / PATCH
        with args.base.open("rb", buffering=1024 * 1024) as src, \
                args.image.open("rb", buffering=1024 * 1024) as target, \
                lzma.open(patch, "wb", preset=4) as delta:
            encode(src, target, delta)
        manifest = {
            "format": FORMAT,
            "block_size": BLOCK,
            "archive": ARCHIVE,
            "base": BASE,
            "delta": metadata(patch),
            "image": metadata(args.image),
        }
        info = Path(dirname) / "manifest.json"
        info.write_text(json.dumps(manifest, indent=2) + "\n", encoding="utf-8")
        patch.replace(RELEASE / PATCH)
        info.replace(RELEASE / "manifest.json")
    print(f"{manifest['delta']['size']} байт, {RELEASE / PATCH}")
    print(f"{manifest['image']['sha256']}  {args.image}")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, lzma.LZMAError) as error:
        raise SystemExit(f"Не удалось создать дельту. {error}") from None
