package com.hattinur.app;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;

/** Listelerde ortak görünüm parçaları. */
final class Arayuz {
    static final int YESIL = YazActivity.YESIL, KOYU = 0xFF2B2A26, SOLUK = 0xFF5B564A;

    static int dp(Context c, float v) { return YazActivity.dp(c, v); }
    static void kenarlar(View v) {
        final int l = v.getPaddingLeft(), t = v.getPaddingTop(), r = v.getPaddingRight(), b = v.getPaddingBottom();
        v.setOnApplyWindowInsetsListener((w, in) -> {
            w.setPadding(l + in.getSystemWindowInsetLeft(), t + in.getSystemWindowInsetTop(), r + in.getSystemWindowInsetRight(), b + in.getSystemWindowInsetBottom());
            return in;
        });
    }
    static TextView yazi(Context c, String t, float boy, int renk) { TextView v = new TextView(c); v.setText(t); v.setTextSize(boy); v.setTextColor(renk); return v; }
    static TextView osmanlica(Context c, String t, float boy) {
        TextView v = yazi(c, t, boy, YESIL); v.setTypeface(Dizgi.yazi(c, true)); v.setGravity(Gravity.CENTER); return v;
    }
    static GradientDrawable kutu(Context c, int renk, int cizgi) { GradientDrawable g = new GradientDrawable(); g.setColor(renk); g.setCornerRadius(dp(c, 14)); g.setStroke(dp(c, 1), cizgi); return g; }
    static GradientDrawable kart(Context c) { return kutu(c, 0xFFFDFAF2, 0xFFCFC6B0); }
    static Button dugme(Context c, String t, View.OnClickListener l) {
        Button d = new Button(c); d.setAllCaps(false); d.setTextSize(17); d.setTextColor(KOYU); d.setText(t);
        d.setBackground(kutu(c, 0xFFE9C46A, 0xFFD9A93A)); d.setPadding(dp(c, 14), dp(c, 8), dp(c, 14), dp(c, 8)); d.setMinHeight(dp(c, 54)); d.setOnClickListener(l);
        return d;
    }
    /** Geri düğmesi ve ortalı başlık. */
    static View ust(android.app.Activity a, String osm, String ad) {
        LinearLayout l = new LinearLayout(a); l.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton g = new ImageButton(a); g.setImageResource(R.drawable.ic_arrow_back); g.setContentDescription("Geri"); g.setBackground(null); g.setColorFilter(KOYU);
        g.setOnClickListener(v -> a.finish()); l.addView(g, new LinearLayout.LayoutParams(dp(a, 48), dp(a, 48)));
        LinearLayout o = new LinearLayout(a); o.setOrientation(LinearLayout.VERTICAL);
        if (osm != null) o.addView(osmanlica(a, osm, 32));
        TextView t = yazi(a, ad, 17, SOLUK); t.setGravity(Gravity.CENTER); o.addView(t);
        l.addView(o, new LinearLayout.LayoutParams(0, -2, 1));
        l.addView(new View(a), new LinearLayout.LayoutParams(dp(a, 48), 1));
        return l;
    }
    static int yanPay(Context c) { return dp(c, c.getResources().getConfiguration().screenWidthDp >= 600 ? 28 : 16); }
    static LinearLayout.LayoutParams alt(int alt) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.setMargins(0, 0, 0, alt); return p; }
}
