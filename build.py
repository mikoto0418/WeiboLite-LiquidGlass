"""Build with JDK 17+, Android SDK 35 and Python 3.10+. No Gradle or IDE needed."""
import hashlib
import os
import secrets
import subprocess
import tempfile
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent
os.chdir(ROOT)
SDK = Path(os.environ.get("ANDROID_HOME") or os.environ["ANDROID_SDK_ROOT"])
BT = SDK / "build-tools/35.0.0"
ANDROID = SDK / "platforms/android-35/android.jar"
CACHE = ROOT / "build"
CACHE.mkdir(exist_ok=True)
API = CACHE / "api.aar"
API_HASH = "423484a6e1807e7a423c4b88fcd8176d104318259d91791877fed88fe91479d0"
DIST = ROOT / "dist"
DIST.mkdir(exist_ok=True)
APK = DIST / "WeiboLiteLG-v1.0.0.apk"


def run(*args, env=None):
    subprocess.run([str(arg) for arg in args], check=True, env=env)


def tool(name):
    return BT / (name + (".exe" if os.name == "nt" else ""))


def sign(out):
    # Keep each developer's update key outside the Git checkout.
    keys = Path.home() / ".android" / "weibolitelg"
    keys.mkdir(parents=True, exist_ok=True, mode=0o700)
    key = keys / "release.p12"
    password = keys / "password"
    if not key.exists() and not password.exists():
        with password.open("x") as file:
            password.chmod(0o600)
            file.write(secrets.token_hex(32))
    env = dict(os.environ, WB_SIGN_PASS=password.read_text().strip())
    if not key.exists():
        run("keytool", "-genkeypair", "-storetype", "PKCS12", "-keystore", key,
            "-alias", "weibolitelg", "-keyalg", "RSA", "-keysize", "3072",
            "-storepass:env", "WB_SIGN_PASS", "-validity", "10000",
            "-dname", "CN=WeiboLiteLG", env=env)
    signer = ["java", "-jar", BT / "lib/apksigner.jar"]
    run(*signer, "sign", "--ks", key, "--ks-pass", "env:WB_SIGN_PASS",
        "--v4-signing-enabled", "false", "--out", out / "signed.apk", out / "aligned.apk", env=env)
    run(*signer, "verify", "--verbose", out / "signed.apk")
    os.replace(out / "signed.apk", APK)


def build(out):
    if not API.exists():
        urllib.request.urlretrieve(
            "https://repo.maven.apache.org/maven2/io/github/libxposed/api/102.0.0/api-102.0.0.aar",
            out / "api.aar")
        os.replace(out / "api.aar", API)
    if hashlib.sha256(API.read_bytes()).hexdigest() != API_HASH:
        raise ValueError("Invalid build/api.aar. Remove this file and retry.")
    with zipfile.ZipFile(API) as aar:
        aar.extract("classes.jar", out)
    api = out / "classes.jar"
    run(tool("aapt2"), "compile", "--dir", "res", "-o", out / "res.zip")
    run(tool("aapt2"), "link", "-I", ANDROID, "--manifest", "AndroidManifest.xml",
        "-o", out / "base.apk", "--java", out / "generated", out / "res.zip")
    sources = sorted(Path("src").rglob("*.java")) + list((out / "generated").rglob("*.java"))
    run("javac", "-encoding", "UTF-8", "--release", "11", "-classpath",
        os.pathsep.join(map(str, [ANDROID, api])), "-d", out / "classes", *sources)
    run("jar", "cf", out / "app.jar", "-C", out / "classes", ".")
    run("java", "-cp", BT / "lib/d8.jar", "com.android.tools.r8.D8", "--release",
        "--min-api", "26", "--lib", ANDROID, "--classpath", api, "--output", out, out / "app.jar")
    with zipfile.ZipFile(out / "base.apk", "a", compression=zipfile.ZIP_DEFLATED) as apk:
        apk.write(out / "classes.dex", "classes.dex")
        for path in sorted(Path("META-INF/xposed").iterdir()):
            apk.write(path, path.as_posix())
        for name in ("LICENSE", "NOTICE", "Apache-2.0.txt"):
            apk.write(name, "assets/" + name)
    run(tool("zipalign"), "-f", "4", out / "base.apk", out / "aligned.apk")
    sign(out)
    print(APK, hashlib.sha256(APK.read_bytes()).hexdigest())


if __name__ == "__main__":
    with tempfile.TemporaryDirectory(dir=CACHE) as folder:
        build(Path(folder))
