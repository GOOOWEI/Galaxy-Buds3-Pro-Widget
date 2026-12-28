"""Cross-platform debug builds with the Android SDK. Python 3.9+ and JDK 17+."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import xml.etree.ElementTree as ET
import zipfile

ROOT = Path(__file__).resolve().parent
OUT = ROOT / "build"
PKG = "com.goowei.budsclassicwidget"
SRC = ROOT / "src" / PKG.replace(".", "/")
WIN = os.name == "nt"
VERSION = ET.parse(ROOT / "AndroidManifest.xml").getroot().attrib[
    "{http://schemas.android.com/apk/res/android}versionName"
]


def run(*args):
    subprocess.run([str(a) for a in args], check=True, cwd=ROOT)


def sources(folder, pattern="*.java"):
    return sorted(folder.rglob(pattern))


def compile_java(dest, files, *classpath):
    dest.mkdir(parents=True, exist_ok=True)
    cp = ["-cp", os.pathsep.join(map(str, classpath))] if classpath else []
    run("javac", "--release", "11", "-encoding", "UTF-8", *cp, "-d", dest, *files)


def unit(work):
    classes = work / "unit"
    compile_java(classes, [SRC / (name + ".java") for name in
                           ("ModeQueue", "LinkState", "BatteryPolicy")] +
                 [ROOT / "tests/ModeQueueTest.java"])
    run("java", "-cp", classes, PKG + ".ModeQueueTest")


def sdk_paths():
    sdk = os.getenv("ANDROID_HOME") or os.getenv("ANDROID_SDK_ROOT")
    if not sdk:
        raise SystemExit("Set ANDROID_HOME to the Android SDK directory.")
    sdk = Path(sdk).resolve()
    platform = next((sdk / "platforms" / name / "android.jar"
                     for name in ("android-36.1", "android-36")
                     if (sdk / "platforms" / name / "android.jar").is_file()), None)
    choices = [d for d in (sdk / "build-tools").glob("36.*")
               if d.is_dir() and all(s.isdecimal() for s in d.name.split("."))]
    if not platform or not choices:
        raise SystemExit("Install Android SDK Platform 36 or 36.1 and Build Tools 36.x.")
    return platform, max(choices, key=lambda d: tuple(map(int, d.name.split("."))))


def package(work, android, tools, test=False):
    suffix = ".exe" if WIN else ""
    aapt = tools / ("aapt2" + suffix)
    dex = work / "dex"
    dex.mkdir()
    base = work / "base.apk"
    compiled = work / "classes"
    if test:
        run(aapt, "link", "-I", android, "--manifest", "tests/AndroidManifest.xml", "-o", base)
        dependency = work.parent / "app/classes"
        compile_java(compiled, [ROOT / "tests/ModeTest.java"], android, dependency)
    else:
        stubs = work / "stub-classes"
        compile_java(stubs, sources(ROOT / "stub"), android)
        dependency = work / "stubs.jar"
        run("jar", "cf", dependency, "-C", stubs, ".")
        resources = work / "resources.zip"
        generated = work / "gen"
        run(aapt, "compile", "--dir", "res", "-o", resources)
        run(aapt, "link", "-I", android, "--manifest", "AndroidManifest.xml",
            "-A", "assets", "--java", generated, "--auto-add-overlay", "-o", base, resources)
        compile_java(compiled, sources(ROOT / "src") + sources(generated), android, dependency)

    # Invoke the SDK jars directly to handle spaces in paths on Windows.
    run("java", "-cp", tools / "lib/d8.jar", "com.android.tools.r8.D8",
        "--min-api", "29", "--lib", android, "--classpath", dependency,
        "--output", dex, *sources(compiled, "*.class"))
    with zipfile.ZipFile(base, "a", compression=zipfile.ZIP_DEFLATED) as apk:
        apk.write(dex / "classes.dex", "classes.dex")
    aligned = work / "aligned.apk"
    run(tools / ("zipalign" + suffix), "-f", "4", base, aligned)
    key = OUT / "debug.keystore"
    if not key.exists():
        run("keytool", "-genkeypair", "-keystore", key, "-storepass", "android",
            "-alias", "androiddebugkey", "-keypass", "android", "-keyalg", "RSA",
            "-keysize", "2048", "-validity", "10000", "-dname", "CN=Android Debug,O=Android,C=US")
    signer = ["java", "-jar", tools / "lib/apksigner.jar"]
    name = "test" if test else "debug"
    output = OUT / f"BudsClassicWidget-{VERSION}-{name}.apk"
    run(*signer, "sign", "--ks", key, "--ks-pass", "pass:android", "--key-pass",
        "pass:android", "--out", output, aligned)
    run(*signer, "verify", "--verbose", output)
    print(f"Built {output}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("task", choices=["test", "build", "instrumentation"],
                        nargs="?", default="build")
    args = parser.parse_args()
    if os.getenv("JAVA_HOME"):
        os.environ["PATH"] = os.path.join(os.environ["JAVA_HOME"], "bin") + os.pathsep + os.environ["PATH"]
    if not shutil.which("javac"):
        raise SystemExit("Set JAVA_HOME to a JDK, or put javac on PATH.")
    OUT.mkdir(exist_ok=True)
    with tempfile.TemporaryDirectory(dir=OUT) as tmp:
        work = Path(tmp)
        unit(work)
        if args.task == "test":
            return
        android, tools = sdk_paths()
        for module in ["app", "test"] if args.task == "instrumentation" else ["app"]:
            (work / module).mkdir()
            package(work / module, android, tools, module == "test")


if __name__ == "__main__":
    main()
