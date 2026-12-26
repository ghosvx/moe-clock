package dev.paralyzed.moe;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.LocaleManager;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Build;
import android.os.LocaleList;
import java.util.Locale;

final class Languages {
    private static final String[] TAGS={"","en","uk","ru"};
    private static final String PREF="language";

    private static String selected(Context c) {
        if(Build.VERSION.SDK_INT>=33) {
            LocaleList locales=c.getSystemService(LocaleManager.class).getApplicationLocales();
            return locales.isEmpty() ? "" : locales.get(0).getLanguage();
        }
        return Engine.prefs(c).getString(PREF,"");
    }

    static Context localized(Context c) {
        if(Build.VERSION.SDK_INT>=33)return c;
        String tag=selected(c);
        if(tag.isEmpty())return c;
        Configuration config=new Configuration(c.getResources().getConfiguration());
        config.setLocale(Locale.forLanguageTag(tag));
        return c.createConfigurationContext(config);
    }

    static String badge(Context c) {
        String tag=c.getResources().getConfiguration().getLocales().get(0).getLanguage();
        return tag.equals("uk")?"UK":tag.equals("ru")?"RU":"EN";
    }

    static void show(Activity a) {
        String[] names={a.getString(R.string.system_default),"English","Українська","Русский"};
        String tag=selected(a);
        int current=0;
        for(int i=1;i<TAGS.length;i++) if(TAGS[i].equals(tag))current=i;
        AlertDialog dialog=new AlertDialog.Builder(a)
            .setTitle(R.string.language)
            .setSingleChoiceItems(names,current,(d,index)->{
                d.dismiss();
                String lang=TAGS[index];
                if(tag.equals(lang))return;
                if(Build.VERSION.SDK_INT>=33) {
                    a.getSystemService(LocaleManager.class).setApplicationLocales(LocaleList.forLanguageTags(lang));
                } else {
                    Engine.prefs(a).edit().putString(PREF,lang).apply();
                    a.recreate();
                }
            })
            .setNegativeButton(R.string.cancel,null).create();
        dialog.show();
        dialog.getWindow().setBackgroundDrawable(Art.box(a,Art.CREAM,24,1.5f,Art.INK));
    }
}
