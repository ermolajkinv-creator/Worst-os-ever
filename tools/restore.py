#!/usr/bin/env python3
"""Собирает проверенный образ ХламOS на диске. Устройства не затрагиваются."""

import argparse
import gzip
import hashlib
import json
import lzma
import os
from pathlib import Path
import tempfile
from urllib.request import urlopen


ROOT = Path(__file__).resolve().parents[1]
RELEASE = ROOT / "release"
NAME = "HlamOS-13-arm64-bvN-TEST2"
PATCH = NAME + ".delta.xz"
FORMAT = "hlamos-blocks-v1"
ARCHIVE = {
    "url": "https://downloads.sourceforge.net/project/andyyan-gsi/lineage-20-td/"
           "lineage-20.0-20251021-UNOFFICIAL-arm64_bvN.img.gz",
    "size": 996480399,
    "sha256": "7b2b92393efe83e21c35c6063c33006257947e791455a44681edc22852599408",
}
BASE = {
    "size": 2242465792,
    "sha256": "ed05812760984af2a36514ceb487fde58705de636a2f849a6722e59d5016baf4",
}

# A one-byte opcode per block. Only XOR is followed by 4096 bytes of data.
BLOCK = 4096
ZERO = bytes(BLOCK)
SAME, CLEAR, XOR = b"\x00", b"\x01", b"\x02"


def xor_block(left, right):
    value = int.from_bytes(left, "little") ^ int.from_bytes(right, "little")
    return value.to_bytes(BLOCK, "little")


def metadata(path):
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(1024 * 1024), b""):
            digest.update(chunk)
    return {"size": path.stat().st_size, "sha256": digest.hexdigest()}


def verify(path, expected):
    if path.stat().st_size != expected["size"] or metadata(path)["sha256"] != expected["sha256"]:
        raise ValueError(f"размер или SHA-256 не совпадает для {path.name}")


def copy_checked(stream, path, expected):
    remaining = expected["size"]
    digest = hashlib.sha256()
    with path.open("xb") as target:
        while chunk := stream.read(1024 * 1024):
            remaining -= len(chunk)
            if remaining < 0:
                raise ValueError(f"{path.name} превышает ожидаемый размер")
            digest.update(chunk)
            target.write(chunk)
    if remaining or digest.hexdigest() != expected["sha256"]:
        raise ValueError(f"размер или SHA-256 не совпадает для {path.name}")


def prepare_base(source, tmp):
    if source is None:
        print("Скачиваю базу LineageOS 20 TD с SourceForge…", flush=True)
        source = tmp / "lineage.img.gz"
        with urlopen(ARCHIVE["url"], timeout=90) as response:
            copy_checked(response, source, ARCHIVE)
    elif source.suffix.lower() == ".gz":
        verify(source, ARCHIVE)
    else:
        verify(source, BASE)
        return source
    print("Распаковываю базу…", flush=True)
    raw = tmp / "system.img"
    with gzip.open(source, "rb") as stream:
        copy_checked(stream, raw, BASE)
    return raw


def restore_blocks(base, patch, output, size):
    if size != BASE["size"] or size % BLOCK:
        raise ValueError("неверный размер образа")
    with base.open("rb", buffering=1024 * 1024) as src, lzma.open(patch) as delta, \
            output.open("xb", buffering=1024 * 1024) as dest:
        for _ in range(size // BLOCK):
            block = src.read(BLOCK)
            code = delta.read(1)
            if code == CLEAR:
                block = ZERO
            elif code == XOR:
                diff = delta.read(BLOCK)
                if len(diff) != BLOCK:
                    raise ValueError("неполная дельта")
                block = xor_block(block, diff)
            elif code != SAME:
                raise ValueError("некорректная или неполная дельта")
            dest.write(block)
        if delta.read(1):
            raise ValueError("лишние данные в дельте")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base", nargs="?", type=Path,
                        help="оригинальная .img или .img.gz Andy Yan, иначе скачать")
    parser.add_argument("--output", type=Path, default=ROOT / "out" / (NAME + ".img"))
    args = parser.parse_args()
    output = args.output
    if os.path.lexists(output):
        raise FileExistsError(f"{output} уже существует. Выберите другой путь через --output")
    manifest = json.loads((RELEASE / "manifest.json").read_text(encoding="utf-8"))
    if (manifest["format"] != FORMAT or manifest["block_size"] != BLOCK
            or manifest["base"] != BASE or manifest["archive"] != ARCHIVE):
        raise ValueError("манифест не соответствует версии скрипта")
    patch = RELEASE / PATCH
    verify(patch, manifest["delta"])
    output.parent.mkdir(exist_ok=True, parents=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as tempdir:
        tmp = Path(tempdir)
        base = prepare_base(args.base, tmp)
        image = tmp / "restored.img"
        print("Восстанавливаю образ и проверяю SHA-256…", flush=True)
        restore_blocks(base, patch, image, manifest["image"]["size"])
        verify(image, manifest["image"])
        # Publish atomically on the same filesystem. Never replace existing data.
        os.link(image, output)
    print(f"{manifest['image']['sha256']}  {output}")


if __name__ == "__main__":
    try:
        main()
    except (OSError, EOFError, ValueError, KeyError, lzma.LZMAError) as error:
        raise SystemExit(f"Не удалось восстановить образ. {error}") from None
