package com.hattinur.app;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Yazma ekranı. */
public class YazActivity extends Activity implements SayfaView.Dinleyici {
    static final int YESIL = 0xFF1F4D3F;
    static final int[] RENK = {0xFF1A1A1A, 0xFF16306B, 0xFF5A3214, 0xFF9B1C1C, 0xFF1F5B3A};
    static final ExecutorService IS = Executors.newSingleThreadExecutor();

    SayfaView sayfa;
    Katalog.Bolum bolum;
    int hat, no, sayi;
    private SharedPreferences ayar;
    private final Handler el = new Handler(Looper.getMainLooper());
    private final Map<String, ImageButton> dugme = new HashMap<>();
    private TextView baslik;
    private Bitmap kucuk;
    private boolean kirli;
    private int sonYuzde;
    private final Runnable kaydetR = this::kaydet;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        ayar = Depo.ayar(this);
        bolum = Katalog.bolum(this, getIntent().getStringExtra("bolum"));
        hat = getIntent().getIntExtra("hat", 0);
        sayi = Depo.sayfaSayisi(this, bolum, hat);
        no = b != null ? b.getInt("no", 1) : getIntent().getIntExtra("no", 1);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        LinearLayout kok = new LinearLayout(this);
        kok.setOrientation(LinearLayout.VERTICAL);
        Arayuz.kenarlar(kok);

        LinearLayout ust = new LinearLayout(this);
        ust.setGravity(Gravity.CENTER_VERTICAL);
        dugmeEkle(ust, "liste", R.drawable.ic_arrow_back, "Sayfa listesi", v -> finish());
        baslik = new TextView(this); baslik.setTextSize(15); baslik.setTextColor(0xFF2B2A26); baslik.setMaxLines(2); baslik.setEllipsize(android.text.TextUtils.TruncateAt.END);
        ust.addView(baslik, new LinearLayout.LayoutParams(0, -2, 1));
        dugmeEkle(ust, "sonraki", R.drawable.ic_chevron_left, "Sonraki sayfa", v -> git(no + 1));
        dugmeEkle(ust, "onceki", R.drawable.ic_chevron_right, "Önceki sayfa", v -> git(no - 1));
        kok.addView(ust, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout arac = new LinearLayout(this);
        dugmeEkle(arac, "kalem", R.drawable.ic_edit, "Kalem", v -> { sayfa.silgi = false; tazele(); });
        dugmeEkle(arac, "silgi", R.drawable.ic_ink_eraser, "Silgi", v -> { sayfa.silgi = true; tazele(); });
        dugmeEkle(arac, "geri", R.drawable.ic_undo, "Geri al", v -> sayfa.geriAl());
        dugmeEkle(arac, "ileri", R.drawable.ic_redo, "Yinele", v -> sayfa.yinele());
        dugmeEkle(arac, "ayar", R.drawable.ic_tune, "Mürekkep ve kılavuz ayarı", v -> ayarlar());
        dugmeEkle(arac, "goz", R.drawable.ic_visibility, "Gri yazıyı göster / gizle", v -> { sayfa.kilavuzAcik = !sayfa.kilavuzAcik; sayfa.invalidate(); tazele(); });
        dugmeEkle(arac, "zoom", R.drawable.ic_zoom_in, "Yakınlaştır / sığdır", v -> { if (sayfa.yakin()) sayfa.sigdir(); else sayfa.yakinlastir(); });
        dugmeEkle(arac, "parmak", R.drawable.ic_touch_app, "Parmakla yazma", v -> {
            sayfa.parmakYazar = !sayfa.parmakYazar;
            ayar.edit().putBoolean("parmak", sayfa.parmakYazar).apply(); tazele();
            soyle(sayfa.parmakYazar ? "Parmak yazar; iki parmak kaydırır ve yakınlaştırır" : "Yalnız kalem yazar; parmak sayfayı kaydırır");
        });
        dugmeEkle(arac, "sil", R.drawable.ic_delete, "Sayfayı temizle", v -> new AlertDialog.Builder(this)
                .setMessage("Bu sayfada yazdıklarınız temizlensin mi?")
                .setPositiveButton("Temizle", (d, w) -> sayfa.temizle()).setNegativeButton("Vazgeç", null).show());
        if (Build.VERSION.SDK_INT >= 29) dugmeEkle(arac, "indir", R.drawable.ic_download, "Yazdığımı resim olarak kaydet", v -> disaAktar());
        for (int i = 0; i < arac.getChildCount(); i++) arac.getChildAt(i).setLayoutParams(new LinearLayout.LayoutParams(0, dp(this, 48), 1));
        kok.addView(arac, new LinearLayout.LayoutParams(-1, -2));

        sayfa = new SayfaView(this);
        sayfa.dinleyici = this;
        sayfa.parmakYazar = ayar.getBoolean("parmak", true);
        sayfa.renk = ayar.getInt("renk", RENK[0]);
        sayfa.koyuluk = ayar.getInt("koyuluk", 32);
        sayfa.kalinlik = ayar.getFloat("kalinlik" + hat, new float[]{5, 8, 8}[hat]);
        kok.addView(sayfa, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(kok);
        ac();
    }

    private void dugmeEkle(LinearLayout l, String ad, int ikon, String aciklama, View.OnClickListener t) {
        ImageButton d = new ImageButton(this);
        d.setImageResource(ikon); d.setContentDescription(aciklama); d.setTooltipText(aciklama);
        d.setBackground(zemin(false)); d.setOnClickListener(t);
        l.addView(d, new LinearLayout.LayoutParams(dp(this, 48), dp(this, 48)));
        dugme.put(ad, d);
    }

    private Drawable zemin(boolean secili) {
        GradientDrawable g = new GradientDrawable(); g.setCornerRadius(dp(this, 12)); g.setColor(secili ? YESIL : 0);
        GradientDrawable maske = new GradientDrawable(); maske.setCornerRadius(dp(this, 12)); maske.setColor(-1);
        return new RippleDrawable(android.content.res.ColorStateList.valueOf(0x331F4D3F), new InsetDrawable(g, dp(this, 3)), new InsetDrawable(maske, dp(this, 3)));
    }

    private void sec(String ad, boolean secili) {
        ImageButton d = dugme.get(ad); d.setBackground(zemin(secili)); d.setSelected(secili);
        d.setColorFilter(secili ? 0xFFFFFFFF : 0xFF2B2A26);
    }
    private void etkin(String ad, boolean e) { ImageButton d = dugme.get(ad); d.setEnabled(e); d.setAlpha(e ? 1 : .3f); }

    private void tazele() {
        sec("kalem", !sayfa.silgi); sec("silgi", sayfa.silgi); sec("parmak", sayfa.parmakYazar);
        dugme.get("goz").setImageResource(sayfa.kilavuzAcik ? R.drawable.ic_visibility : R.drawable.ic_visibility_off);
        etkin("geri", sayfa.geriVar()); etkin("ileri", sayfa.ileriVar());
        etkin("onceki", no > 1); etkin("sonraki", no < sayi);
        baslik.setText((bolum.yerlesik ? "İhlas Risalesi" : bolum.ad) + " · " + Depo.HAT_ADI[hat] + "\nSayfa " + no + " / " + sayi + "  ·  %" + sonYuzde + " yazıldı");
    }

    private void ac() {
        sonYuzde = Depo.yuzde(this, bolum, hat, no);
        ayar.edit().putInt(Depo.sonAnahtar(bolum, hat), no).putInt("hat", hat).putString("sonBolum", bolum.id()).apply();
        sayfa.sayfaAc(Depo.kilavuz(this, bolum, hat, no, 1), okuBekle());
        kucuk = Depo.kilavuz(this, bolum, hat, no, 8);
        sayfa.kilavuzAcik = true;
        kirli = false;
        tazele();
    }
    private List<Cizgi> okuBekle() {
        try { return IS.submit(() -> Depo.oku(this, bolum, hat, no)).get(); }   // önceki kayıt bitmeden okunmaz
        catch (Exception e) { throw new RuntimeException(e); }
    }

    private void git(int yeni) {
        if (yeni < 1 || yeni > sayi) return;
        kaydet(); no = yeni; ac();
    }

    @Override public void degisti() { kirli = true; tazele(); el.removeCallbacks(kaydetR); el.postDelayed(kaydetR, 700); }

    @Override public void kalemGoruldu() {
        if (ayar.getBoolean("kalemGoruldu", false)) return;
        sayfa.parmakYazar = false;
        ayar.edit().putBoolean("kalemGoruldu", true).putBoolean("parmak", false).apply();
        tazele();
        soyle("Kalem algılandı: kalem yazar, parmak sayfayı kaydırır");
    }

    private void kaydet() {
        el.removeCallbacks(kaydetR);
        if (!kirli) return;
        kirli = false;
        final int h = hat, n = no; final List<Cizgi> l = sayfa.cizgiler(); final Bitmap k = kucuk;
        final Context c = getApplicationContext();
        IS.execute(() -> {
            try { Depo.kaydet(c, bolum, h, n, l); }
            catch (IOException e) { el.post(() -> { kirli = true; soyle("Kaydedilemedi: tablette boş yer olmayabilir"); }); return; }
            int y = Depo.ilerleme(k, l);
            Depo.yuzdeYaz(c, bolum, h, n, y);
            el.post(() -> {
                if (h != hat || n != no) return;
                if (y >= 100 && sonYuzde < 100) soyle("بارك الله  —  Bu sayfa tamamlandı");
                sonYuzde = y; tazele();
            });
        });
    }

    private void soyle(String s) { Toast.makeText(this, s, Toast.LENGTH_LONG).show(); }

    private void ayarlar() {
        LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL);
        int p = dp(this, 24); l.setPadding(p, dp(this, 16), p, 0);
        l.addView(etiket("Mürekkep rengi"));
        LinearLayout r = new LinearLayout(this);
        String[] ad = {"Siyah", "Lacivert", "Kahverengi", "Kırmızı", "Yeşil"};
        List<View> hepsi = new ArrayList<>();
        for (int i = 0; i < RENK.length; i++) {
            final int renk = RENK[i];
            View v = new View(this); v.setContentDescription(ad[i]);
            v.setTag(renk); hepsi.add(v);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(this, 48), dp(this, 48)); lp.setMargins(0, dp(this, 8), dp(this, 10), dp(this, 12));
            v.setOnClickListener(x -> { sayfa.renk = renk; sayfa.silgi = false; ayar.edit().putInt("renk", renk).apply(); renkleriBoya(hepsi); tazele(); });
            r.addView(v, lp);
        }
        renkleriBoya(hepsi); l.addView(r);
        l.addView(etiket("Kalem kalınlığı"));
        l.addView(cubuk(2, 18, Math.round(sayfa.kalinlik), v -> { sayfa.kalinlik = v; ayar.edit().putFloat("kalinlik" + hat, v).apply(); }));
        l.addView(etiket("Gri kılavuz yazının koyuluğu"));
        l.addView(cubuk(8, 70, sayfa.koyuluk, v -> { sayfa.koyuluk = v; sayfa.invalidate(); ayar.edit().putInt("koyuluk", v).apply(); }));
        ScrollView s = new ScrollView(this); s.addView(l);
        AlertDialog d = new AlertDialog.Builder(this).setView(s).setPositiveButton("Tamam", null).create();
        d.show();
        d.getWindow().setDimAmount(.1f);
    }
    private void renkleriBoya(List<View> l) {
        for (View v : l) {
            GradientDrawable g = new GradientDrawable(); g.setShape(GradientDrawable.OVAL); g.setColor((int) v.getTag());
            boolean s = (int) v.getTag() == sayfa.renk;
            g.setStroke(dp(this, s ? 5 : 0), 0xFFD9A93A); v.setBackground(g); v.setSelected(s);
        }
    }
    private TextView etiket(String s) { TextView t = new TextView(this); t.setText(s); t.setTextSize(15); t.setTextColor(0xFF2B2A26); return t; }
    private interface Deger { void ver(int v); }
    private SeekBar cubuk(int en, int cok, int simdi, Deger d) {
        SeekBar s = new SeekBar(this); s.setMax(cok - en); s.setProgress(simdi - en);
        s.setPadding(dp(this, 16), dp(this, 14), dp(this, 16), dp(this, 18));
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar b, int v, boolean u) { if (u) d.ver(v + en); }
            public void onStartTrackingTouch(SeekBar b) {} public void onStopTrackingTouch(SeekBar b) {}
        });
        return s;
    }

    @android.annotation.TargetApi(29)
    private void disaAktar() {
        final List<Cizgi> l = sayfa.cizgiler();
        if (l.isEmpty()) { soyle("Bu sayfada henüz yazı yok"); return; }
        final String ad = (bolum.yerlesik ? "ihlas_" : "") + Depo.anahtar(bolum, hat, no) + ".png";
        IS.execute(() -> {
            String sonuc;
            ContentResolver cr = getContentResolver(); Uri u = null;
            try {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, ad); v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/HattiNur");
                u = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                Bitmap b = SayfaView.resim(l);
                try (OutputStream o = cr.openOutputStream(u)) { if (!b.compress(Bitmap.CompressFormat.PNG, 100, o)) throw new IOException(); }
                b.recycle();
                sonuc = "Galeriye kaydedildi: Pictures/HattiNur";
            } catch (Exception e) { if (u != null) cr.delete(u, null, null); sonuc = "Resim kaydedilemedi"; }
            final String s = sonuc; el.post(() -> soyle(s));
        });
    }

    @Override protected void onPause() { super.onPause(); kaydet(); }
    @Override protected void onSaveInstanceState(Bundle b) { super.onSaveInstanceState(b); b.putInt("no", no); }
}
