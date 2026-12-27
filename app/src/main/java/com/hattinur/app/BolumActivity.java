package com.hattinur.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.*;
import android.util.LruCache;
import android.view.*;
import android.widget.*;
import java.util.concurrent.*;

/** Bir bölümün hat seçimi ve sayfa listesi; metin yoksa önce indirir. */
public class BolumActivity extends Activity {
    static final ExecutorService AG = Executors.newSingleThreadExecutor();
    private static final ExecutorService KUCUK = Executors.newFixedThreadPool(2);
    private static final LruCache<String, Bitmap> ONBELLEK = new LruCache<>(60);
    private Katalog.Bolum bolum;
    private int hat, sayfa;
    private LinearLayout kok;
    private boolean hazir;
    private ListView liste;
    private Future<?> is;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        bolum = Katalog.bolum(this, getIntent().getStringExtra("bolum"));
        hat = Depo.hat(this, bolum);
        kok = new LinearLayout(this); kok.setOrientation(LinearLayout.VERTICAL);
        int p = Arayuz.yanPay(this); kok.setPadding(p, dp(12), p, 0); Arayuz.kenarlar(kok);
        setContentView(kok);
        hazirla();
    }
    @Override protected void onResume() { super.onResume(); if (hazir) { hat = Depo.hat(this, bolum); hazirla(); } }
    @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); if (hazir) kur(); }
    @Override protected void onDestroy() { super.onDestroy(); if (is != null) is.cancel(true); }

    private int dp(float v) { return Arayuz.dp(this, v); }
    private View ust() { return Arayuz.ust(this, bolum.yerlesik ? "إخلاص رساله‌سى" : null, bolum.yerlesik ? "Yirmi Birinci Lem'a" : Katalog.kitap(this, bolum.kitap).ad + "\n" + bolum.ad); }

    /** Metni gerekirse indirir, dizer, sonra listeyi kurar. */
    private void hazirla() {
        final TextView durum = hazir ? null : bekle(Metin.var(this, bolum) ? "Sayfalar hazırlanıyor…" : "Metin indiriliyor…");
        final int h = hat;
        is = AG.submit(() -> {
            try {
                if (!Metin.var(this, bolum)) Metin.indir(this, bolum, n -> runOnUiThread(() -> { if (durum != null) durum.setText("Metin indiriliyor… kitap sayfası " + n); }));
                final int n = Depo.sayfaSayisi(this, bolum, h);
                runOnUiThread(() -> { if (isDestroyed() || h != hat) return; sayfa = n; hazir = true; kur(); });
            } catch (Exception e) {
                android.util.Log.e("HattiNur", "bölüm hazırlanamadı", e);
                runOnUiThread(() -> { if (!isDestroyed()) hata(e); });
            }
        });
    }
    private TextView bekle(String s) {
        kok.removeAllViews(); kok.addView(ust());
        ProgressBar p = new ProgressBar(this); kok.addView(p, new LinearLayout.LayoutParams(-1, dp(120)));
        TextView t = Arayuz.yazi(this, s, 16, Arayuz.KOYU); t.setGravity(Gravity.CENTER); kok.addView(t);
        return t;
    }
    private void hata(Exception e) {
        hazir = false; kok.removeAllViews(); kok.addView(ust());
        boolean ag = e instanceof java.io.IOException;
        TextView t = Arayuz.yazi(this, ag ? "Bölüm indirilemedi. İnternet bağlantınızı kontrol edip tekrar deneyin.\nBölüm bir kez indikten sonra internetsiz de açılır." : "Bölüm açılamadı: " + e.getMessage(), 16, Arayuz.KOYU);
        t.setGravity(Gravity.CENTER); t.setPadding(0, dp(40), 0, dp(24)); kok.addView(t);
        kok.addView(Arayuz.dugme(this, "Tekrar dene", v -> hazirla()));
    }

    private void ac(int no) { startActivity(new Intent(this, YazActivity.class).putExtra("bolum", bolum.id()).putExtra("hat", hat).putExtra("no", no)); }

    private void kur() {
        Parcelable yer = liste == null ? null : liste.onSaveInstanceState();
        kok.removeAllViews();
        LinearLayout bas = new LinearLayout(this); bas.setOrientation(LinearLayout.VERTICAL);
        bas.addView(ust());
        LinearLayout sec = new LinearLayout(this); int ilk = Depo.ilkHat(bolum);
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, -2); sp.setMargins(0, dp(14), 0, dp(14)); bas.addView(sec, sp);
        for (int h = ilk; h < Depo.HAT.length; h++) {
            final int hh = h; boolean on = h == hat;
            String alt = "";
            if (on || bolum.yerlesik) {
                int n = bolum.yerlesik ? Depo.SAYFA[h] : sayfa, top = 0;
                for (int i = 1; i <= n; i++) top += Depo.yuzde(this, bolum, h, i);
                alt = "\n" + n + " sayfa · %" + top / Math.max(1, n) + " yazıldı";
            }
            TextView t = Arayuz.yazi(this, Depo.HAT_ADI[h] + alt, 15, on ? 0xFFFFFFFF : Arayuz.KOYU);
            t.setGravity(Gravity.CENTER); t.setPadding(dp(8), dp(12), dp(8), dp(12)); t.setSelected(on);
            t.setBackground(Arayuz.kutu(this, on ? Arayuz.YESIL : 0xFFFDFAF2, on ? Arayuz.YESIL : 0xFFCFC6B0));
            t.setOnClickListener(v -> { if (hat == hh) return; hat = hh; Depo.ayar(this).edit().putInt("hat", hh).apply(); liste = null; hazir = false; hazirla(); });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1); lp.setMargins(h == ilk ? 0 : dp(10), 0, 0, 0); sec.addView(t, lp);
        }
        final int son = Math.min(sayfa, Depo.ayar(this).getInt(Depo.sonAnahtar(bolum, hat), 1));
        bas.addView(Arayuz.dugme(this, (Depo.yuzde(this, bolum, hat, son) > 0 || son > 1 ? "Devam et · Sayfa " : "Yazmaya başla · Sayfa ") + son, v -> ac(son)), Arayuz.alt(dp(14)));

        final int sut = Math.max(2, getResources().getConfiguration().screenWidthDp / 170);
        liste = new ListView(this); liste.setDivider(null); liste.setClipToPadding(false); liste.setPadding(0, 0, 0, dp(24));
        liste.setSelector(new android.graphics.drawable.ColorDrawable(0)); liste.addHeaderView(bas, null, false);
        liste.setAdapter(new BaseAdapter() {
            public int getCount() { return (sayfa + sut - 1) / sut; } public Object getItem(int i) { return i; } public long getItemId(int i) { return i; }
            public boolean areAllItemsEnabled() { return false; } public boolean isEnabled(int i) { return false; }
            public View getView(int i, View v, ViewGroup g) {
                LinearLayout sat = new LinearLayout(BolumActivity.this); sat.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
                for (int j = 0; j < sut; j++) {
                    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.setMargins(dp(6), dp(6), dp(6), dp(10));
                    int n = i * sut + j + 1;
                    sat.addView(n <= sayfa ? kart(n) : new View(BolumActivity.this), lp);
                }
                return sat;
            }
        });
        kok.addView(liste, new LinearLayout.LayoutParams(-1, 0, 1));
        if (yer != null) liste.onRestoreInstanceState(yer);
    }

    private View kart(int n) {
        LinearLayout k = new LinearLayout(this); k.setOrientation(LinearLayout.VERTICAL);
        k.setBackground(Arayuz.kart(this)); k.setPadding(dp(8), dp(8), dp(8), dp(8));
        ImageView r = new ImageView(this) {
            @Override protected void onMeasure(int w, int h) { int g = MeasureSpec.getSize(w); setMeasuredDimension(g, g * Depo.YUK / Depo.GEN); }
        };
        r.setScaleType(ImageView.ScaleType.FIT_XY); r.setColorFilter(0xFF6E695D);
        final String a = Depo.anahtar(bolum, hat, n); final int h = hat;
        Bitmap b = ONBELLEK.get(a);
        if (b != null) r.setImageBitmap(b);
        else KUCUK.execute(() -> { Bitmap y = Depo.kilavuz(this, bolum, h, n, 8); ONBELLEK.put(a, y); r.post(() -> r.setImageBitmap(y)); });
        k.addView(r, new LinearLayout.LayoutParams(-1, -2));
        int y = Depo.yuzde(this, bolum, hat, n);
        TextView t = Arayuz.yazi(this, n + (y >= 100 ? "  ✓" : y > 0 ? "  ·  %" + y : ""), 14, y >= 100 ? Arayuz.YESIL : Arayuz.KOYU);
        t.setGravity(Gravity.CENTER); t.setPadding(0, dp(6), 0, 0); k.addView(t);
        ProgressBar p = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal); p.setMax(100); p.setProgress(y);
        k.addView(p, new LinearLayout.LayoutParams(-1, dp(8)));
        k.setContentDescription("Sayfa " + n + ", yüzde " + y + " yazıldı");
        k.setOnClickListener(v -> ac(n));
        return k;
    }
}
