# Code map

## Folders

| Path | What is in it |
|---|---|
| `app/src/main/java/com/otpshare/app/` | The app's code |
| `app/src/main/res/` | Screens, texts, colours and icons |
| `app/src/main/AndroidManifest.xml` | Permissions, and the list of parts Android may start |
| `app/src/test/` | Automatic tests |
| `publish/` | What phones download: `latest.txt` and the APKs |
| `docs/` | These documents |
| `release.ps1` | Publishes a new version |
| `app/build.gradle` | Version number and Android versions |
| `gradle.properties` | `updateUrl`, the address phones check for updates |

## Code files

**Receiving and sending**

| File | Job |
|---|---|
| `SmsReceiver` | Android calls it for each new text. Passes on only SBM ones |
| `OtpParser` | Decides whether a text is the login OTP and takes out the code |
| `OtpHandler` | Sends, copies or holds back the OTP, depending on the mode |
| `GroupLink` | Holds the group's Reply button. The only way anything reaches WhatsApp |
| `WhatsAppListener` | Watches WhatsApp notifications to find that button |
| `Chat` | One WhatsApp group: its id and name |
| `WhatsApp` | The two WhatsApp apps (normal and Business) and how to open them |

**Screen and notifications**

| File | Job |
|---|---|
| `MainActivity` | The whole screen and its buttons |
| `HomeState` | Decides what the top of the screen says |
| `Notifications` | The mode notification, OTP alerts and update alerts |
| `CopyAndOpenActivity` | Runs when an OTP alert is tapped: copies it and opens WhatsApp |
| `Lang` | Hindi or English |

**Settings**

| File | Job |
|---|---|
| `Store` | Everything the app remembers |
| `Mode` | The three modes |
| `ModeReceiver` | Changes the mode, and turns SMS receiving on or off |
| `LogEntry` | One line under "Recent OTPs" |
| `BootReceiver` | Runs after a phone restart or an app update |

**Updates**

| File | Job |
|---|---|
| `Updater` | Downloads, checks and installs a new version. The only file that uses the internet |
| `Release` | Reads and checks `latest.txt` |
| `UpdateJob` | The daily check |
| `InstallReceiver` | Hears from Android how the installation went |

## I want to change...

| Change | Edit |
|---|---|
| English wording | `res/values/strings.xml` |
| Hindi wording | `res/values-hi/strings.xml` |
| Colours | `res/values/colors.xml`, and `res/values-night/colors.xml` for dark mode |
| Layout of the screen | `res/layout/main.xml` and the `row_*.xml` files |
| The SMS wording, if SBM changes it | `LOGIN_TEXT` in `OtpParser.java`, then `OtpParserTest.java` |
| The SMS sender name | `SENDER` in `OtpParser.java`, then `OtpParserTest.java` |
| The message sent to the group | `toMessage` in `OtpParser.java` |
| How long an unsent OTP is kept | `WAITING_LIFETIME_MS` in `Store.java` |
| Where updates come from | `updateUrl` in `gradle.properties` |

Every new English text needs a Hindi one with the same `name`. The release stops if one is missing.

## Check a change

```
$env:GRADLE_USER_HOME = 'D:\Android\gradle-home'
.\gradlew.bat testDebugUnitTest lintRelease assembleRelease
```

The app is then at `app\build\outputs\apk\release\app-release.apk`. `release.ps1` runs the same checks before it publishes.

| Test file | Checks |
|---|---|
| `OtpParserTest` | Only the real login text is accepted |
| `ChatTest` | Groups are told apart by id |
| `HomeStateTest` | The top of the screen says the right thing |
| `LogEntryTest` | The history survives saving and updates |
| `ReleaseTest` | Damaged update information is refused |
