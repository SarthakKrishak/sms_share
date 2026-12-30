# How it works

## From SMS to WhatsApp

```
SMS arrives
   |
SmsReceiver      Is the sender SBMGOI? If not, ignore it.
   |
OtpParser        Is it exactly the login text? Take out the code.
   |
OtpHandler       Which mode is on?
   |
   |-- Auto send --> GroupLink --> WhatsApp group gets "OTP - 204659"
   |                    |
   |                    '-- not possible now? Copy it, show an alert,
   |                        and try again for 5 minutes
   |
   |-- Copy only --> Copy it and show an alert. A tap opens WhatsApp.
   |
   '-- Stopped ----> Android does not give the app any text at all
```

## How it posts to a group without the WhatsApp API

WhatsApp has no free way for an app to post in a group. But every WhatsApp group notification has a **Reply** button, and Android lets an app with notification access press it.

1. Someone sends a message in the group, so WhatsApp shows a notification.
2. `WhatsAppListener` sees it and `GroupLink` keeps its Reply button.
3. The button keeps working after the notification is gone, so one message is enough for many OTPs.

A copy of the button is also kept inside the app's own "Auto send is on" notification. That is how it survives if Android closes the app.

**The button is lost when** the phone restarts, or WhatsApp is updated or force-stopped. It can also be lost when OTP Share itself is updated. The app then shows "Waiting for one new message". The next message from anyone in the group brings it back.

## How the group is recognised

By WhatsApp's own id for the group, never by its name. Anyone can create another group with the same name, and nothing is sent to it.

## What the top of the screen says

`HomeState` picks one of these, checked in this order:

| State | Shown as |
|---|---|
| `FIRST_RUN` | Let's set up |
| `STOPPED` | Stopped |
| `NEEDS_PERMISSION` | Permission needed |
| `COPY` | Copy only is on |
| `NEEDS_GROUP` | Choose a group |
| `WAITING` | Waiting for one new message |
| `READY` | Ready |

## Battery

The app has no loop, no timer and no location, and it never keeps the phone awake. Android starts it for a moment only when:

- an SMS arrives (not while Stopped)
- another app shows a notification, which is ignored unless it is from WhatsApp. Ongoing ones, such as music and downloads, are not passed to the app at all on Android 12 and newer
- the daily update check is due

Its own notification is posted again only when something in it has changed.

## Language

The button at the top right switches between Hindi and English. `Lang` remembers the choice and applies it to the screen and the notifications. Before the button is used, the app follows the phone's language. The message sent to the group is the same in both.
