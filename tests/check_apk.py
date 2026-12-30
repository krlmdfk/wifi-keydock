"""Release gate. Requires Python 3 and Android build tools on PATH."""
import argparse
import hashlib
from pathlib import Path
import re
import subprocess
import zipfile

CERT = "92f64b1dab0533c4f053ad9faed21ae87fa750e43a099862c6cccc9355301a59"
ABIS = {"armeabi-v7a", "arm64-v8a", "x86", "x86_64"}


def require(condition, message):
    if not condition:
        raise SystemExit("FAIL " + message)


def run(*args):
    return subprocess.check_output(args, text=True)


def inspect(path):
    signed = run("apksigner", "verify", "--print-certs", path)
    certs = re.findall(r"^Signer #\d+ certificate SHA-256 digest: (\w+)$", signed, re.M)
    require(certs == [CERT], "Unexpected signing certificate")
    out = run("aapt2", "dump", "badging", path)
    version = re.search(r"package: name='io\.github\.krlmdfk\.keydock' versionCode='(\d+)' versionName='(\d+\.\d+\.\d+)'", out)
    require(version, "Package or version mismatch")
    require("minSdkVersion:'26'" in out, "Minimum SDK changed")
    return int(version[1]), tuple(map(int, version[2].split(".")))


def check_native(names):
    libs = {}
    for name in names:
        if not name.endswith(".so"):
            continue
        parts = name.split("/")
        require(len(parts) == 3 and parts[0] == "lib" and parts[1] in ABIS, "Review native file " + name)
        libs.setdefault(parts[2], set()).add(parts[1])
    for lib, abis in libs.items():
        require(abis == ABIS, lib + " missing ABI " + str(sorted(ABIS - abis)))
    return len(libs)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("previous", type=Path)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--sums", type=Path, required=True)
    args = parser.parse_args()
    apk = args.apk
    require(0 < apk.stat().st_size <= 64 * 1024 * 1024, "Size exceeds updater limit")
    old_code, old_version = inspect(args.previous)
    code, version = inspect(apk)
    require(code > old_code and version > old_version, "Version must increase")
    label = ".".join(map(str, version))
    require(apk.name == "WiFi-KeyDock-" + label + ".apk", "Unexpected release filename")
    gradle = (Path(__file__).resolve().parents[1] / "app/build.gradle").read_text()
    require(re.search(r"versionCode\s+" + str(code) + r"\b", gradle) and
            "versionName '" + label + "'" in gradle, "Gradle version mismatch")
    run("zipalign", "-c", "-P", "16", "4", apk)
    with zipfile.ZipFile(apk) as archive:
        require("classes.dex" in archive.namelist() and archive.testzip() is None, "Invalid APK")
        count = check_native(archive.namelist())
    digest = hashlib.sha256(apk.read_bytes()).hexdigest()
    lines = [line for line in args.sums.read_text().splitlines() if line.endswith("  " + apk.name)]
    require(lines == [digest + "  " + apk.name], "Checksum mismatch")
    print(f"PASS {label} ({code}) minSdk 26, {count} native libraries, SHA-256 {digest}")


if __name__ == "__main__":
    main()
