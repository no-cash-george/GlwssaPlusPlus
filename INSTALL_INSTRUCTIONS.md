# Installation Instructions — GlwssaPlusPlus

**GlwssaPlusPlus** ships as a self-contained native application for **Windows**, **macOS**, and **Linux**. Each release bundle includes an embedded Java 21 runtime and compiler—**you do not need to install Java separately.**

Download the latest build for your operating system from the [GitHub Releases](../../releases/latest) page.

---

## Windows

1. Download the Windows installer (`.exe` or `.msi`) from the **Assets** section of the latest release.
2. Double-click the downloaded file to launch the installation wizard.

### Bypassing Windows Defender SmartScreen
Because `GlwssaPlusPlus` is an open-source beta release without a commercial code-signing certificate, Windows will display a **"Windows protected your PC"** warning on first launch:

1. Click **More info** (just beneath the warning text).
2. Click the **Run anyway** button that appears at the bottom.

Once installed, launch **GlwssaPlusPlus** from the Start Menu or Desktop shortcut.

---

## macOS

1. Download the macOS disk image (`.dmg`) from the **Assets** section of the latest release.
2. Double-click the `.dmg` file to mount it, then drag the application icon into your **Applications** folder.

### Bypassing Apple Gatekeeper
Because the beta build is not notarized with a paid Apple Developer ID, macOS will block the first launch with a message stating that the app *"cannot be opened because Apple cannot check it for malicious software"* (or *"is damaged and can't be opened"*).

Use either method below to authorize the application:

* **Option A — System Settings (Recommended):**
    1. Attempt to open the app once from **Applications**, then click **Done** or **OK** on the warning dialog.
    2. Open **System Settings → Privacy & Security**.
    3. Scroll down to the **Security** section and click **Open Anyway** next to the GlwssaPlusPlus notice.
    4. Enter your Mac password or use Touch ID to confirm.

* **Option B — Terminal:**
  Open **Terminal** and clear the quarantine attribute from the application bundle (adjust the `.app` filename if needed):
  ```bash
  xattr -cr /Applications/GlwssaIDE.app

## Debian / Ubuntu (`.deb`)

1. Download the `.deb` package from the **Assets** section of the latest release.
2. Install it via `apt` from your download directory:

   ```bash
    sudo apt install ./glwssa*.deb
   ```

---

## Reporting Beta Issues

If you encounter a transpilation error, unexpected runtime output, or UI issue while testing `v1.4-beta`, please open a report on the [GitHub Issues](../../issues) tab and include the ΓΛΩΣΣΑ source snippet that triggered the problem.