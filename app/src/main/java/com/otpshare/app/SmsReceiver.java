package com.otpshare.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Telephony;
import android.telephony.SmsMessage;

public class SmsReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        if (!Telephony.Sms.Intents.SMS_RECEIVED_ACTION.equals(intent.getAction())) return;
        Store store = new Store(c);
        if (store.mode() == Mode.STOPPED) return;

        SmsMessage[] parts = Telephony.Sms.Intents.getMessagesFromIntent(intent);
        if (parts == null || parts.length == 0 || parts[0] == null) return;
        if (!OtpParser.isSbmSender(parts[0].getDisplayOriginatingAddress())) return;

        StringBuilder body = new StringBuilder();
        for (SmsMessage p : parts) if (p != null) body.append(p.getDisplayMessageBody());
        String code = OtpParser.findCode(body.toString());
        if (code == null) {
            store.log(c.getString(R.string.log_other_sbm));
        } else if (Store.isNewSms(code, parts[0].getTimestampMillis())) {
            OtpHandler.onOtp(c, code);
        }
    }
}
