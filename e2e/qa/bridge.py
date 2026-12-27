"""Runs adb commands on the one connected device."""

import functools
import os
import subprocess
from pathlib import Path


def adb(*args: str, timeout: int = 60) -> bytes:
    return subprocess.run(["adb", *args], check=True, capture_output=True, timeout=timeout).stdout


def shell(command: str, timeout: int = 60) -> str:
    return adb("shell", command, timeout=timeout).decode(errors="replace").strip()


@functools.cache
def is_phone() -> bool:
    return "1" not in (shell("getprop ro.boot.qemu"), shell("getprop ro.kernel.qemu"))


@functools.cache
def sdk() -> int:
    return int(shell("getprop ro.build.version.sdk"))


@functools.cache
def abi() -> str:
    return shell("getprop ro.product.cpu.abi")


def apk_in(folder: Path) -> Path:
    """The APK of `folder` that this device runs: the one of its ABI, else the universal one."""
    apks = sorted(folder.rglob("*.apk"))
    for kind in (abi(), "universal"):
        for apk in apks:
            if kind in apk.name:
                return apk
    raise SystemExit(f"no {abi()} or universal APK in {folder}")


def require_erasable(package: str) -> None:
    """A phone may hold someone's library, so erasing an app there needs QA_ERASE=1."""
    if is_phone() and os.environ.get("QA_ERASE") != "1":
        raise SystemExit(f"this erases {package} on a phone: set QA_ERASE=1 if nothing on it is worth keeping")
