package com.hattinur.app;

import android.content.Context;
import android.graphics.*;
import android.view.*;
import java.util.*;

/** Gri kılavuz üzerine kalemle yazılan sayfa. Kalem yazar; parmak kaydırır/yakınlaştırır. */
final class SayfaView extends View {
    interface Dinleyici { void degisti(); void kalemGoruldu(); }

    Dinleyici dinleyici;
    boolean parmakYazar = true, kilavuzAcik = true, silgi;
    int renk = 0xFF1A1A1A, koyuluk = 32;      // koyuluk: kılavuz grisi, yüzde
    float kalinlik = 5;

    private Bitmap kilavuz, katman;
    private Canvas katmanC;
    private List<Cizgi> cizgiler = new ArrayList<>();
    private final ArrayDeque<List<Cizgi>> geri = new ArrayDeque<>(), ileri = new ArrayDeque<>();
    private Cizgi aktif;
    private int aktifId = -1;
    private float olcek = 1, tx, ty, basinc;
    private float kOlcek, kTx, kTy;            // katmanın çizildiği andaki görünüm
    private boolean hareket;
    private float sonX, sonY, sonAra; private int sonSayi;
    private final Paint kagit = new Paint(), bmp = new Paint(Paint.FILTER_BITMAP_FLAG), kalem = Cizgi.boya(), im = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Matrix m = new Matrix();

    SayfaView(Context c) {
        super(c);
        kagit.setColor(0xFFFDFAF2);
        im.setStyle(Paint.Style.STROKE); im.setColor(0xFF8A8578); im.setStrokeWidth(2);
    }

    void sayfaAc(Bitmap k, List<Cizgi> l) {
        kilavuz = k; k.setHasMipMap(true);
        cizgiler = l; geri.clear(); ileri.clear(); aktif = null; aktifId = -1;
        sigdir();
    }

    List<Cizgi> cizgiler() { return new ArrayList<>(cizgiler); }
    boolean geriVar() { return !geri.isEmpty(); }
    boolean ileriVar() { return !ileri.isEmpty(); }
    float enSigan() { return getWidth() / (float) Depo.GEN; }
    boolean yakin() { return olcek > enSigan() * 1.05f; }

    void sigdir() { if (getWidth() == 0) return; olcek = enSigan(); tx = 0; ty = 0; sinirla(); yenile(); }

    /** Sağ üstten (yazının başladığı yerden) iki kat yakınlaştırır. */
    void yakinlastir() { float o = olcek, cy = -ty / o; olcek = enSigan() * 2; tx = getWidth() - Depo.GEN * olcek; ty = -cy * olcek; sinirla(); yenile(); }

    private void sinirla() {
        float mn = Math.min(enSigan(), getHeight() / (float) Depo.YUK);
        olcek = Math.max(mn, Math.min(enSigan() * 6, olcek));
        float w = Depo.GEN * olcek, h = Depo.YUK * olcek;
        tx = w <= getWidth() ? (getWidth() - w) / 2 : Math.max(getWidth() - w, Math.min(0, tx));
        ty = h <= getHeight() ? (getHeight() - h) / 2 : Math.max(getHeight() - h, Math.min(0, ty));
    }

    private void kaydet() { geri.push(new ArrayList<>(cizgiler)); if (geri.size() > 60) geri.removeLast(); ileri.clear(); }
    void geriAl() { gec(geri, ileri); }
    void yinele() { gec(ileri, geri); }
    private void gec(ArrayDeque<List<Cizgi>> al, ArrayDeque<List<Cizgi>> ver) {
        if (al.isEmpty()) return;
        iptal(); ver.push(cizgiler); cizgiler = al.pop(); yenile(); haber();
    }
    void temizle() { if (cizgiler.isEmpty()) return; iptal(); kaydet(); cizgiler = new ArrayList<>(); yenile(); haber(); }
    private void haber() { if (dinleyici != null) dinleyici.degisti(); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        katman = Bitmap.createBitmap(Math.max(1, w), Math.max(1, h), Bitmap.Config.ARGB_8888);
        katmanC = new Canvas(katman);
        float oran = ow == 0 ? 1 : olcek / (ow / (float) Depo.GEN), ust = ow == 0 ? 0 : -ty / olcek;
        olcek = enSigan() * oran; ty = -ust * olcek;
        sinirla(); yenile();
    }

    /** Mürekkep katmanını geçerli görünüme göre baştan çizer. */
    private void yenile() {
        if (katman == null) return;
        katman.eraseColor(0);
        kOlcek = olcek; kTx = tx; kTy = ty;
        RectF gor = new RectF(-tx / olcek, -ty / olcek, (getWidth() - tx) / olcek, (getHeight() - ty) / olcek);
        gor.inset(-60, -60);
        katmanC.save(); katmanC.translate(tx, ty); katmanC.scale(olcek, olcek);
        for (Cizgi s : cizgiler) if (RectF.intersects(gor, genis(s.kutu))) s.ciz(katmanC, kalem, 0, olcek);
        katmanC.restore();
        invalidate();
    }
    private final RectF gecici = new RectF();
    private RectF genis(RectF r) { gecici.set(r); gecici.inset(-1, -1); return gecici; }

    @Override protected void onDraw(Canvas c) {
        if (kilavuz == null) return;
        c.save(); c.translate(tx, ty); c.scale(olcek, olcek);
        c.drawRect(0, 0, Depo.GEN, Depo.YUK, kagit);
        if (kilavuzAcik) {
            bmp.setColor(Color.argb(255 * koyuluk / 100, 0, 0, 0));
            m.setScale(Depo.GEN / (float) kilavuz.getWidth(), Depo.YUK / (float) kilavuz.getHeight());
            c.drawBitmap(kilavuz, m, bmp);
            bmp.setColor(Color.BLACK);
        }
        c.restore();
        float o = olcek / kOlcek;
        m.setScale(o, o); m.postTranslate(tx - kTx * o, ty - kTy * o);
        c.drawBitmap(katman, m, bmp);
        if (aktif != null && aktif.n > 0) {
            c.save(); c.translate(tx, ty); c.scale(olcek, olcek);
            if (aktif.silgi) {
                int k = (aktif.n - 1) * 3; im.setStrokeWidth(2 / olcek);
                c.drawCircle(aktif.p[k], aktif.p[k + 1], aktif.kalinlik / 2, im);
            } else aktif.cizSon(c, kalem);
            c.restore();
        }
    }

    private static boolean kalemMi(MotionEvent e, int i) {
        int t = e.getToolType(i);
        return t == MotionEvent.TOOL_TYPE_STYLUS || t == MotionEvent.TOOL_TYPE_ERASER;
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        int a = e.getActionMasked(), i = e.getActionIndex();
        switch (a) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN:
                if (a == MotionEvent.ACTION_DOWN) { hareketBitir(); }
                boolean k = kalemMi(e, i);
                if (k) {                                  // kalem her zaman önceliklidir (avuç içi yok sayılır)
                    if (dinleyici != null) dinleyici.kalemGoruldu();
                    hareketBitir(); iptal(); basla(e, i);
                } else if (aktif != null && kalemMiAktif) { /* kalem yazarken avuç/parmak: yok say */
                } else if (parmakYazar && e.getPointerCount() == 1) basla(e, i);
                else { iptal(); hareketBasla(e, -1); }
                return true;
            case MotionEvent.ACTION_MOVE:
                if (aktif != null) { surdur(e); return true; }
                if (hareket) kaydir(e);
                return true;
            case MotionEvent.ACTION_POINTER_UP:
                if (aktif != null && e.getPointerId(i) == aktifId) bitir();
                else if (hareket) hareketBasla(e, i);
                return true;
            case MotionEvent.ACTION_UP:
                if (aktif != null) bitir();
                hareketBitir();
                performClick();
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (aktif != null && kalemMiAktif) bitir(); else iptal();
                hareketBitir();
                return true;
        }
        return super.onTouchEvent(e);
    }
    @Override public boolean performClick() { return super.performClick(); }

    private boolean kalemMiAktif;

    private void basla(MotionEvent e, int i) {
        kalemMiAktif = kalemMi(e, i);
        boolean sil = silgi || e.getToolType(i) == MotionEvent.TOOL_TYPE_ERASER
                || (kalemMiAktif && (e.getButtonState() & (MotionEvent.BUTTON_STYLUS_PRIMARY | MotionEvent.BUTTON_SECONDARY)) != 0);
        aktif = new Cizgi(sil, renk, sil ? Math.max(28, kalinlik * 4) : kalinlik);
        aktifId = e.getPointerId(i);
        basinc = -1;
        requestUnbufferedDispatch(e);                     // en düşük gecikme
        nokta(e.getX(i), e.getY(i), e.getPressure(i), true);
        invalidate();
    }

    private void surdur(MotionEvent e) {
        int i = e.findPointerIndex(aktifId);
        if (i < 0) return;
        for (int h = 0; h < e.getHistorySize(); h++) nokta(e.getHistoricalX(i, h), e.getHistoricalY(i, h), e.getHistoricalPressure(i, h), false);
        nokta(e.getX(i), e.getY(i), e.getPressure(i), false);
        invalidate();
    }

    private void nokta(float vx, float vy, float b, boolean ilk) {
        float x = (vx - tx) / olcek, y = (vy - ty) / olcek;
        if (!ilk) {
            int k = (aktif.n - 1) * 3;
            if (Math.hypot(x - aktif.p[k], y - aktif.p[k + 1]) < 0.8f) return;
        }
        float w = 1;
        if (!aktif.silgi && kalemMiAktif) {
            float hedef = 0.55f + 0.9f * Math.max(0, Math.min(1, b));
            basinc = basinc < 0 ? hedef : basinc * 0.7f + hedef * 0.3f;
            w = basinc;
        }
        aktif.ekle(x, y, w);
        katmanC.save(); katmanC.translate(tx, ty); katmanC.scale(olcek, olcek);
        if (aktif.n > 1) aktif.cizParca(katmanC, kalem, aktif.n - 1, olcek);
        else if (aktif.silgi) aktif.cizSon(katmanC, kalem);
        katmanC.restore();
    }

    private void bitir() {
        katmanC.save(); katmanC.translate(tx, ty); katmanC.scale(olcek, olcek);
        aktif.cizSon(katmanC, kalem);
        katmanC.restore();
        if (!aktif.silgi || !cizgiler.isEmpty()) { kaydet(); cizgiler.add(aktif); }
        aktif = null; aktifId = -1;
        invalidate(); haber();
    }

    private void iptal() { if (aktif == null) return; aktif = null; aktifId = -1; yenile(); }

    private void hareketBasla(MotionEvent e, int kalkan) {
        hareket = true; ortala(e, kalkan);
    }
    private float ox, oy, ara; private int sayi;
    private void olc(MotionEvent e, int kalkan) {
        ox = oy = ara = 0; sayi = 0;
        for (int i = 0; i < e.getPointerCount(); i++) if (i != kalkan) { ox += e.getX(i); oy += e.getY(i); sayi++; }
        if (sayi == 0) return;
        ox /= sayi; oy /= sayi;
        for (int i = 0; i < e.getPointerCount(); i++) if (i != kalkan) ara += Math.hypot(e.getX(i) - ox, e.getY(i) - oy);
        ara /= sayi;
    }
    private void ortala(MotionEvent e, int kalkan) { olc(e, kalkan); sonX = ox; sonY = oy; sonAra = ara; sonSayi = sayi; }

    private void kaydir(MotionEvent e) {
        olc(e, -1);
        if (sayi != sonSayi) { ortala(e, -1); return; }
        float f = sayi > 1 && sonAra > 10 ? ara / sonAra : 1, once = olcek;
        olcek *= f;
        float mn = Math.min(enSigan(), getHeight() / (float) Depo.YUK);
        olcek = Math.max(mn, Math.min(enSigan() * 6, olcek)); f = olcek / once;
        tx = ox - (sonX - tx) * f; ty = oy - (sonY - ty) * f;
        sinirla();
        sonX = ox; sonY = oy; sonAra = ara;
        invalidate();
    }
    private void hareketBitir() { if (hareket) { hareket = false; yenile(); } }

    /** Yazılan sayfanın görseli (kılavuzsuz, kâğıt zeminli). */
    static Bitmap resim(List<Cizgi> l) {
        Bitmap ust = Bitmap.createBitmap(Depo.GEN * 2, Depo.YUK * 2, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(ust); c.scale(2, 2);
        Paint b = Cizgi.boya();
        for (Cizgi s : l) s.ciz(c, b, 0, 2);
        Paint alt = new Paint(); alt.setColor(0xFFFDFAF2); alt.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OVER));
        c.drawRect(0, 0, Depo.GEN, Depo.YUK, alt);
        return ust;
    }
}
