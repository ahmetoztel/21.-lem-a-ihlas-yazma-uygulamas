package com.hattinur.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.AtomicFile;
import java.io.*;
import java.util.*;

/** Sayfa görselleri, yazılan çizgiler ve ilerleme kaydı. */
final class Depo {
    static final String[] HAT = {"yazma", "rika", "nesih"};
    static final String[] HAT_ADI = {"El yazması rık'a", "İri rık'a", "İri nesih"};
    static final int[] SAYFA = {9, 26, 27};
    /** Sayfa birimi: görsel pikselinin yarısı. */
    static final int GEN = 1222, YUK = 2096;

    static SharedPreferences ayar(Context c) { return c.getSharedPreferences("ayar", Context.MODE_PRIVATE); }
    /** İhlas Risalesi'nin kayıt adları ilk sürümdeki gibi kalır; eski yazılar korunur. */
    static String anahtar(Katalog.Bolum b, int hat, int no) {
        return (b.yerlesik ? "" : b.id() + "__") + HAT[hat] + "_" + String.format(Locale.ROOT, "%02d", no);
    }
    static String sonAnahtar(Katalog.Bolum b, int hat) { return b.yerlesik ? "son" + hat : "son_" + b.id() + "_" + hat; }
    /** El yazması yalnız İhlas Risalesi'nde var. */
    static int ilkHat(Katalog.Bolum b) { return b.yerlesik ? 0 : 1; }
    static int hat(Context c, Katalog.Bolum b) { return Math.max(ilkHat(b), ayar(c).getInt("hat", 0)); }
    static int yuzde(Context c, Katalog.Bolum b, int hat, int no) { return ayar(c).getInt("y_" + anahtar(b, hat, no), 0); }

    static int sayfaSayisi(Context c, Katalog.Bolum b, int hat) {
        if (b.yerlesik) return SAYFA[hat];
        try { return Dizgi.sayfalar(c, b, hat == 2).size(); } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    /** Bölümün özeti: el sürülen sayfa / toplam; hiç yazılmadıysa null. En çok yazılan hat esas alınır. */
    static String ozet(Context c, Katalog.Bolum b) {
        int en = 0, top = 0;
        for (int h = ilkHat(b); h < HAT.length; h++) {
            int n = 0, t;
            if (b.yerlesik) { t = SAYFA[h]; for (int i = 1; i <= t; i++) if (yuzde(c, b, h, i) > 0) n++; }
            else { n = ayar(c).getInt("o_" + b.id() + "_" + h, 0); t = ayar(c).getInt("t_" + b.id() + "_" + h, 0); }
            if (n > en) { en = n; top = t; }
        }
        return en == 0 ? null : en + " / " + top + " sayfa";
    }
    static void yuzdeYaz(Context c, Katalog.Bolum b, int hat, int no, int y) {
        ayar(c).edit().putInt("y_" + anahtar(b, hat, no), y).apply();
        if (b.yerlesik) return;
        int n = 0, t = sayfaSayisi(c, b, hat);
        for (int i = 1; i <= t; i++) if (yuzde(c, b, hat, i) > 0) n++;
        ayar(c).edit().putInt("o_" + b.id() + "_" + hat, n).putInt("t_" + b.id() + "_" + hat, t).apply();
    }

    static Bitmap kilavuz(Context c, Katalog.Bolum b, int hat, int no, int ornek) {
        try {
            if (!b.yerlesik) return Dizgi.resim(c, Dizgi.sayfalar(c, b, hat == 2).get(no - 1), ornek);
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inSampleSize = ornek; o.inScaled = false;
            try (InputStream in = c.getAssets().open("pages/" + anahtar(b, hat, no) + ".png")) {
                Bitmap g = BitmapFactory.decodeStream(in, null, o), a = g.extractAlpha();
                g.recycle();
                return a;
            }
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }

    private static AtomicFile dosya(Context c, Katalog.Bolum b, int hat, int sayfa) {
        return new AtomicFile(new File(c.getFilesDir(), anahtar(b, hat, sayfa) + ".bin"));
    }

    static synchronized void kaydet(Context c, Katalog.Bolum b, int hat, int sayfa, List<Cizgi> l) throws IOException {
        AtomicFile f = dosya(c, b, hat, sayfa);
        FileOutputStream os = f.startWrite();
        try {
            DataOutputStream d = new DataOutputStream(new BufferedOutputStream(os));
            d.writeInt(1); d.writeInt(l.size());
            for (Cizgi s : l) {
                d.writeBoolean(s.silgi); d.writeInt(s.renk); d.writeFloat(s.kalinlik); d.writeInt(s.n);
                for (int i = 0; i < s.n * 3; i++) d.writeFloat(s.p[i]);
            }
            d.flush();
            f.finishWrite(os);
        } catch (IOException e) { f.failWrite(os); throw e; }
    }

    static synchronized List<Cizgi> oku(Context c, Katalog.Bolum b, int hat, int sayfa) {
        List<Cizgi> l = new ArrayList<>();
        try (DataInputStream d = new DataInputStream(new BufferedInputStream(dosya(c, b, hat, sayfa).openRead()))) {
            d.readInt();
            int m = d.readInt();
            for (int k = 0; k < m; k++) {
                Cizgi s = new Cizgi(d.readBoolean(), d.readInt(), d.readFloat());
                int n = d.readInt();
                for (int i = 0; i < n; i++) s.ekle(d.readFloat(), d.readFloat(), d.readFloat());
                l.add(s);
            }
        } catch (FileNotFoundException e) { /* henüz yazılmamış sayfa */
        } catch (IOException e) { android.util.Log.e("HattiNur", "sayfa okunamadı", e); }
        return l;
    }

    /** Kılavuz harflerinin yüzde kaçının üzerinden geçildi (0-100). */
    static int ilerleme(Bitmap kucukKilavuz, List<Cizgi> l) {
        int w = kucukKilavuz.getWidth(), h = kucukKilavuz.getHeight();
        Bitmap m = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(m);
        c.scale(w / (float) GEN, h / (float) YUK);
        android.graphics.Paint p = Cizgi.boya();
        for (Cizgi s : l) s.ciz(c, p, s.silgi ? 0 : 6f, w / (float) GEN);
        Bitmap g = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        new android.graphics.Canvas(g).drawBitmap(kucukKilavuz, 0, 0, new android.graphics.Paint());
        int[] a = new int[w * h], b = new int[w * h];
        m.getPixels(a, 0, w, 0, 0, w, h); g.getPixels(b, 0, w, 0, 0, w, h);
        m.recycle(); g.recycle();
        int top = 0, dolu = 0;
        for (int i = 0; i < a.length; i++) if ((b[i] >>> 24) > 90) { top++; if ((a[i] >>> 24) > 90) dolu++; }
        if (top == 0) return 0;
        // Küçük taşma/boşluklar için pay: %95 örtme tam sayılır.
        return (int) Math.min(100, Math.floor(dolu * 100.0 / (top * 0.95)));
    }
}
