package com.hattinur.app;

import android.content.Context;
import android.graphics.*;
import android.util.LruCache;
import java.io.IOException;
import java.util.*;

/**
 * Bölüm metnini alıştırma sayfalarına dizer. Ölçüler İhlas Risalesi'nin iri sayfalarıyla aynıdır.
 * Yazılan çizgiler bu düzene göre saklandığı için ölçüler değişirse eski yazılar kayar: değiştirmeyin.
 */
final class Dizgi {
    static final float KENAR = 70, UST = 95, ALT = 95, BOY = 62, SATIR = 127.1f;

    static final class Kelime {
        String s; float x, y, boy, gen; boolean nesih;
    }
    static final class Sayfa { final List<Kelime> kelimeler = new ArrayList<>(); final List<Float> cizgi = new ArrayList<>(); }
    private static final class Satir { List<Kelime> k = new ArrayList<>(); float boy, yuk; char tur; boolean son, ilk, baslik; }

    private static Typeface nesih, rika;
    private static final LruCache<String, List<Sayfa>> BELLEK = new LruCache<>(4);

    static synchronized Typeface yazi(Context c, boolean n) {
        if (nesih == null) {
            nesih = Typeface.createFromAsset(c.getAssets(), "Amiri-Regular.ttf");
            rika = Typeface.createFromAsset(c.getAssets(), "ArefRuqaa-Regular.ttf");
        }
        return n ? nesih : rika;
    }
    private static Paint boya() {
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG | Paint.LINEAR_TEXT_FLAG);
        p.setHinting(Paint.HINTING_OFF); p.setColor(Color.BLACK);
        return p;
    }

    static synchronized List<Sayfa> sayfalar(Context c, Katalog.Bolum b, boolean nesihMi) throws IOException {
        String a = b.id() + nesihMi;
        List<Sayfa> l = BELLEK.get(a);
        if (l == null) { l = diz(c, Metin.oku(c, b), nesihMi); BELLEK.put(a, l); }
        return l;
    }

    static List<Sayfa> diz(Context c, List<Metin.Paragraf> metin, boolean nesihMi) {
        Paint p = boya(); List<Satir> satirlar = new ArrayList<>();
        boolean basta = true;
        for (Metin.Paragraf x : metin) {
            if (x.tur == 'Y') basta = false;
            boolean baslik = basta && x.tur == 'O' && x.s.indexOf(Metin.ARAP) < 0 && x.s.length() < 60;
            float boy = x.tur == 'H' ? 54 : baslik ? 80 : BOY;
            satirla(c, p, kelimeler(c, p, x.s, boy, nesihMi), x.tur, boy, baslik, satirlar);
        }
        List<Sayfa> r = new ArrayList<>(); int i = 0;
        while (i < satirlar.size()) {
            int j = i; float h = 0;
            while (j < satirlar.size() && h + satirlar.get(j).yuk <= Depo.YUK - UST - ALT) h += satirlar.get(j++).yuk;
            // Başlık sayfanın dibinde, metninden ayrı kalmasın
            if (j < satirlar.size()) { int k = j; while (k > i + 1 && satirlar.get(k - 1).tur == 'O' && satirlar.get(j).tur != 'O') k--; if (j - k <= 4) j = k; }
            Sayfa s = new Sayfa(); float y = UST;
            for (; i < j; i++) { yerlestir(satirlar.get(i), y, s); y += satirlar.get(i).yuk; }
            r.add(s);
        }
        return r;
    }

    private static List<Kelime> kelimeler(Context c, Paint p, String s, float boy, boolean nesihMi) {
        s = s.replace("〛٭", "〛 ٭").replaceAll("([\uE002〛])(?=\\p{L})", "$1 ").replaceAll("(?<=\\p{L})(?=[〚])", " ")
             .replaceAll("(?<=[^ \uE003])(\uE003)", " $1").replaceAll("〚[ \uE001]+", "〚\uE001").replaceAll(" +(?=[〛\\])،.؟!؛:])", "").replaceAll("(?<=[\\[(]) +", "")
             .replace('〚', '\uFD3F').replace('〛', '\uFD3E').replace('٭', '\u06DE').replace('❝', '«').replace('❞', '»').replaceAll("« +", "«").replaceAll(" +»", "»")
             .replace('\u06EA', '\u0656');          // kaynakta çeker yerine geçen işaret, Amiri'de baklava çıkar
        List<Kelime> l = new ArrayList<>(); boolean arap = false, kucuk = false;
        for (String w : s.split(" ")) {
            StringBuilder t = new StringBuilder(); boolean a = arap, k = kucuk;
            for (char ch : w.toCharArray()) switch (ch) {
                case Metin.ARAP: arap = a = true; break;
                case Metin.ARAP_SON: arap = false; break;
                case Metin.KUCUK: kucuk = k = true; break;
                case Metin.KUCUK_SON: kucuk = false; break;
                default: t.append(ch);
            }
            if (t.length() == 0) continue;
            Kelime x = new Kelime(); x.boy = k ? boy * .7f : boy;
            x.nesih = nesihMi || a || !var(c, p, t);
            x.s = "\u200F" + t;                                  // sağdan sola; rakamlar doğru sırada kalır
            l.add(x);
        }
        return l;
    }
    private static final Map<Character, Boolean> VAR = new HashMap<>();
    private static boolean var(Context c, Paint p, CharSequence s) {
        p.setTypeface(yazi(c, false));
        for (int i = 0; i < s.length(); i++) {
            char h = s.charAt(i); Boolean v = VAR.get(h);
            // hasGlyph sistem yazı tiplerine de bakar; eksikler elle bilinen işaretlerdir
            if (v == null) VAR.put(h, v = "\u06EA\u0610\u0611\u0612\u0613\u066D\u06DE\u0608\uFD3E\uFD3F".indexOf(h) < 0 && p.hasGlyph(String.valueOf(h)));
            if (!v) return false;
        }
        return true;
    }

    private static void olc(Context c, Paint p, Kelime k) {
        p.setTypeface(yazi(c, k.nesih)); p.setTextSize(k.boy); k.gen = p.measureText(k.s);
        float en = Depo.GEN - 2 * KENAR;
        if (k.gen > en) { k.boy *= en / k.gen * .99f; olc(c, p, k); }
    }
    private static void satirla(Context c, Paint p, List<Kelime> l, char tur, float boy, boolean baslik, List<Satir> r) {
        float en = Depo.GEN - 2 * KENAR, bosluk = boy * .25f, w = 0; Satir s = null;
        for (Kelime k : l) {
            olc(c, p, k);
            if (s == null || w + bosluk + k.gen > en) {
                boolean ilk = s == null;
                s = new Satir(); s.tur = tur; s.boy = boy; s.yuk = boy * SATIR / BOY; s.ilk = ilk; s.baslik = baslik; r.add(s); w = -bosluk;
            }
            s.k.add(k); w += bosluk + k.gen;
        }
        if (s != null) s.son = true;
    }
    private static void yerlestir(Satir s, float y, Sayfa r) {
        float en = Depo.GEN - 2 * KENAR, top = 0, bosluk = s.boy * .25f; int n = s.k.size();
        for (Kelime k : s.k) top += k.gen;
        float x = Depo.GEN - KENAR;
        if (s.tur == 'O') x -= (en - top - bosluk * (n - 1)) / 2;
        else if (!s.son && s.tur != 'S' && n > 1) bosluk = (en - top) / (n - 1);
        if (s.tur == 'H' && s.ilk) r.cizgi.add(y + 4);
        for (Kelime k : s.k) { x -= k.gen; k.x = x; k.y = y + s.yuk * .62f; x -= bosluk; r.kelimeler.add(k); }
    }

    /** Sayfanın harf maskesi; ornek=1 iken görsel 2444x4192'dir (PNG sayfalarla aynı). */
    static Bitmap resim(Context c, Sayfa s, int ornek) {
        Bitmap b = Bitmap.createBitmap(Depo.GEN * 2 / ornek, Depo.YUK * 2 / ornek, Bitmap.Config.ALPHA_8);
        Canvas v = new Canvas(b); v.scale(b.getWidth() / (float) Depo.GEN, b.getHeight() / (float) Depo.YUK);
        Paint p = boya();
        for (float y : s.cizgi) v.drawRect(KENAR, y, Depo.GEN - KENAR, y + 3, p);
        for (Kelime k : s.kelimeler) { p.setTypeface(yazi(c, k.nesih)); p.setTextSize(k.boy); v.drawText(k.s, k.x, k.y, p); }
        return b;
    }
}
