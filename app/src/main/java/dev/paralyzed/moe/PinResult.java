package dev.paralyzed.moe;

import android.content.*;
import android.widget.Toast;
import static android.appwidget.AppWidgetManager.*;

public final class PinResult extends BroadcastReceiver {
    @Override public void onReceive(Context context,Intent intent) {
        int id=intent.getIntExtra(EXTRA_APPWIDGET_ID,INVALID_APPWIDGET_ID);
        if(id!=INVALID_APPWIDGET_ID && intent.hasExtra("options")) {
            ClockWidget.save(context,id,intent.getStringExtra("options"));
            Toast.makeText(context,Languages.localized(context).getString(R.string.added),Toast.LENGTH_SHORT).show();
        }
    }
}
