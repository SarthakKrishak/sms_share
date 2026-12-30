# Tech stack

OTP Share is a native Android app. There is no server, no database and no paid service. Everything runs on the phone.

| Part | What is used | Why |
|---|---|---|
| Language | Java 17 | Android supports it directly, so the app needs no extra runtime |
| Screens | Android XML layouts | Built into Android |
| Libraries inside the app | None | The app stays tiny (about 70 KB) and there is no outside code to trust |
| Build tool | Gradle 8.14.9 with Android Gradle Plugin 8.13.2 | Turns the code into an APK |
| JDK on the computer | Java 21 | Runs Gradle |
| Tests | JUnit 4 | Runs on the computer, no phone needed |
| Storage | `SharedPreferences`, a small private file | There are only a few settings to remember |
| Hosting for updates | GitHub (`publish/` folder) | Free, and a push is enough to publish |

## Android versions

| Setting | Value | Meaning |
|---|---|---|
| `minSdk` | 26 | Works on Android 8 and newer |
| `targetSdk` | 35 | **Keep below 37.** Android 17 delays OTP texts by three hours for apps that target it |
| `compileSdk` | 36 | The Android version the code is compiled against |

These are in `app/build.gradle`.

## Android features the app relies on

| Feature | Used for |
|---|---|
| SMS broadcast (`RECEIVE_SMS`) | Hearing about a new text |
| Notification access (`NotificationListenerService`) | Finding the Reply button of the WhatsApp group |
| `RemoteInput` | Filling in that Reply button with the OTP |
| `JobScheduler` | Looking for an update about once a day |
| `PackageInstaller` | Installing an update after the user confirms |

## Tools on this computer

| Tool | Where |
|---|---|
| Android SDK, with `adb` in `platform-tools` | `D:\Android\Sdk` |
| Gradle downloads | `D:\Android\gradle-home` |
| Test phone (emulator) `otptest` | `D:\Android\avd` |

On another computer, install the Android SDK and write its path in `local.properties`. Copy `otpshare.jks` and `keystore.properties` there privately. They are not on GitHub.
