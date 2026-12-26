package dev.paralyzed.moe;

import android.content.Context;
import android.content.SharedPreferences;

final class Engine {
    static { System.loadLibrary("moe"); }
    static native String catalog();
    static native int[] select(int category, String query, String favorites);
    static native String config(String encoded);
    static native String time(int minutes,boolean twelve);
    static native long next(long epochMs);

    static final String[][] THEMES;
    static {
        String[] lines = catalog().trim().split("\\r?\\n");
        THEMES = new String[lines.length][];
        for (int i=0;i<lines.length;i++) THEMES[i]=lines[i].split("\\t");
    }

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("clocks", Context.MODE_PRIVATE);
    }
    static int resource(Context c,String key,String type) {
        return c.getResources().getIdentifier("moe_"+key.replace('-','_'),type,c.getPackageName());
    }
    static String name(String key) {
        for (String[] row : THEMES) if (row[0].equals(key)) return row[1];
        return THEMES[0][1];
    }

    static final class Options {
        String key;
        int bg;
        boolean twelve, label;
        Options(String value) {
            String[] fields=config(value).split("\\|");
            key=fields[0];
            bg=Integer.parseInt(fields[1]);
            twelve=fields[2].equals("12");
            label=fields[3].equals("1");
        }
        String format() {return twelve ? "hh:mm" : "HH:mm";}
        String encode() {return key+"|"+bg+"|"+(twelve?12:24)+"|"+(label?1:0);}
    }
}
