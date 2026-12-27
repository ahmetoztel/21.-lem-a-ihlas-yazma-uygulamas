package com.hattinur.app;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** Kitap ve bölüm listesi (assets/kitaplar.json). Metinler burada değil; bölüm açılınca iner. */
final class Katalog {
    static final class Kitap {
        String kod, ad, osmanlica, tur; int sayfa;
        final List<Bolum> bolumler = new ArrayList<>();
    }
    static final class Bolum {
        final String kitap, kod, ad, konu; final int ilk, son;   // ilk: kitaptaki sayfası; son > 0 ise oradan sonrası alınmaz
        final boolean yerlesik;                                  // uygulamayla gelen İhlas Risalesi
        Bolum(String kitap, String kod, String ad, String konu, int ilk, int son, boolean y) {
            this.kitap = kitap; this.kod = kod; this.ad = ad; this.konu = konu; this.ilk = ilk; this.son = son; yerlesik = y;
        }
        /** Dosya ve kayıt adı. Çok uzun kodlar dosya adı sınırına (255) sığsın diye kısaltılır. */
        String id() { return kitap + "__" + (kod.length() <= 120 ? kod : kod.substring(0, 100) + "_" + Integer.toHexString(kod.hashCode())); }
    }

    private static List<Kitap> hepsi;
    private static final Map<String, Bolum> ID = new HashMap<>();
    static Bolum ihlas;

    static synchronized List<Kitap> kitaplar(Context c) {
        if (hepsi != null) return hepsi;
        List<Kitap> l = new ArrayList<>();
        try (InputStream in = c.getAssets().open("kitaplar.json")) {
            JSONArray a = new JSONArray(new String(Metin.hepsi(in), StandardCharsets.UTF_8));
            for (int i = 0; i < a.length(); i++) {
                JSONObject o = a.getJSONObject(i); Kitap k = new Kitap();
                k.kod = o.getString("s"); k.ad = o.getString("a"); k.osmanlica = o.getString("o"); k.tur = o.getString("t"); k.sayfa = o.getInt("n");
                JSONArray b = o.getJSONArray("b");
                for (int j = 0; j < b.length(); j++) {
                    JSONObject x = b.getJSONObject(j); String s = x.getString("s");
                    boolean y = k.kod.equals("lemalar") && s.equals("yirmi-birinci-lem-a");
                    Bolum n = new Bolum(k.kod, s, x.getString("a"), x.getString("m"), x.getInt("n"), x.optInt("son"), y);
                    if (y) ihlas = n;
                    k.bolumler.add(n); ID.put(n.id(), n);
                }
                l.add(k);
            }
        } catch (IOException | JSONException e) { throw new RuntimeException(e); }
        return hepsi = l;
    }
    static Kitap kitap(Context c, String kod) { for (Kitap k : kitaplar(c)) if (k.kod.equals(kod)) return k; return null; }
    /** Bilinmeyen kimlikte İhlas Risalesi döner. */
    static Bolum bolum(Context c, String id) { kitaplar(c); Bolum b = ID.get(id); return b == null ? ihlas : b; }
}
