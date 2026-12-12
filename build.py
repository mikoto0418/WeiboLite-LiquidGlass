"""Build with JDK 17+, Android SDK 35 and Python 3.10+. No Gradle or IDE needed."""
import argparse
import hashlib
import json
import xml.etree.ElementTree as ET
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
TARGETS = {
    "weibo": ("WeiboLiteLG", "微博极速版", "com.sina.weibolite", "com.weico.international.activity.MainFragmentActivity"),
    "taobao": ("TaobaoLG", "淘宝", "com.taobao.taobao", "com.taobao.tao.TBMainActivity"),
    "jd": ("JDLG", "京东", "com.jingdong.app.mall", "com.jingdong.app.mall.MainFrameActivity"),
}
JAVA_PACKAGE = "io.github.mikoto0418.weibolitelg"
ANDROID_NS = "http://schemas.android.com/apk/res/android"


def configure(out, target):
    name, label, package, activity = TARGETS[target]
    app_id = "io.github.mikoto0418." + name.lower()
    constants = dict(TAG=name, LABEL=label, HOST=package, MAIN=activity, APP_ID=app_id)
    fields = [f"    static final String {k} = {json.dumps(v)};" for k, v in constants.items()]
    (out / "Target.java").write_text(
        f"package {JAVA_PACKAGE};\nfinal class Target {{\n" + "\n".join(fields) + "\n}\n",
        encoding="utf-8")
    ET.register_namespace("android", ANDROID_NS)
    tree = ET.parse("AndroidManifest.xml")
    root = tree.getroot()
    attr = "{" + ANDROID_NS + "}"
    root.set("package", app_id)
    if target == "jd":
        root.set(attr + "versionCode", "3")
        root.set(attr + "versionName", "1.0.2")
    app = root.find("application")
    app.set(attr + "label", label + "液态玻璃")
    app.find("activity").set(attr + "name", JAVA_PACKAGE + ".MainActivity")
    provider = app.find("provider")
    provider.set(attr + "name", JAVA_PACKAGE + ".ConfigProvider")
    provider.set(attr + "authorities", app_id + ".config")
    ET.SubElement(root.find("queries"), "package", {attr + "name": package})
    tree.write(out / "AndroidManifest.xml", encoding="utf-8")
    return DIST / f"{name}-v{root.get(attr + 'versionName')}.apk"


def run(*args, env=None):
    subprocess.run([str(arg) for arg in args], check=True, env=env)


def tool(name):
    return BT / (name + (".exe" if os.name == "nt" else ""))


def sign(out, target, apk_path):
    # Keep each developer's update key outside the Git checkout.
    name = TARGETS[target][0]
    keys = Path.home() / ".android" / name.lower()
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
            "-alias", name.lower(), "-keyalg", "RSA", "-keysize", "3072",
            "-storepass:env", "WB_SIGN_PASS", "-validity", "10000",
            "-dname", "CN=" + name, env=env)
    signer = ["java", "-jar", BT / "lib/apksigner.jar"]
    run(*signer, "sign", "--ks", key, "--ks-pass", "env:WB_SIGN_PASS",
        "--v4-signing-enabled", "false", "--out", out / "signed.apk", out / "aligned.apk", env=env)
    run(*signer, "verify", "--verbose", out / "signed.apk")
    os.replace(out / "signed.apk", apk_path)


def build(out, target):
    apk_path = configure(out, target)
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
    run(tool("aapt2"), "link", "-I", ANDROID, "--manifest", out / "AndroidManifest.xml",
        "--custom-package", JAVA_PACKAGE,
        "-o", out / "base.apk", "--java", out / "generated", out / "res.zip")
    sources = [out / "Target.java"] + sorted(Path("src").rglob("*.java")) + list((out / "generated").rglob("*.java"))
    run("javac", "-encoding", "UTF-8", "--release", "11", "-classpath",
        os.pathsep.join(map(str, [ANDROID, api])), "-d", out / "classes", *sources)
    run("jar", "cf", out / "app.jar", "-C", out / "classes", ".")
    run("java", "-cp", BT / "lib/d8.jar", "com.android.tools.r8.D8", "--release",
        "--min-api", "26", "--lib", ANDROID, "--classpath", api, "--output", out, out / "app.jar")
    with zipfile.ZipFile(out / "base.apk", "a", compression=zipfile.ZIP_DEFLATED) as apk:
        apk.write(out / "classes.dex", "classes.dex")
        for path in sorted(Path("META-INF/xposed").iterdir()):
            if path.name in ("scope.list", "module.scope"):
                apk.writestr(path.as_posix(), TARGETS[target][2] + "\n")
            else:
                apk.write(path, path.as_posix())
        for name in ("LICENSE", "NOTICE", "Apache-2.0.txt"):
            apk.write(name, "assets/" + name)
    run(tool("zipalign"), "-f", "4", out / "base.apk", out / "aligned.apk")
    sign(out, target, apk_path)
    print(apk_path, hashlib.sha256(apk_path.read_bytes()).hexdigest())


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("target", choices=[*TARGETS, "all"], nargs="?", default="weibo")
    requested = parser.parse_args().target
    for target in TARGETS if requested == "all" else [requested]:
        with tempfile.TemporaryDirectory(dir=CACHE) as folder:
            build(Path(folder), target)
