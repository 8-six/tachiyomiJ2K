"""Runs adb commands on the one connected device."""

import subprocess


def adb(*args: str, timeout: int = 60) -> bytes:
    return subprocess.run(["adb", *args], check=True, capture_output=True, timeout=timeout).stdout


def shell(command: str, timeout: int = 60) -> str:
    return adb("shell", command, timeout=timeout).decode(errors="replace").strip()
