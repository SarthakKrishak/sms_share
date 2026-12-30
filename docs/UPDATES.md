# Send an update to phones

## Steps

1. Change the code.
2. In PowerShell, in the project folder:

   ```
   powershell -ExecutionPolicy Bypass -File release.ps1 -Version 1.4 -Notes "What changed"
   ```

   Use a higher version each time. The notes appear in the app above the **Update app** button and may be in Hindi.
3. Wait for `Published 1.4`.

`release.ps1` tests and builds the app, raises the version number, writes `publish/latest.txt`, then commits and pushes everything. If a test fails, nothing is published.

**A plain `git push` does not reach phones.** Phones look only at `publish/latest.txt`, so unfinished work can be pushed safely.

## What happens on the phone

1. OTP Share checks when it is opened, and about once a day by itself. GitHub can take about 5 minutes to show a new version.
2. **New version 1.4 is ready** appears with an **Update app** button. The daily check shows a notification.
3. The user presses **Update app**, then **Update** when Android asks. The first time, Android also asks to allow installs from OTP Share.
4. The group and mode are kept. If the app then says "Waiting for one new message", someone sends "hi" in the group.

Versions before 1.2 have no update button. They need one more install by USB.

## If something goes wrong

| Problem | What to do |
|---|---|
| "The upload failed" | Check the internet, then run `git push origin main` |
| The button does not appear | Wait 5 minutes, then press **Check for update** in the app |
| A bad version went out | Fix it and publish a higher version. Android does not allow going back to a lower one |
| The phone blocks the update | Install by USB, see [INSTALL.md](INSTALL.md) |

## Keep safe

- `otpshare.jks` and `keystore.properties` sign the app. Back them up privately and never put them on GitHub. Without them no phone accepts an update. Anyone who has them can make one that phones accept.
- The repository has to stay public, because phones download from it without a login.
- From 2027 Google plans to require app makers to register before their apps can be installed or updated on most Android phones. See [Android developer verification](https://developer.android.com/developer-verification).
