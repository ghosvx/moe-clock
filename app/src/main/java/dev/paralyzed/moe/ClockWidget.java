package dev.paralyzed.moe;

import android.app.*;
import android.graphics.*;
import android.os.Build;
import java.util.Calendar;
import android.appwidget.*;
import android.content.*;
import android.view.View;
import android.widget.RemoteViews;
import static android.appwidget.AppWidgetManager.*;

public final class ClockWidget extends AppWidgetProvider {
    static final int[] PANELS={0,R.drawable.panel1,R.drawable.panel2,R.drawable.panel3};
    private static final String TICK="dev.paralyzed.moe.TICK";

    // Launcher processes may ignore packaged fonts. Rasterise in our process.
    static Bitmap render(Context c,Engine.Options options,String time) {
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        paint.setTypeface(c.getResources().getFont(Engine.resource(c,options.key,"font")));
        paint.setTextSize(120);
        Bitmap bitmap=Bitmap.createBitmap((int)Math.ceil(paint.measureText(time))+2,120,Bitmap.Config.ARGB_8888);
        new Canvas(bitmap).drawText(time,1,100,paint);
        return bitmap;
    }

    static RemoteViews views(Context c,int id,Engine.Options options) {
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
        Calendar now=Calendar.getInstance();
        String time=Engine.time(now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE),options.twelve);
        v.setImageViewBitmap(R.id.bitmap,render(c,options,time));
        v.setContentDescription(R.id.bitmap,time+" · "+Engine.name(options.key));
        v.setInt(R.id.panel,"setBackgroundResource",PANELS[options.bg]);
        v.setCharSequence(R.id.readout,"setFormat12Hour",options.format());
        v.setCharSequence(R.id.readout,"setFormat24Hour",options.format());
        v.setViewVisibility(R.id.readout,options.label ? View.VISIBLE : View.GONE);
        if(id!=INVALID_APPWIDGET_ID) {
            Intent edit=new Intent(c,MainActivity.class).setAction(ACTION_APPWIDGET_CONFIGURE)
                .putExtra(EXTRA_APPWIDGET_ID,id);
            v.setOnClickPendingIntent(R.id.panel,PendingIntent.getActivity(c,id,edit,
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        }
        return v;
    }
    private static PendingIntent alarm(Context c) {
        return PendingIntent.getBroadcast(c,0,new Intent(c,ClockWidget.class).setAction(TICK),
            PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    private static void schedule(Context c){
        AlarmManager a=c.getSystemService(AlarmManager.class);
        long next=Engine.next(System.currentTimeMillis());
        if(Build.VERSION.SDK_INT<31 || a.canScheduleExactAlarms()) {
            try {
                a.setExact(AlarmManager.RTC,next,alarm(c));
                return;
            } catch(SecurityException revoked) { /* permission changed during update */ }
        }
        a.set(AlarmManager.RTC,next,alarm(c));
    }
    @Override public void onReceive(Context c,Intent intent) {
        String action=intent.getAction();
        if(TICK.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||
           Intent.ACTION_TIMEZONE_CHANGED.equals(action)||Intent.ACTION_BOOT_COMPLETED.equals(action)||
           Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)||
           AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(action)){
            AppWidgetManager mgr=getInstance(c);
            onUpdate(c,mgr,mgr.getAppWidgetIds(new ComponentName(c,ClockWidget.class)));
        } else super.onReceive(c,intent);
    }
    @Override public void onDisabled(Context c) {
        c.getSystemService(AlarmManager.class).cancel(alarm(c));
    }
    static void save(Context c,int id,String data) {
        if(id==INVALID_APPWIDGET_ID) return;
        Engine.Options options=new Engine.Options(data);
        Engine.prefs(c).edit().putString("clock"+id,options.encode()).apply();
        getInstance(c).updateAppWidget(id,views(c,id,options));
        schedule(c);
    }
    @Override public void onUpdate(Context c,AppWidgetManager mgr,int[] ids) {
        for(int id:ids) {
            String data=Engine.prefs(c).getString("clock"+id,Engine.prefs(c).getString("last",""));
            mgr.updateAppWidget(id,views(c,id,new Engine.Options(data)));
        }
        if(ids.length>0) schedule(c);
    }
    @Override public void onDeleted(Context c,int[] ids) {
        SharedPreferences.Editor e=Engine.prefs(c).edit();
        for(int id:ids) e.remove("clock"+id);
        e.apply();
    }
    @Override public void onRestored(Context c,int[] oldIds,int[] newIds) {
        for(int i=0;i<oldIds.length;i++) save(c,newIds[i],Engine.prefs(c).getString("clock"+oldIds[i],""));
    }
}
