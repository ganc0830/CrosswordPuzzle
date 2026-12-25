"""Build the offline Android client with Python 3.9+, JDK 17+ and Android SDK 35."""
import argparse
import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import zipfile


ROOT = Path(__file__).resolve().parent
MIN_SDK = "24"
PASSWORD_VAR = "CROSSWORD_KEY_PASSWORD"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, required=True, help="APK output directory")
    parser.add_argument("--keystore", type=Path, help="Release keystore")
    parser.add_argument("--alias", help="Signing alias. Set CROSSWORD_KEY_PASSWORD for both passwords.")
    args = parser.parse_args()
    if bool(args.keystore) != bool(args.alias):
        parser.error("--keystore and --alias must be used together")
    if args.keystore and (not args.keystore.is_file() or not os.environ.get(PASSWORD_VAR)):
        parser.error("Signing requires a keystore file and CROSSWORD_KEY_PASSWORD")
    if not os.environ.get("JAVA_HOME") or not os.environ.get("ANDROID_HOME"):
        parser.error("Set JAVA_HOME and ANDROID_HOME first")

    sdk = Path(os.environ["ANDROID_HOME"]).resolve()
    tools = sdk / "build-tools" / "35.0.0"
    jdk = Path(os.environ["JAVA_HOME"]).resolve() / "bin"
    exe = ".exe" if os.name == "nt" else ""
    java = jdk / ("java" + exe)
    javac = jdk / ("javac" + exe)
    aapt = tools / ("aapt2" + exe)
    align = tools / ("zipalign" + exe)
    android = sdk / "platforms" / "android-35" / "android.jar"
    stubs = tools / "core-lambda-stubs.jar"
    d8 = tools / "lib" / "d8.jar"
    signer = tools / "lib" / "apksigner.jar"
    puzzles = ROOT.parent / "src" / "puzzles.txt"
    for item in (java, javac, aapt, align, android, stubs, d8, signer, puzzles,
                 ROOT / "AndroidManifest.xml"):
        if not item.is_file():
            parser.error(f"Missing file: {item}")

    out = args.out.resolve()
    out.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory(prefix="crossword-", dir=out) as temp:
        stage = Path(temp)
        env = os.environ.copy()
        env.pop(PASSWORD_VAR, None)

        def run(*command, signing=False):
            subprocess.run(command, cwd=stage, check=True, env=os.environ if signing else env)

        # Give native Android tools short relative input paths, including on Windows.
        shutil.copyfile(ROOT / "AndroidManifest.xml", stage / "AndroidManifest.xml")
        shutil.copytree(ROOT / "res", stage / "res")
        shutil.copyfile(android, stage / "android.jar")
        (stage / "assets").mkdir()
        shutil.copyfile(puzzles, stage / "assets" / "puzzles.txt")
        for folder in ("generated", "classes", "dex"):
            (stage / folder).mkdir()
        run(aapt, "compile", "--dir", "res", "-o", "resources.zip")
        run(aapt, "link", "-I", "android.jar", "--manifest", "AndroidManifest.xml",
            "--min-sdk-version", MIN_SDK, "--target-sdk-version", "35", "--java", "generated",
            "-A", "assets", "-o", "resources.apk", "resources.zip")

        sources = sorted((ROOT / "src").rglob("*.java")) + sorted((stage / "generated").rglob("*.java"))
        boot = os.pathsep.join(("android.jar", str(stubs)))
        run(javac, "-encoding", "UTF-8", "-source", "8", "-target", "8", "-Xlint:-options",
            "-proc:none", "-g:none", "-bootclasspath", boot, "-d", "classes", *sources)
        with zipfile.ZipFile(stage / "classes.jar", "w") as archive:
            for path in sorted((stage / "classes").rglob("*.class")):
                archive.write(path, path.relative_to(stage / "classes").as_posix())
        # Use the same Java entry points as the SDK launchers without shell quoting.
        run(java, "-cp", d8, "com.android.tools.r8.D8", "--release", "--min-api", MIN_SDK,
            "--lib", "android.jar", "--output", "dex", "classes.jar")
        with zipfile.ZipFile(stage / "resources.apk", "a") as archive:
            for path in sorted((stage / "dex").glob("classes*.dex")):
                archive.write(path, path.name)
            if "classes.dex" not in archive.namelist() or "assets/puzzles.txt" not in archive.namelist():
                raise RuntimeError("Missing DEX or puzzle data")
        run(align, "4", "resources.apk", "unsigned.apk")
        run(align, "-c", "4", "unsigned.apk")
        if args.keystore:
            run(java, "-jar", signer, "sign", "--ks", args.keystore.resolve(), "--ks-key-alias",
                args.alias, "--ks-pass", "env:" + PASSWORD_VAR, "--key-pass", "env:" + PASSWORD_VAR,
                "--v4-signing-enabled", "false", "--out", "CrosswordPuzzle.apk", "unsigned.apk",
                signing=True)
            run(java, "-jar", signer, "verify", "--verbose", "--print-certs", "CrosswordPuzzle.apk")
            run(align, "-c", "4", "CrosswordPuzzle.apk")
        artifacts = ["unsigned.apk"] + (["CrosswordPuzzle.apk"] if args.keystore else [])
        for name in artifacts:
            (stage / name).replace(out / name)
            print(out / name)


if __name__ == "__main__":
    main()
