package com.goowei.budsclassicwidget;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class StateReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !Prefs.ACTION_STATE_UPDATE.equals(intent.getAction())) {
            return;
        }
        Prefs.saveState(context, intent);
        BudsClassicWidgetProvider.updateAll(context);
    }
}
