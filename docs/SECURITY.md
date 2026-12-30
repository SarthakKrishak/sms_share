# Security

## What can leave the phone

Only two texts, and only to the chosen WhatsApp group:

- `OTP - ` followed by 4 to 8 digits
- `OTP Share test message`

The app uses the internet only to download updates. It never uploads anything.

## Protections

| Risk | Protection | Where |
|---|---|---|
| A bank OTP or private text is shared | The sender and the whole text must match the SBM login message exactly | `OtpParser` |
| An SBM password reset is shared | Its text does not match, so it is only listed as "Different SBM message" | `OtpParser` |
| Someone makes a group with the same name | Groups are matched by WhatsApp's id, not the name | `Chat` |
| Another app fakes an SMS | Only Android itself may deliver texts to the app | `AndroidManifest.xml` |
| The OTP is seen on the lock screen | The code is hidden if the phone hides private notifications | `Notifications` |
| OTPs pile up in storage | The history keeps two digits. A full code is stored only while it waits to be sent | `Store` |
| A fake update | It must match its checksum, be newer, and be signed with the same key. Android then asks the user | `Updater` |

A waiting code is never sent after 5 minutes. It is deleted the next time the app runs.

## Permissions

| Permission | Why |
|---|---|
| Receive SMS | To see the OTP arrive. The app cannot open the SMS inbox |
| Notification access | To use WhatsApp's Reply button. Android gives access to all notifications, but the code skips every app except WhatsApp |
| Notifications | To show alerts |
| Ignore battery saving | So Android does not close the app |
| Start after restart | To show the mode again |
| Internet, network state | To download updates |
| Install apps | To start an update, which the user confirms |

## Limits

- Everyone in the WhatsApp group sees the OTPs. Keep its members under control.
- If the phone's owner logs in to the portal, that OTP goes to the group too. Choose **Stopped** first.
- "Sent" means WhatsApp accepted the message. Without internet, WhatsApp sends it later.
