#!/usr/bin/env python3
"""Make the signing key of the Kyto Mouse Pro Android app - ONCE.

Android installs a new APK over the old app only when both are signed with the same key. GitHub builds a new APK every time, so give it one key:

    python3 tools/make_keystore.py

It needs `keytool` (part of a JDK:  Termux  pkg install openjdk-17  |  Windows/Mac/Linux: install a JDK or Android Studio).
It writes  kyto-release.keystore  and  KYTO-SECRETS.txt  into the current folder and prints what to paste into GitHub:
    Settings -> Secrets and variables -> Actions -> New repository secret
        KYTO_KEYSTORE_B64        (the long text)
        KYTO_KEYSTORE_PASSWORD   (the password)
KEEP both files somewhere safe and never commit them (.gitignore already says so). If the key is lost, the next APK can only be installed after uninstalling the old app.
SPDX-License-Identifier: BSL-1.0"""
import base64, os, secrets, shutil, subprocess, sys

def main():
    keytool = shutil.which("keytool")
    if not keytool:
        sys.exit("keytool not found. Install a JDK (Termux: pkg install openjdk-17; Debian/Ubuntu: sudo apt install default-jdk-headless; Windows: Adoptium Temurin 17) and run this again.")
    ks = os.path.abspath("kyto-release.keystore")
    if os.path.exists(ks):
        sys.exit("%s already exists - it is your key, I do not overwrite it. (Delete it only if you really want a new key.)" % ks)
    pw = secrets.token_urlsafe(18)
    cmd = [keytool, "-genkeypair", "-keystore", ks, "-storetype", "PKCS12", "-alias", "kyto", "-keyalg", "RSA", "-keysize", "2048", "-validity", "36500",
           "-storepass", pw, "-keypass", pw, "-dname", "CN=Kyto Mouse Pro, O=Kyto, C=ID"]
    r = subprocess.run(cmd, capture_output=True, text=True)
    if r.returncode != 0:
        sys.exit("keytool failed:\n" + (r.stdout + r.stderr))
    os.chmod(ks, 0o600)
    b64 = base64.b64encode(open(ks, "rb").read()).decode()
    secrets_file = os.path.abspath("KYTO-SECRETS.txt")
    with open(secrets_file, "w") as f:
        f.write("KYTO_KEYSTORE_PASSWORD\n%s\n\nKYTO_KEYSTORE_B64\n%s\n" % (pw, b64))
    os.chmod(secrets_file, 0o600)
    print("Key made:  %s\nSecrets:   %s   (the same values as below)\n" % (ks, secrets_file))
    print("GitHub -> your repository -> Settings -> Secrets and variables -> Actions -> New repository secret, twice:\n")
    print("  Name:   KYTO_KEYSTORE_PASSWORD\n  Secret: %s\n" % pw)
    print("  Name:   KYTO_KEYSTORE_B64\n  Secret: (the text in %s under KYTO_KEYSTORE_B64 - %d characters)\n" % (secrets_file, len(b64)))
    print("Then run the workflow again (Actions -> Kyto Mouse Pro build -> Run workflow). BACK UP both files; never put them in the repository.")

if __name__ == "__main__":
    main()
