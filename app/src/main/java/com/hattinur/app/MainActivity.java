package com.hattinur.app;

import android.app.Activity;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Kitaplık: Risale-i Nur kitapları. */
public class MainActivity extends Activity {
    private LinearLayout govde;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        govde = new LinearLayout(this); govde.setOrientation(LinearLayout.VERTICAL);
        ScrollView s = new ScrollView(this); s.addView(govde); s.setClipToPadding(false);
        Arayuz.kenarlar(s); setContentView(s);
    }
    @Override protected void onResume() { super.onResume(); kur(); }
    @Override public void onConfigurationChanged(android.content.res.Configuration c) { super.onConfigurationChanged(c); kur(); }

    private int dp(float v) { return Arayuz.dp(this, v); }
    private void bolumAc(Katalog.Bolum b) { startActivity(new Intent(this, BolumActivity.class).putExtra("bolum", b.id())); }

    private void kur() {
        govde.removeAllViews();
        int pay = Arayuz.yanPay(this); govde.setPadding(pay, dp(20), pay, dp(28));
        List<Katalog.Kitap> k = Katalog.kitaplar(this);
        govde.addView(Arayuz.osmanlica(this, "رساله نور كلّیاتی", 36));
        TextView alt = Arayuz.yazi(this, "Risale-i Nur Külliyatı · Yazı alıştırması", 17, Arayuz.SOLUK); alt.setGravity(Gravity.CENTER);
        govde.addView(alt, Arayuz.alt(dp(18)));

        Katalog.Bolum son = Katalog.bolum(this, Depo.ayar(this).getString("sonBolum", null));
        int hat = Depo.hat(this, son), no = Depo.ayar(this).getInt(Depo.sonAnahtar(son, hat), 1);
        String ad = son.yerlesik ? "İhlas Risalesi" : Katalog.kitap(this, son.kitap).ad + ", " + son.ad;
        govde.addView(Arayuz.dugme(this, "Devam et · " + ad + " · Sayfa " + no, v -> {
            if (!Metin.var(this, son)) { bolumAc(son); return; }
            startActivity(new Intent(this, YazActivity.class).putExtra("bolum", son.id()).putExtra("hat", hat).putExtra("no", no));
        }), Arayuz.alt(dp(10)));

        baslik("İhlas Risalesi (el yazması rık'a ile)");
        izgara(Collections.singletonList(kart("إخلاص رساله‌سى", "21. Lem'a", Depo.ozet(this, Katalog.ihlas), v -> bolumAc(Katalog.ihlas))), 1);
        String[][] tur = {{"buyuk", "Büyük kitaplar"}, {"kucuk", "Küçük kitaplar"}, {"lahika", "Lâhikalar"}};
        int sut = Math.max(2, getResources().getConfiguration().screenWidthDp / 200);
        for (String[] t : tur) {
            baslik(t[1]); List<View> l = new ArrayList<>();
            for (Katalog.Kitap x : k) if (x.tur.equals(t[0])) l.add(kart(x.osmanlica, x.ad, yazilan(x),
                    v -> startActivity(new Intent(this, KitapActivity.class).putExtra("kitap", x.kod))));
            izgara(l, sut);
        }
        TextView kaynak = Arayuz.yazi(this, "Metinler risale.online sitesinden, yalnız açtığınız bölüm indirilerek alınır ve tablette saklanır. İhlas Risalesi el yazması: 1366 (hicrî) tarihli Asâ-yı Mûsâ nüshası, archive.org. Yazı tipleri: Amiri ve Aref Ruqaa (OFL).", 12, 0xFF7A7466);
        kaynak.setPadding(0, dp(14), 0, 0); govde.addView(kaynak);
    }

    private String yazilan(Katalog.Kitap k) {
        int n = 0; for (Katalog.Bolum b : k.bolumler) if (Depo.ozet(this, b) != null) n++;
        return n == 0 ? null : n + " bölümde yazı var";
    }
    private void baslik(String s) { TextView t = Arayuz.yazi(this, s, 16, Arayuz.KOYU); t.setPadding(dp(6), dp(14), 0, dp(4)); govde.addView(t); }
    private View kart(String osm, String ad, String durum, View.OnClickListener l) {
        LinearLayout k = new LinearLayout(this); k.setOrientation(LinearLayout.VERTICAL); k.setGravity(Gravity.CENTER);
        k.setBackground(Arayuz.kart(this)); k.setPadding(dp(8), dp(8), dp(8), dp(12)); k.setOnClickListener(l);
        TextView o = Arayuz.osmanlica(this, osm, 24); o.setMaxLines(2); k.addView(o);
        TextView t = Arayuz.yazi(this, ad, 14, Arayuz.KOYU); t.setGravity(Gravity.CENTER); k.addView(t);
        if (durum != null) { TextView d = Arayuz.yazi(this, durum, 13, Arayuz.YESIL); d.setGravity(Gravity.CENTER); k.addView(d); }
        return k;
    }
    private void izgara(List<View> l, int sut) {
        for (int i = 0; i < l.size(); i += sut) {
            LinearLayout sat = new LinearLayout(this);
            for (int j = 0; j < sut; j++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1); lp.setMargins(dp(6), dp(6), dp(6), dp(6));
                sat.addView(i + j < l.size() ? l.get(i + j) : new View(this), lp);
            }
            govde.addView(sat);
        }
    }
}
