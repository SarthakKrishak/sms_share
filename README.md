# OTP Share

Android app that takes SBM-G login OTPs from SMS and posts them to one WhatsApp group as `OTP - 204659`.

It reacts only to texts from `SBMGOI` senders (`AD-SBMGOI-S`, `AX-SBMGOI-S` and other operator prefixes). OTPs leave the app only by being handed to WhatsApp on the same phone. The internet is used for one thing: downloading new versions of the app.

## Modes

| Mode | What happens when an OTP arrives |
|---|---|
| Auto send | It is sent to the chosen group |
| Copy only | It is copied, and a notification opens WhatsApp for pasting |
| Stopped | Nothing |

The mode can be changed in the app or with the buttons on its notification.

## Install on the phone

1. Connect the phone by USB with USB debugging on, then run:
   `D:\Android\Sdk\platform-tools\adb.exe install -r app\build\outputs\apk\release\app-release.apk`
2. Open OTP Share and press **Allow** on each line under Setup.
3. If the phone has an Autostart setting, turn it on for OTP Share.
4. In WhatsApp, keep the group unmuted. Close WhatsApp and have someone send one message in the group.
5. In OTP Share press **Choose group**, pick the group, then **Send a test message** and check it in WhatsApp.
6. Choose **Auto send**.

If the group never appears on Android 15 or later, run this once and send another group message:
`adb shell cmd appops set com.otpshare.app RECEIVE_SENSITIVE_NOTIFICATIONS allow`

## How sending works

WhatsApp has no free way for an app to post to a group. The app uses the Reply button on the group's WhatsApp notification, and keeps using it after the notification is gone.

The button is lost when the phone restarts, or when WhatsApp is updated or force-stopped. The app then shows "Waiting for one new message", copies any OTP that arrives, and alerts. The next message from anyone in the group restores it, and OTPs from the last 5 minutes are sent then.

## Security

- The only thing that can leave the app is `OTP - <4 to 8 digits>` or the fixed test message, and only to the chosen group.
- Only the exact login text (`Your mobile verification code : 123456.-SBM-G`) is shared. Any other SBM text is listed as "Different SBM message, not shared". If SBM changes the wording, update `LOGIN_TEXT` in `OtpParser.java`.
- The group is matched by WhatsApp's id for it, never by name.
- No inbox, contacts or file permission. No third-party libraries.
- `Updater.java` is the only class that uses the internet. It downloads `latest.txt` and the APK from one fixed https address and uploads nothing.
- An update is installed only if it is newer, matches its checksum and is signed with the same key as the installed app. Android then asks the user to confirm.
- History shows only the last two digits. Full codes are stored only while held back; after 5 minutes they are never sent, and they are deleted the next time the app runs.
- While stopped, Android does not deliver any texts to the app.

After installing: turn USB debugging off, and under Notification access limit OTP Share to WhatsApp if the phone offers a per-app list. In the WhatsApp group, let only admins add members.

A login by the phone's owner sends the same text, so choose Stopped before logging in personally.

## Publish an update

`.\release.ps1 -Version 1.3 -Notes "Works with the new SMS wording."`

This tests, builds and signs the app, then pushes the code and the release to `main`. Phones show **Update app** when OTP Share is opened, and check once a day. After updating, someone must send one message in the group, as after a restart.

- `updateUrl` in `gradle.properties` is the public folder the phones read, so this repository has to stay public. A build without it never finds updates.
- `publish/` holds `latest.txt` and the APKs. Pushing code alone does not reach phones; only a new `latest.txt` does.
- Never put `otpshare.jks` or `keystore.properties` on GitHub. Whoever has them can publish an update that phones accept.

## Build

`gradlew testDebugUnitTest lintRelease assembleRelease`

`otpshare.jks` and `keystore.properties` sign the app. Back them up: without them, an update can only be installed by uninstalling first. Keep `targetSdk` below 37, because Android 17 delays OTP texts by three hours for apps that target it.
