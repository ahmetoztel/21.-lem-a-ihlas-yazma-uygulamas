package com.hattinur.app;

import static org.junit.Assert.*;
import android.app.Activity;
import android.content.Intent;
import android.graphics.*;
import android.os.*;
import android.view.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowLooper;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w800dp-h1280dp-xhdpi")
public class YazTest {
    static final int KALEM = MotionEvent.TOOL_TYPE_STYLUS, PARMAK = MotionEvent.TOOL_TYPE_FINGER;

    static MotionEvent ol(int a, long t, int[] tip, float[]... p) {
        MotionEvent.PointerProperties[] pp = new MotionEvent.PointerProperties[p.length];
        MotionEvent.PointerCoords[] pc = new MotionEvent.PointerCoords[p.length];
        for (int i = 0; i < p.length; i++) {
            pp[i] = new MotionEvent.PointerProperties(); pp[i].id = i; pp[i].toolType = tip[i];
            pc[i] = new MotionEvent.PointerCoords(); pc[i].x = p[i][0]; pc[i].y = p[i][1]; pc[i].pressure = .5f; pc[i].size = 1;
        }
        return MotionEvent.obtain(0, t, a, p.length, pp, pc, 0, 0, 1, 1, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
    }
    static void cek(View v, int tip, float x1, float y1, float x2, float y2) {
        int[] t = {tip};
        v.dispatchTouchEvent(ol(MotionEvent.ACTION_DOWN, 0, t, new float[]{x1, y1}));
        for (int i = 1; i <= 10; i++) v.dispatchTouchEvent(ol(MotionEvent.ACTION_MOVE, i * 8, t, new float[]{x1 + (x2 - x1) * i / 10, y1 + (y2 - y1) * i / 10}));
        v.dispatchTouchEvent(ol(MotionEvent.ACTION_UP, 90, t, new float[]{x2, y2}));
    }
    ActivityController<YazActivity> ac(int hat, int no) {
        return Robolectric.buildActivity(YazActivity.class, new Intent().putExtra("hat", hat).putExtra("no", no)).setup();
    }
    static Katalog.Bolum ihlas(Activity a) { Katalog.kitaplar(a); return Katalog.ihlas; }
    static void bekle() throws Exception {
        ShadowLooper.idleMainLooper(1, TimeUnit.SECONDS);
        YazActivity.IS.submit(() -> {}).get();
        ShadowLooper.idleMainLooper();
    }
    static void hazir() throws Exception { for (int i = 0; i < 3; i++) { BolumActivity.AG.submit(() -> {}).get(); ShadowLooper.idleMainLooper(); Thread.sleep(900); } }
    static Bitmap goruntu(Activity a, String ad) throws Exception {
        View v = a.getWindow().getDecorView();
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        new File("build/ekran").mkdirs();
        try (OutputStream o = new FileOutputStream("build/ekran/" + ad + ".png")) { b.compress(Bitmap.CompressFormat.PNG, 90, o); }
        return b;
    }
    /** Kılavuz harflerini satır satır örten çizgiler (üst kısım kadarı). */
    static List<Cizgi> ort(Activity a, int hat, int no, float pay) {
        Bitmap k = Depo.kilavuz(a, ihlas(a), hat, no, 2); int w = k.getWidth(), h = k.getHeight();
        Bitmap g = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); new Canvas(g).drawBitmap(k, 0, 0, new Paint());
        int[] s = new int[w]; List<Cizgi> l = new ArrayList<>(); float o = Depo.GEN / (float) w;
        for (int y = 0; y < h * pay; y += 3) {
            g.getPixels(s, 0, w, 0, y, w, 1); int b = -1;
            for (int x = 0; x <= w; x++) {
                boolean d = x < w && (s[x] >>> 24) > 110;
                if (d && b < 0) b = x;
                if (!d && b >= 0) { Cizgi c = new Cizgi(false, 0xFF1A1A1A, 4); c.ekle(b * o, y * o, 1); if (x - 1 > b) c.ekle((x - 1) * o, y * o, 1); l.add(c); b = -1; }
            }
        }
        return l;
    }

    @Test public void kalemYazar_parmakKaydirir_geriAl_kayit() throws Exception {
        ActivityController<YazActivity> c = ac(0, 1); YazActivity a = c.get(); SayfaView v = a.sayfa;
        assertTrue(v.getWidth() == 1600 && v.getHeight() > 1500);
        cek(v, PARMAK, 300, 900, 500, 950);
        assertEquals("kalemsiz tablette parmak yazar", 1, v.cizgiler().size());
        cek(v, KALEM, 700, 900, 900, 950);
        assertEquals(2, v.cizgiler().size());
        cek(v, PARMAK, 300, 1200, 500, 900);
        assertEquals("kalem görülünce parmak yazmaz", 2, v.cizgiler().size());
        assertFalse(v.parmakYazar);
        v.geriAl(); assertEquals(1, v.cizgiler().size());
        v.yinele(); assertEquals(2, v.cizgiler().size());
        v.temizle(); assertEquals(0, v.cizgiler().size());
        v.geriAl(); assertEquals("temizleme geri alınır", 2, v.cizgiler().size());
        bekle();
        a.findViewById(android.R.id.content); c.pause(); bekle();
        assertEquals(2, ac(0, 1).get().sayfa.cizgiler().size());
        assertEquals(0, ac(0, 2).get().sayfa.cizgiler().size());
    }

    @Test public void avucIciYokSayilir_ikiParmakYakinlastirir() {
        YazActivity a = ac(0, 1).get(); SayfaView v = a.sayfa; int[] kp = {KALEM, PARMAK}, pk = {PARMAK, KALEM}, pp = {PARMAK, PARMAK};
        int p1 = MotionEvent.ACTION_POINTER_DOWN | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT), u1 = MotionEvent.ACTION_POINTER_UP | (1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT);
        // kalem yazarken avuç değer
        v.dispatchTouchEvent(ol(0, 0, kp, new float[]{500, 500}));
        v.dispatchTouchEvent(ol(p1, 5, kp, new float[]{520, 500}, new float[]{900, 1200}));
        v.dispatchTouchEvent(ol(2, 9, kp, new float[]{560, 500}, new float[]{910, 1210}));
        v.dispatchTouchEvent(ol(u1, 12, kp, new float[]{580, 500}, new float[]{910, 1210}));
        v.dispatchTouchEvent(ol(2, 14, kp, new float[]{620, 500}));
        v.dispatchTouchEvent(ol(1, 16, kp, new float[]{620, 500}));
        assertEquals(1, v.cizgiler().size());
        Cizgi s = v.cizgiler().get(0);
        assertTrue("çizgi avuca sıçramaz", s.kutu.height() < 2 && s.kutu.width() > 70);
        // önce avuç, sonra kalem
        v.dispatchTouchEvent(ol(0, 0, pk, new float[]{900, 1200}));
        v.dispatchTouchEvent(ol(p1, 5, pk, new float[]{900, 1200}, new float[]{300, 300}));
        v.dispatchTouchEvent(ol(2, 9, pk, new float[]{905, 1200}, new float[]{360, 300}));
        v.dispatchTouchEvent(ol(u1, 12, pk, new float[]{905, 1200}, new float[]{360, 300}));
        v.dispatchTouchEvent(ol(2, 14, pk, new float[]{700, 900}));
        v.dispatchTouchEvent(ol(1, 16, pk, new float[]{700, 900}));
        assertEquals(2, v.cizgiler().size());
        assertTrue(v.cizgiler().get(1).kutu.height() < 2);
        // iki parmak
        assertFalse(v.yakin());
        v.dispatchTouchEvent(ol(0, 0, pp, new float[]{700, 800}));
        v.dispatchTouchEvent(ol(p1, 5, pp, new float[]{700, 800}, new float[]{900, 800}));
        v.dispatchTouchEvent(ol(2, 9, pp, new float[]{500, 800}, new float[]{1100, 800}));
        v.dispatchTouchEvent(ol(u1, 12, pp, new float[]{500, 800}, new float[]{1100, 800}));
        v.dispatchTouchEvent(ol(1, 14, pp, new float[]{500, 800}));
        assertTrue(v.yakin()); assertEquals(2, v.cizgiler().size());
    }

    @Test public void silgi_yazilaniSiler() throws Exception {
        YazActivity a = ac(1, 2).get(); SayfaView v = a.sayfa; v.kilavuzAcik = false; v.kalinlik = 10;
        cek(v, KALEM, 200, 1000, 1200, 1000);
        Bitmap b = SayfaView.resim(v.cizgiler()); float o = 2 * Depo.GEN / 1600f;
        assertTrue("çizgi koyu", Color.red(b.getPixel((int) (700 * o), (int) (1000 * o))) < 60);
        v.silgi = true; cek(v, KALEM, 700, 900, 700, 1100);
        b = SayfaView.resim(v.cizgiler());
        assertTrue("silinen yer kâğıt", Color.red(b.getPixel((int) (700 * o), (int) (1000 * o))) > 240);
        assertTrue("yanı durur", Color.red(b.getPixel((int) (400 * o), (int) (1000 * o))) < 60);
        bekle();
    }

    @Test public void ilerleme_ve_ekranlar() throws Exception {
        Activity a = ac(0, 1).get();
        Bitmap k = Depo.kilavuz(a, ihlas(a), 0, 1, 8);
        assertEquals(0, Depo.ilerleme(k, new ArrayList<>()));
        List<Cizgi> yari = ort(a, 0, 1, .505f);
        int y = Depo.ilerleme(k, yari); assertTrue("yarım: " + y, y > 30 && y < 70);
        long t = System.nanoTime(); int tam = Depo.ilerleme(k, ort(a, 0, 1, 1)); System.out.println("tam=" + tam + " yari=" + y + " ms=" + (System.nanoTime() - t) / 1000000);
        assertEquals(100, tam);
        Depo.kaydet(a, ihlas(a), 0, 1, yari); Depo.kaydet(a, ihlas(a), 2, 4, ort(a, 2, 4, .4f)); Depo.kaydet(a, ihlas(a), 1, 2, ort(a, 1, 2, .4f));
        Depo.ayar(a).edit().putInt("y_yazma_01", y).putInt("y_yazma_02", 100).putInt("y_nesih_04", 38).putBoolean("kalemGoruldu", true).putBoolean("parmak", false).commit();
        goruntu(ac(0, 1).get(), "yaz_rika"); goruntu(ac(2, 4).get(), "yaz_nesih"); goruntu(ac(1, 2).get(), "yaz_iririka");
        YazActivity z = ac(0, 1).get(); z.sayfa.yakinlastir(); goruntu(z, "yaz_yakin");
        ActivityController<BolumActivity> m = Robolectric.buildActivity(BolumActivity.class, new Intent()).setup();
        hazir(); ShadowLooper.idleMainLooper(); goruntu(m.get(), "ana");
    }

    @Test @Config(sdk = 34, qualifiers = "w1280dp-h800dp-land-xhdpi") public void yatay() throws Exception {
        goruntu(ac(0, 3).get(), "yaz_yatay");
        ActivityController<BolumActivity> m = Robolectric.buildActivity(BolumActivity.class, new Intent()).setup();
        hazir(); ShadowLooper.idleMainLooper(); goruntu(m.get(), "ana_yatay");
    }

    @Test public void butunSayfalarAcilir() {
        Activity a = ac(0, 1).get();
        for (int h = 0; h < Depo.HAT.length; h++) for (int n = 1; n <= Depo.SAYFA[h]; n++) {
            Bitmap k = Depo.kilavuz(a, ihlas(a), h, n, 8);
            assertEquals(Depo.anahtar(ihlas(a), h, n), Depo.GEN / (float) Depo.YUK, k.getWidth() / (float) k.getHeight(), .005f);
        }
    }
}
