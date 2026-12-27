"""Runs the scenarios of e2e/qa/scenarios on an emulator or a test phone, and writes the captures and a summary."""

import argparse
import importlib.util
import sys
import time
import traceback
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path[:0] = [str(HERE), str(HERE / "frames")]

from bridge import adb, apk_in, is_phone, require_erasable, shell  # noqa: E402
from device import DEBUG, NIGHTLY, Device, keep_settings  # noqa: E402


def crashes() -> str:
    return adb("logcat", "-d", "-b", "crash").decode(errors="replace").strip()


def run(scenario: Path, out: Path) -> tuple[str, str]:
    spec = importlib.util.spec_from_file_location(scenario.stem, scenario)
    module = importlib.util.module_from_spec(spec)
    folder = out / scenario.stem
    # Scenarios named perf_* run on the optimized build; the others look at the debug build.
    package = NIGHTLY if scenario.stem.startswith("perf_") else DEBUG
    device = Device(folder, package=package)
    # Files of an earlier run in the same folder would count as this one's.
    for old in (*folder.rglob("error*.txt"), *folder.rglob("crash.txt")):
        old.unlink()
    adb("logcat", "-b", "all", "-c")
    failure = ""

    try:
        device.restore()
        spec.loader.exec_module(module)
        module.run(device)
    except Exception:  # A broken scenario must not stop the others.
        failure = traceback.format_exc()
        (folder / "error.txt").write_text(failure)

    crash = crashes()
    if package in crash:
        (folder / "crash.txt").write_text(crash)

    # A scenario goes on after a failed step, so its error files count too, also those of the folders inside.
    missed = len(list(folder.rglob("error-*.txt")))
    result = "failed" if failure else f"failed: {missed} steps" if missed else "ok"

    return result, "crash" if package in crash else ""


def settle(seconds: int = 120) -> None:
    """Waits for the emulator to finish starting, so its load doesn't end up in the captures."""
    shell("settings put global hide_error_dialogs 1")
    shell("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS; am force-stop com.google.android.apps.nexuslauncher")
    end = time.time() + seconds
    while time.time() < end and float(shell("cat /proc/loadavg").split()[0]) > 3:
        time.sleep(3)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--apk", type=Path, help="folder of the debug APK to install; the installed one if left out")
    parser.add_argument("--nightly", type=Path, help="folder of the nightly APK to install; the installed one if left out")
    parser.add_argument("--out", type=Path, required=True)
    parser.add_argument("--only", nargs="*", default=[], help="names of the scenarios to run, without .py; all if empty")
    args = parser.parse_args()

    scenarios = sorted((HERE / "scenarios").glob("*.py"))
    known = {scenario.stem for scenario in scenarios}
    if args.only:
        unknown = sorted(set(args.only) - known)
        if unknown:
            available = ", ".join(sorted(known))
            parser.error(f"unknown scenario(s): {', '.join(unknown)}; available: {available}")
        scenarios = [scenario for scenario in scenarios if scenario.stem in args.only]

    args.out.mkdir(parents=True, exist_ok=True)
    # Every scenario starts from an empty app.
    require_erasable(f"{DEBUG} or {NIGHTLY}")
    keep_settings()
    for folder in filter(None, (args.apk, args.nightly)):
        adb("install", "-r", str(apk_in(folder)), timeout=300)
    if args.nightly:
        # As a phone does overnight, from the profile the APK carries.
        shell(f"cmd package compile -m speed-profile -f {NIGHTLY}", timeout=300)
    if not is_phone():
        settle()
    rows = []

    for scenario in scenarios:
        start = time.time()
        result, crash = run(scenario, args.out)
        rows.append(f"{scenario.stem}\t{result}\t{crash}\t{time.time() - start:.0f}s")
        print(rows[-1], flush=True)
        (args.out / "summary.tsv").write_text("\n".join(rows) + "\n")

    return int(any("\tfailed" in row or "\tcrash\t" in row for row in rows))


if __name__ == "__main__":
    sys.exit(main())
