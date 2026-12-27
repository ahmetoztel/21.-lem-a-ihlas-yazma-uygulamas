package com.hattinur.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Bir kitabın bölümleri. */
public class KitapActivity extends Activity {
    private Katalog.Kitap kitap;
    private final List<Katalog.Bolum> liste = new ArrayList<>();
    private BaseAdapter uyar;

    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        kitap = Katalog.kitap(this, getIntent().getStringExtra("kitap"));
        if (kitap == null) { finish(); return; }
        liste.addAll(kitap.bolumler);
        LinearLayout kok = new LinearLayout(this); kok.setOrientation(LinearLayout.VERTICAL);
        int p = Arayuz.yanPay(this); kok.setPadding(p, dp(12), p, 0); Arayuz.kenarlar(kok);
        kok.addView(Arayuz.ust(this, kitap.osmanlica, kitap.ad), Arayuz.alt(dp(8)));
        if (kitap.bolumler.size() > 12) {
            EditText ara = new EditText(this); ara.setHint("Bölüm ara"); ara.setSingleLine(); ara.setTextSize(16);
            ara.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence c, int a, int b, int d) {} public void onTextChanged(CharSequence c, int a, int b, int d) {}
                public void afterTextChanged(Editable e) { suz(e.toString()); }
            });
            kok.addView(ara, Arayuz.alt(dp(4)));
        }
        ListView l = new ListView(this); l.setDividerHeight(dp(8)); l.setDivider(null); l.setDividerHeight(dp(8)); l.setFocusable(false);
        l.setClipToPadding(false); l.setPadding(0, dp(4), 0, dp(24));
        l.setAdapter(uyar = new BaseAdapter() {
            public int getCount() { return liste.size(); } public Object getItem(int i) { return liste.get(i); } public long getItemId(int i) { return i; }
            public View getView(int i, View v, ViewGroup g) { return satir(liste.get(i)); }
        });
        l.setOnItemClickListener((a, v, i, id) -> startActivity(new Intent(this, BolumActivity.class).putExtra("bolum", liste.get(i).id())));
        kok.addView(l, new LinearLayout.LayoutParams(-1, 0, 1));
        kok.setFocusableInTouchMode(true);
        setContentView(kok); kok.requestFocus();
    }
    @Override protected void onResume() { super.onResume(); if (uyar != null) uyar.notifyDataSetChanged(); }
    private int dp(float v) { return Arayuz.dp(this, v); }

    /** Türkçe harf, şapka ve kesme farkı gözetmeden arar. */
    static String sade(String s) {
        return java.text.Normalizer.normalize(s.toLowerCase(new Locale("tr")), java.text.Normalizer.Form.NFD).replaceAll("[^\\p{L}\\p{N} ]", "").replace('ı', 'i');
    }
    void suz(String s) {
        String a = sade(s).trim(); liste.clear();
        for (Katalog.Bolum b : kitap.bolumler) if (sade(b.ad + " " + b.konu).contains(a)) liste.add(b);
        uyar.notifyDataSetChanged();
    }

    private View satir(Katalog.Bolum b) {
        LinearLayout k = new LinearLayout(this); k.setGravity(Gravity.CENTER_VERTICAL);
        k.setBackground(Arayuz.kart(this)); k.setPadding(dp(16), dp(12), dp(16), dp(12));
        LinearLayout o = new LinearLayout(this); o.setOrientation(LinearLayout.VERTICAL);
        TextView ad = Arayuz.yazi(this, b.ad, 17, Arayuz.KOYU); ad.setMaxLines(3); ad.setEllipsize(TextUtils.TruncateAt.END); o.addView(ad);
        if (!b.konu.isEmpty()) { TextView t = Arayuz.yazi(this, "\u200E" + b.konu, 13, Arayuz.SOLUK); t.setMaxLines(2); t.setEllipsize(TextUtils.TruncateAt.END); o.addView(t); }
        k.addView(o, new LinearLayout.LayoutParams(0, -2, 1));
        String oz = Depo.ozet(this, b);
        TextView d = Arayuz.yazi(this, (oz != null ? oz + " yazıldı\n" : Metin.var(this, b) ? "Tablette\n" : "") + "s. " + b.ilk, 13, oz != null ? Arayuz.YESIL : Arayuz.SOLUK);
        d.setGravity(Gravity.END); d.setPadding(dp(12), 0, 0, 0); k.addView(d);
        return k;
    }
}
