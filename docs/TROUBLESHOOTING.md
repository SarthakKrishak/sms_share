# Troubleshooting

Always look at the top of the app first. It says what is wrong and what to press.

| What you see | Reason | What to do |
|---|---|---|
| "Waiting for one new message" | The phone restarted, or WhatsApp or OTP Share was updated | Ask anyone to send "hi" in the group |
| "Permission needed" | A permission was turned off | Press the button shown there |
| "Ready", but nothing arrives | No internet, so WhatsApp is waiting | Check the internet, then ask for a new OTP |
| "Different SBM message" | SBM changed the wording, or it was not a login OTP | Compare the SMS with `LOGIN_TEXT` in `OtpParser.java` |
| The group is not in the list | It is muted, or WhatsApp is open on that chat | Unmute it, close WhatsApp, and ask someone to send "hi" |
| It stops after some hours | The phone closes the app to save battery | Finish everything under **Permissions** in the app, including Autostart |
| "Update not installed" | The phone blocked it | Try again, or install by USB |

**Until it is fixed,** choose **Copy only** and paste the OTP in the group.

## The group never appears on Android 15 or newer

Some phones hide notifications that contain codes. With the phone connected by USB, run this, then send another group message:

```
D:\Android\Sdk\platform-tools\adb.exe shell cmd appops set com.otpshare.app RECEIVE_SENSITIVE_NOTIFICATIONS allow
```
