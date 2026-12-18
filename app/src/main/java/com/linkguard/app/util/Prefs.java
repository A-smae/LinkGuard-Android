package com.linkguard.app.util;

import android.content.Context;
import android.content.SharedPreferences;

/** Stockage local (privé à l'application) de la clé URLhaus saisie par l'utilisateur. */
public final class Prefs {
    private static final String FILE = "linkguard_prefs";
    private static final String KEY_URLHAUS = "urlhaus_auth_key";

    private Prefs() { }

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String getUrlhausKey(Context c) {
        String k = sp(c).getString(KEY_URLHAUS, "");
        return k == null ? "" : k.trim();
    }

    public static void setUrlhausKey(Context c, String key) {
        sp(c).edit().putString(KEY_URLHAUS, key == null ? "" : key.trim()).apply();
    }

    public static void clearUrlhausKey(Context c) {
        sp(c).edit().remove(KEY_URLHAUS).apply();
    }
}
