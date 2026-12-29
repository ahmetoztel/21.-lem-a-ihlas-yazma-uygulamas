package com.hattinur.app;

import static org.junit.Assert.*;
import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.widget.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowLooper;

/** KUL ortam değişkeni indirilmiş örnek sayfaların (bol/) bulunduğu klasördür; yoksa o testler atlanır. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w800dp-h1280dp-xhdpi")
public class KulliyatTest {
    final Context c = RuntimeEnvironment.getApplication();

    static List<Metin.Paragraf> ornek(Katalog.Bolum b) throws IOException {
        Assume.assumeNotNull(System.getenv("KUL"));
        int[] i = {0};
        return Metin.topla(b, null, adres -> {
            File f = new File(System.getenv("KUL"), "bol/" + b.kitap + "__" + b.kod + "__" + i[0]++ + ".html");
            return new String(Files.readAllBytes(f.toPath()), "UTF-8");
        });
    }
    Katalog.Bolum bolum(String id) { Katalog.Bolum b = Katalog.bolum(c, id); assertEquals(id, b.id()); return b; }

    @Test public void katalog() {
        List<Katalog.Kitap> k = Katalog.kitaplar(c); int n = 0; Set<String> id = new HashSet<>();
        for (Katalog.Kitap x : k) for (Katalog.Bolum b : x.bolumler) {
            n++; assertTrue(id.add(b.id())); assertFalse(b.ad.isEmpty());
            assertTrue(b.id(), (Depo.anahtar(b, 1, 999) + ".bin.new").getBytes().length <= 255);
        }
        assertEquals(24, k.size()); assertEquals(1733, n);
        assertEquals("rika_03", Depo.anahtar(Katalog.ihlas, 1, 3));   // ilk sürümün yazıları açılır
    }

    @Test public void ayristirma() {
        String h = "<p dir=\"rtl\" class=\"paragraf paragraf-osmanlica hizalama-iki-yana\" data-paragraf-id=\"1\" data-sayfa=\"5\" data-sira=\"1\"><span class=\"kelime-grup X\">بر &amp; ایكی</span>"
            + " <span class=\"kelime-grup Arabi\"><span class=\"kelime-grup kelime-mehaz-parca\" data-kelime-tur=\"2\">بِسْمِ</span> <span class=\"y\" data-kelime-tur=\"2\">اللّٰهِ</span></span> و</p>"
            + "<p dir=\"rtl\" class=\"paragraf paragraf-osmanlica hizalama-iki-yana\" data-paragraf-id=\"2\" data-sayfa=\"6\"><span class=\"k\">اوچ.</span></p>"
            + "<p dir=\"rtl\" class=\"paragraf paragraf-osmanlica hizalama-ortali\" data-paragraf-id=\"3\" data-sayfa=\"6\"><span class=\"k\">دورت</span></p>";
        List<Metin.Paragraf> l = Metin.birlestir(Metin.ayristir(h));
        assertEquals("yarım paragraf birleşir", 2, l.size());
        assertEquals("بر & ایكی \uE001بِسْمِ\uE002 \uE001اللّٰهِ\uE002 و اوچ.", l.get(0).s); assertEquals('O', l.get(1).tur);
        assertEquals(163, Metin.sonraki("href=\"/oku/iframe/a/c?sayfa=170\" href=\"/oku/iframe/a/b?sayfa=147\" href=\"/oku/iframe/a/b?sayfa=163\"", "a/b", 162));
    }

    /** Kaynaktaki her harf, sırasıyla sayfalarda bulunur; hiçbir kelime sayfadan taşmaz. */
    @Test public void dizgiHarfKaybetmez() throws Exception {
        for (String id : new String[]{"lemalar__yirminci-lem-a", "sozler__birinci-soz", "emirdag-lahikasi-1__mektup-1", "emirdag-lahikasi-4__mektup-718", "muhakemat__dorduncu-bela", "muhakemat__ikinci-maksad", "lahikaya-parlak-bir-zeyl__", "barla-lahikasi__yirmi-yedinci-mektubun-mukaddimesi"}) {
            Katalog.Bolum b = bolum(id); List<Metin.Paragraf> m = ornek(b);
            StringBuilder k = new StringBuilder(), d = new StringBuilder(); for (Metin.Paragraf p : m) k.append(p.s);
            for (boolean n : new boolean[]{false, true}) {
                List<Dizgi.Sayfa> s = Dizgi.diz(c, m, n); d.setLength(0); int kel = 0;
                for (Dizgi.Sayfa x : s) for (Dizgi.Kelime w : x.kelimeler) {
                    d.append(w.s); kel++;
                    assertTrue(id + " " + w.s + " " + w.x, w.x >= Dizgi.KENAR - 1 && w.x + w.gen <= Depo.GEN - Dizgi.KENAR + 1 && w.y < Depo.YUK - Dizgi.ALT);
                }
                assertEquals(id, k.toString().replace('\u06EA', '\u0656').replaceAll("[^\\p{L}\\p{M}\\p{Nd}]", ""), d.toString().replaceAll("[^\\p{L}\\p{M}\\p{Nd}]", ""));
                System.out.println(id + " nesih=" + n + " paragraf=" + m.size() + " kelime=" + kel + " sayfa=" + s.size());
                if (id.contains("yirminci") || id.contains("mektup-1") || id.contains("parlak")) for (int i = 0; i < Math.min(3, s.size()); i++) kaydet(Dizgi.resim(c, s.get(i), 2), id + "_" + n + "_" + (i + 1));
            }
        }
    }
    /** Yalnız CANLI=1 iken: gerçek siteden bir bölüm indirir. */
    @Test public void canliIndirme() throws Exception {
        Assume.assumeNotNull(System.getenv("CANLI"));
        Katalog.Bolum b = bolum("lemalar__yirminci-lem-a"); List<Integer> s = new ArrayList<>();
        Metin.indir(c, b, s::add); List<Metin.Paragraf> l = Metin.oku(c, b), o = ornek(b);
        System.out.println("canlı sayfalar=" + s + " paragraf=" + l.size());
        assertEquals(o.size(), l.size()); for (int i = 0; i < o.size(); i++) assertEquals(o.get(i).s, l.get(i).s);
    }
    static void kaydet(Bitmap a, String ad) throws IOException {
        Bitmap b = Bitmap.createBitmap(a.getWidth(), a.getHeight(), Bitmap.Config.ARGB_8888); Canvas v = new Canvas(b); v.drawColor(-1); v.drawBitmap(a, 0, 0, new Paint());
        new File("build/ekran").mkdirs(); try (OutputStream o = new FileOutputStream("build/ekran/" + ad + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 90, o); }
    }

    @Test public void ekranlar_ve_kayit() throws Exception {
        Katalog.Bolum b = bolum("lemalar__yirminci-lem-a"); assertFalse(Metin.var(c, b));
        Metin.yaz(c, b, ornek(b)); assertTrue(Metin.var(c, b));
        Depo.ayar(c).edit().putBoolean("kalemGoruldu", true).putBoolean("parmak", false).commit();
        YazActivity a = Robolectric.buildActivity(YazActivity.class, new Intent().putExtra("bolum", b.id()).putExtra("hat", 1).putExtra("no", 2)).setup().get();
        YazTest.cek(a.sayfa, YazTest.KALEM, 300, 900, 900, 950); YazTest.bekle();
        assertEquals(1, Depo.oku(c, b, 1, 2).size()); assertEquals("İhlas etkilenmez", 0, Depo.oku(c, Katalog.ihlas, 1, 2).size());
        YazTest.goruntu(a, "k_yaz");
        BolumActivity s = Robolectric.buildActivity(BolumActivity.class, new Intent().putExtra("bolum", b.id())).setup().get(); YazTest.hazir(); YazTest.goruntu(s, "k_bolum");
        MainActivity m = Robolectric.buildActivity(MainActivity.class).setup().get(); ShadowLooper.idleMainLooper(); YazTest.goruntu(m, "k_ana");
        KitapActivity k = Robolectric.buildActivity(KitapActivity.class, new Intent().putExtra("kitap", "lemalar")).setup().get(); ShadowLooper.idleMainLooper(); YazTest.goruntu(k, "k_kitap");
        k.suz("IHLAS"); ListView l = liste(k.getWindow().getDecorView()); System.out.println("arama ihlas=" + l.getCount()); assertTrue(l.getCount() >= 1 && l.getCount() < 6);
    }
    /** Mağaza için telefon ekran görüntüleri. */
    @Test @Config(sdk = 34, qualifiers = "w411dp-h822dp-420dpi") public void telefonEkranlari() throws Exception {
        Depo.ayar(c).edit().putBoolean("kalemGoruldu", true).putBoolean("parmak", false).commit();
        Activity i = Robolectric.buildActivity(YazActivity.class, new Intent().putExtra("hat", 0).putExtra("no", 1)).setup().get();
        Depo.kaydet(i, Katalog.ihlas, 0, 1, YazTest.ort(i, 0, 1, .4f)); Depo.kaydet(i, Katalog.ihlas, 1, 2, YazTest.ort(i, 1, 2, .3f));
        for (int h = 0; h < 2; h++) YazTest.goruntu(Robolectric.buildActivity(YazActivity.class, new Intent().putExtra("hat", h).putExtra("no", h + 1)).setup().get(), "t_yaz" + h);
        MainActivity m = Robolectric.buildActivity(MainActivity.class).setup().get(); ShadowLooper.idleMainLooper(); YazTest.goruntu(m, "t_ana");
        KitapActivity k = Robolectric.buildActivity(KitapActivity.class, new Intent().putExtra("kitap", "sozler")).setup().get(); ShadowLooper.idleMainLooper(); YazTest.goruntu(k, "t_kitap");
        BolumActivity b = Robolectric.buildActivity(BolumActivity.class, new Intent()).setup().get(); YazTest.hazir(); YazTest.goruntu(b, "t_bolum");
    }
    static ListView liste(android.view.View v) {
        if (v instanceof ListView) return (ListView) v;
        if (v instanceof android.view.ViewGroup) for (int i = 0; i < ((android.view.ViewGroup) v).getChildCount(); i++) { ListView l = liste(((android.view.ViewGroup) v).getChildAt(i)); if (l != null) return l; }
        return null;
    }
}
