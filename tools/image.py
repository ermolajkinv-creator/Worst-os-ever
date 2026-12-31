#!/usr/bin/env python3
"""Build a test Android 13 ARM64 GSI offline, without mounting or flashing anything."""
import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess as sp
import tempfile

import boot
from restore import BASE, NAME, ROOT, metadata, prepare_base

APPS = "Home Chaos Ads Boost Cleaner Ram Store Updates Wallpapers Weather Battery Cloud Antivirus News".split()
PROP = "/system/build.prop"
BOOT = "/system/product/media/bootanimation.zip"
SALT = "56acfa4a4dc6066673dc0915040e0f0255287d7c5a3f2eebcc1a537ebac92651"
IMAGE = "system.img"
CTX = b"u:object_r:system_file:s0\0"


def check(*args):
    sp.run(args, check=True)


def inspect(cmd):
    return sp.check_output(["debugfs", "-R", cmd, IMAGE], stderr=sp.DEVNULL)


def edit(commands):
    result = sp.run(["debugfs", "-w", "-f", "-", IMAGE], text=True, check=True,
                    input="\n".join(commands) + "\n", capture_output=True)
    errors = [s for s in result.stderr.splitlines() if not s.startswith("debugfs ")]
    if errors:
        raise RuntimeError("\n".join(errors))


def check_file(path, mode):
    stat = inspect("stat " + path)
    if (f"Mode:  0{mode}".encode() not in stat or b"u:object_r:system_file:s0" not in stat
            or not re.search(rb"User:\s+0\s+Group:\s+0\s", stat)):
        raise ValueError(f"Bad metadata on {path}")


def put(host, target, mode):
    # The pinned base's two replaced files have no shared data extents.
    # Leave all other shared blocks intact. Edit a disposable copy only.
    ops = []
    if target in (BOOT, PROP):
        check_file(target, mode)
        ops.append("rm " + target)
    if host is None:
        ops.append("mkdir " + target)
    else:
        ops.append(f"write {host} {target}")
    file_type = "040" if host is None else "0100"
    ops.extend([f"set_inode_field {target} mode {file_type}{mode}",
                f"set_inode_field {target} uid 0", f"set_inode_field {target} gid 0",
                f"ea_set -f context {target} security.selinux"])
    edit(ops)
    check_file(target, mode)
    if host and inspect("cat " + target) != Path(host).read_bytes():
        raise ValueError(f"Bad contents on {target}")


def repack(base, key):
    sp.run(["cp", "--reflink=auto", base, IMAGE], check=True)
    check("avbtool", "erase_footer", "--image", IMAGE)
    check("e2fsck", "-fn", IMAGE)
    props = inspect("cat " + PROP).decode("utf-8")
    if "ro.system.build.version.sdk=33\n" not in props or "ro.lineage.device=tdgsi_arm64_ab" not in props:
        raise ValueError("Unexpected Android build")
    fingerprint = re.search(r"^ro.system.build.fingerprint=(.+)$", props, re.M)[1]
    props = re.sub(r"^ro.build.display.id=.*$", "ro.build.display.id=HlamOS 13 | Worst OS Ever | TEST 2", props, flags=re.M)
    props = (props.replace("ro.product.locale=en-US", "ro.product.locale=ru-RU")
             .replace("ro.adb.secure=0", "ro.adb.secure=1")
             .replace("ro.debuggable=1", "ro.debuggable=0")
             .replace("persist.sys.usb.config=adb", "persist.sys.usb.config=none"))
    Path("build.prop").write_text(props, encoding="utf-8")
    Path("context").write_bytes(CTX)
    boot.build(Path("bootanimation.zip"))
    put("build.prop", PROP, "600")
    put("bootanimation.zip", BOOT, "644")
    for app in APPS:
        prefix = "Hlam" + app
        apk = prefix + ".apk"
        shutil.copyfile(ROOT / "out" / "apks" / apk, apk)
        folder = "/system/app/" + prefix
        put(None, folder, "755")
        put(apk, folder + "/" + apk, "644")
    check("e2fsck", "-fn", IMAGE)
    check("avbtool", "add_hashtree_footer", "--image", IMAGE,
          "--partition_name", "system", "--partition_size", str(BASE["size"]),
          "--hash_algorithm", "sha256", "--salt", SALT, "--do_not_generate_fec",
          "--key", key, "--algorithm", "SHA256_RSA4096", "--rollback_index", "1757030400",
          "--prop", "com.android.build.system.os_version:13",
          "--prop", "com.android.build.system.fingerprint:" + fingerprint,
          "--prop", "com.android.build.system.security_patch:2025-09-05")
    check("avbtool", "verify_image", "--image", IMAGE, "--key", key)
    if Path(IMAGE).stat().st_size != BASE["size"]:
        raise ValueError("Unexpected partition size")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("base", nargs="?", type=Path, help="Pinned Andy Yan .img or .img.gz")
    args = parser.parse_args()
    output = ROOT / "out" / (NAME + ".img")
    if os.path.lexists(output):
        raise SystemExit(f"Move the previous build before continuing: {output}")
    key = ROOT / ".keys" / "avb.pem"
    key.parent.mkdir(mode=0o700, exist_ok=True)
    if not key.exists():
        check("openssl", "genrsa", "-out", key, "4096")
    output.parent.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=output.parent) as tmp:
        base = prepare_base(args.base, Path(tmp)).resolve()
        os.chdir(tmp)
        try:
            repack(base, key)
            os.link(IMAGE, output)
        finally:
            os.chdir(ROOT)
    print(metadata(output)["sha256"], output)


if __name__ == "__main__":
    main()
