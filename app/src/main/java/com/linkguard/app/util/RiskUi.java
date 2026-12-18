package com.linkguard.app.util;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import androidx.core.content.ContextCompat;

import com.linkguard.app.R;
import com.linkguard.app.model.RiskLevel;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class RiskUi {
    private RiskUi() { }

    public static int color(Context c, RiskLevel level) {
        switch (level) {
            case CRITICAL: return ContextCompat.getColor(c, R.color.risk_critical);
            case HIGH: return ContextCompat.getColor(c, R.color.risk_high);
            case MEDIUM: return ContextCompat.getColor(c, R.color.risk_medium);
            default: return ContextCompat.getColor(c, R.color.risk_low);
        }
    }

    /** Colore le fond ovale (bg_score_circle ou bg_badge) d'une vue. */
    public static void tint(View v, int color) {
        Drawable d = v.getBackground();
        if (d != null) {
            d = d.mutate();
            if (d instanceof GradientDrawable) ((GradientDrawable) d).setColor(color);
        }
    }

    public static String formatDate(long millis) {
        return new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date(millis));
    }
}
