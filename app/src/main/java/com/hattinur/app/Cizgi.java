package com.hattinur.app;

import android.graphics.*;
import java.util.Arrays;

/** Tek kalem (veya silgi) darbesi; noktalar sayfa biriminde x, y, basınç çarpanı üçlüleridir. */
final class Cizgi {
    final boolean silgi; final int renk; final float kalinlik;
    float[] p = new float[48]; int n;
    final RectF kutu = new RectF();

    Cizgi(boolean silgi, int renk, float kalinlik) { this.silgi = silgi; this.renk = renk; this.kalinlik = kalinlik; }

    void ekle(float x, float y, float b) {
        if (p.length < n * 3 + 3) p = Arrays.copyOf(p, p.length * 2);
        p[n * 3] = x; p[n * 3 + 1] = y; p[n * 3 + 2] = b;
        if (n++ == 0) kutu.set(x, y, x, y); else kutu.union(x, y);
    }

    static Paint boya() {
        Paint b = new Paint(Paint.ANTI_ALIAS_FLAG);
        b.setStyle(Paint.Style.STROKE); b.setStrokeCap(Paint.Cap.ROUND); b.setStrokeJoin(Paint.Join.ROUND);
        return b;
    }

    private void hazirla(Paint b) {
        b.setColor(renk);
        b.setXfermode(silgi ? new PorterDuffXfermode(PorterDuff.Mode.CLEAR) : null);
    }

    void ciz(Canvas c, Paint b, float ek, float olcek) {
        hazirla(b);
        for (int i = 0; i < n; i++) parca(c, b, i, ek, olcek);
        son(c, b, ek);
    }

    /** i. nokta gelince kesinleşen parça: (i-2,i-1) ortasından (i-1,i) ortasına yumuşak eğri. */
    void cizParca(Canvas c, Paint b, int i, float olcek) { hazirla(b); parca(c, b, i, 0, olcek); }
    void cizSon(Canvas c, Paint b) { hazirla(b); son(c, b, 0); }

    private void son(Canvas c, Paint b, float ek) {
        if (n == 0) return;
        int k = (n - 1) * 3;
        b.setStrokeWidth(kalinlik * p[k + 2] + ek);
        if (n == 1) { c.drawPoint(p[0], p[1], b); return; }
        c.drawLine((p[k - 3] + p[k]) / 2, (p[k - 2] + p[k + 1]) / 2, p[k], p[k + 1], b);
    }

    private void parca(Canvas c, Paint b, int i, float ek, float olcek) {
        if (i == 0) return;
        int k = i * 3;
        float x2 = (p[k - 3] + p[k]) / 2, y2 = (p[k - 2] + p[k + 1]) / 2, w2 = (p[k - 1] + p[k + 2]) / 2;
        float cx = p[k - 3], cy = p[k - 2];
        if (i == 1) { b.setStrokeWidth(kalinlik * p[2] + ek); c.drawLine(cx, cy, x2, y2, b); return; }
        float x1 = (p[k - 6] + cx) / 2, y1 = (p[k - 5] + cy) / 2, w1 = (p[k - 4] + p[k - 1]) / 2;
        float boy = (Math.abs(x2 - x1) + Math.abs(y2 - y1)) * olcek;
        int m = Math.max(1, Math.min(12, (int) (boy / 3)));
        float ax = x1, ay = y1;
        for (int j = 1; j <= m; j++) {
            float t = j / (float) m, u = 1 - t;
            float x = u * u * x1 + 2 * u * t * cx + t * t * x2, y = u * u * y1 + 2 * u * t * cy + t * t * y2;
            b.setStrokeWidth(kalinlik * (u * w1 + t * w2) + ek);
            c.drawLine(ax, ay, x, y, b);
            ax = x; ay = y;
        }
    }
}
