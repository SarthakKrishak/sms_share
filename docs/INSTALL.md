# Install on a phone

The first install needs a USB cable. Google Play Protect may block apps that read SMS when they are installed from a browser, WhatsApp or a file manager. Later versions come through the **Update app** button.

## 1. Prepare the phone

1. Open **Settings > About phone** and tap the build number seven times. This opens Developer options. On some phones it is under **Software information**.
2. In **Developer options**, turn on **USB debugging**.
3. Connect the cable and tap **Allow** on the phone.

## 2. Install

In PowerShell, in the project folder:

```
.\install.ps1
```

It installs the newest version in `publish/`. If OTP Share is already on the phone, its group and settings are kept.

## 3. Set up

1. Open OTP Share. For Hindi, press **हिन्दी** at the top right.
2. Follow the numbered steps. The last one is choosing the group: close WhatsApp, have someone send "hi" in the group, and it appears in the list. The group must not be muted.
3. Press **Start Auto send**.
4. Press **Send a test message** and check it in WhatsApp.

## 4. Afterwards

- Turn **USB debugging** off.
- Under **Notification access**, limit OTP Share to WhatsApp if the phone offers a list of apps.
- In the WhatsApp group, let only admins add members, because everyone in it sees the OTPs.
