"""Build a SukiSU Nova ZIP with a pinned, release-signed Reader APK."""
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED
from hashlib import sha256
from urllib.request import urlopen
import json
import os
import subprocess
import sys

root = Path(__file__).resolve().parent
repo = "allan888/CrawlingReader-Sukisu-Nova"
raw = f"https://raw.githubusercontent.com/{repo}/main"
props = dict(line.split("=", 1) for line in (root / "module/module.prop").read_text(encoding="utf-8").splitlines()
             if "=" in line and not line.startswith("#"))
tag = props["version"].split()[0]
asset = f"CrawlingReader-SukiSU-Nova-{tag}.zip"
manifest = json.loads((root / "update.json").read_text(encoding="utf-8"))
if props.get("updateJson") != f"{raw}/update.json" or manifest != {
    "version": props["version"],
    "versionCode": int(props["versionCode"]),
    "zipUrl": f"https://github.com/{repo}/releases/download/{tag}/{asset}",
    "changelog": f"{raw}/CHANGELOG.md",
}:
    raise SystemExit("module.prop and update.json must match the GitHub release")
if (root / "CHANGELOG.md").read_text(encoding="utf-8").splitlines()[0] != f"# {tag}":
    raise SystemExit("Add release notes to CHANGELOG.md")
out = root / "build"
out.mkdir(exist_ok=True)
sdk = Path(os.environ["ANDROID_HOME"])
android = sdk / "platforms/android-36/android.jar"
windows = os.name == "nt"
javac = Path(os.environ["JAVA_HOME"]) / "bin" / ("javac.exe" if windows else "javac")
d8 = sdk / "build-tools/36.0.0" / ("d8.bat" if windows else "d8")
expected = "15337928728b80b731988b2ab65ba0d6299aee66ac59d410f55c53433d690d78"
if len(sys.argv) == 2:
    apk = Path(sys.argv[1]).read_bytes()
else:
    url = "https://github.com/allan888/CrawlingReader/releases/download/v1.0.8/CrawlingReader.apk"
    with urlopen(url, timeout=60) as response:
        apk = response.read()
if sha256(apk).hexdigest() != expected:
    raise SystemExit("Reader APK mismatch")
subprocess.run([javac, "--release", "11", "-encoding", "UTF-8", "-cp", android,
                "-d", out, root / "src/ReaderDefaults.java"], check=True)
subprocess.run([d8, "--min-api", "36", "--lib", android, "--output", out / "reader.jar",
                out / "ReaderDefaults.class"], check=True)
files = {f.name: f.read_bytes().replace(b"\r\n", b"\n") for f in (root / "module").iterdir()
         if f.suffix in (".prop", ".sh")}
files["payload/app/CrawlingReader/CrawlingReader.apk"] = apk
files["reader.jar"] = (out / "reader.jar").read_bytes()
files["SHA256SUMS"] = "".join(f"{sha256(data).hexdigest()}  {name}\n"
    for name, data in sorted(files.items()) if name.endswith((".apk", ".jar"))).encode()
target = out / asset
with ZipFile(target, "w") as z:
    for name, data in sorted(files.items()):
        entry = ZipInfo(name)
        entry.create_system = 3
        entry.external_attr = (0o100755 if name.endswith(".sh") else 0o100644) << 16
        z.writestr(entry, data, compress_type=ZIP_DEFLATED)
with ZipFile(target) as z:
    if z.testzip() is not None or set(z.namelist()) != set(files):
        raise SystemExit("Invalid ZIP")
checksum = f"{sha256(target.read_bytes()).hexdigest()}  {target.name}\n"
(out / "SHA256SUMS").write_bytes(checksum.encode())
print(checksum)
