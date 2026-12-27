package com.hattinur.app;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/**
 * Bölüm metni: risale.online'dan yalnız açılan bölüm indirilir ve tablette saklanır.
 * İnen metin bir daha değiştirilmez; yazılan çizgiler sayfa düzenine bağlıdır.
 */
final class Metin {
    static final String SITE = "https://risale.online/oku/iframe/";
    /** Arapça ibare / küçük (hâşiye işareti) harfleri saran işaretler. */
    static final char ARAP = '\uE001', ARAP_SON = '\uE002', KUCUK = '\uE003', KUCUK_SON = '\uE004';

    static final class Paragraf {
        final char tur; String s;             // O: ortalı, Y: iki yana, S: sağa, H: hâşiye
        int sayfa; String no;
        Paragraf(char t, String s) { tur = t; this.s = s; }
    }
    interface Ilerleme { void sayfa(int kitapSayfasi); }

    private static File yer(Context c, Katalog.Bolum b) { return new File(new File(c.getFilesDir(), "metin"), b.id() + ".txt"); }
    static boolean var(Context c, Katalog.Bolum b) { return b.yerlesik || yer(c, b).exists(); }

    static List<Paragraf> oku(Context c, Katalog.Bolum b) throws IOException {
        List<Paragraf> l = new ArrayList<>();
        try (InputStream in = new AtomicFile(yer(c, b)).openRead()) {
            for (String s : new String(hepsi(in), StandardCharsets.UTF_8).split("\n"))
                if (s.length() > 1) l.add(new Paragraf(s.charAt(0), s.substring(1)));
        }
        return l;
    }
    static void yaz(Context c, Katalog.Bolum b, List<Paragraf> l) throws IOException {
        File f = yer(c, b); f.getParentFile().mkdirs();
        StringBuilder s = new StringBuilder();
        for (Paragraf p : l) s.append(p.tur).append(p.s).append('\n');
        AtomicFile a = new AtomicFile(f); FileOutputStream o = a.startWrite();
        try { o.write(s.toString().getBytes(StandardCharsets.UTF_8)); a.finishWrite(o); }
        catch (IOException e) { a.failWrite(o); throw e; }
    }

    static void indir(Context c, Katalog.Bolum b, Ilerleme i) throws IOException {
        List<Paragraf> l = topla(b, i, Metin::getir);
        if (l.isEmpty()) throw new IOException("metin bulunamadı");
        yaz(c, b, l);
    }

    /** InputStream.readAllBytes yalnız Android 13 ve sonrasında var. */
    static byte[] hepsi(InputStream in) throws IOException {
        ByteArrayOutputStream o = new ByteArrayOutputStream(); byte[] b = new byte[16384];
        for (int n; (n = in.read(b)) > 0; ) o.write(b, 0, n);
        return o.toByteArray();
    }

    interface Getir { String al(String adres) throws IOException; }

    static List<Paragraf> topla(Katalog.Bolum b, Ilerleme i, Getir g) throws IOException {
        String yol = b.kitap + (b.kod.isEmpty() ? "" : "/" + b.kod);
        List<Paragraf> hepsi = new ArrayList<>(); Set<String> gorulen = new HashSet<>();
        int sayfa = 0;
        while (true) {
            String h = g.al(SITE + yol + "?tip=osmanlica" + (sayfa > 0 ? "&sayfa=" + sayfa : ""));
            int son = sayfa;
            for (Paragraf p : ayristir(h)) {
                son = Math.max(son, p.sayfa);
                if ((b.son == 0 || p.sayfa <= b.son) && (p.tur == 'H' || gorulen.add(p.no))) hepsi.add(p);
            }
            if (i != null) i.sayfa(son);
            int sonra = b.kod.isEmpty() ? 0 : sonraki(h, yol, son);
            if (sonra == 0) break;
            sayfa = sonra;
            try { Thread.sleep(400); } catch (InterruptedException e) { throw new InterruptedIOException(); }
        }
        return birlestir(hepsi);
    }

    static int sonraki(String h, String yol, int son) {
        Matcher m = Pattern.compile("href=\"/oku/iframe/" + Pattern.quote(yol) + "\\?sayfa=(\\d+)").matcher(h);
        while (m.find()) { int n = Integer.parseInt(m.group(1)); if (n > son) return n; }
        return 0;
    }

    private static String getir(String adres) throws IOException {
        HttpURLConnection u = (HttpURLConnection) new URL(adres).openConnection();
        u.setConnectTimeout(20000); u.setReadTimeout(30000);
        try {
            if (u.getResponseCode() != 200) throw new IOException("site yanıtı " + u.getResponseCode());
            try (InputStream in = u.getInputStream()) { return new String(hepsi(in), StandardCharsets.UTF_8); }
        } finally { u.disconnect(); }
    }

    private static final Pattern PAR = Pattern.compile("<(p|aside) dir=\"rtl\" class=\"(paragraf[^\"]*)\"([^>]*)>(.*?)</\\1>", Pattern.DOTALL);
    private static final Pattern PARCA = Pattern.compile("<span class=\"([^\"]*)\"([^>]*)>|</span>|<[^>]*>|([^<]+)");
    private static final Pattern NO = Pattern.compile("data-paragraf-id=\"(\\d+)\""), SAYFA = Pattern.compile("data-sayfa=\"(\\d+)\"");

    static List<Paragraf> ayristir(String h) {
        List<Paragraf> l = new ArrayList<>();
        Matcher m = PAR.matcher(h); int sayfa = 0; String no = "";
        while (m.find()) {
            boolean hasiye = m.group(1).equals("aside");
            if (!hasiye) {
                Matcher n = NO.matcher(m.group(3)), s = SAYFA.matcher(m.group(3));
                if (!n.find() || !s.find()) continue;
                no = n.group(1); sayfa = Integer.parseInt(s.group(1));
            }
            String t = duz(m.group(4));
            if (t.isEmpty()) continue;
            String c = m.group(2);
            Paragraf p = new Paragraf(hasiye ? 'H' : c.contains("hizalama-ortali") ? 'O' : c.contains("hizalama-sag") ? 'S' : 'Y', t);
            p.no = no; p.sayfa = sayfa; l.add(p);
        }
        return l;
    }

    private static String duz(String h) {
        StringBuilder s = new StringBuilder(); ArrayDeque<Character> kat = new ArrayDeque<>();
        Matcher m = PARCA.matcher(h);
        while (m.find()) {
            if (m.group(3) != null) { s.append(coz(m.group(3))); continue; }
            if (m.group(1) != null) {
                char k = m.group(2).contains("data-kelime-tur=\"2\"") ? ARAP : m.group(1).contains("UstSimge") ? KUCUK : 0;
                kat.push(k); if (k != 0) s.append(k);
            } else if (m.group().equals("</span>") && !kat.isEmpty()) {
                char k = kat.pop(); if (k != 0) s.append((char) (k + 1));
            } else if (m.group().startsWith("<br")) s.append(' ');
        }
        return s.toString().replaceAll("[\\s\u00a0\u200a]+", " ").trim();
    }
    private static String coz(String s) {
        if (s.indexOf('&') < 0) return s;
        Matcher m = Pattern.compile("&#(x?)([0-9a-fA-F]+);").matcher(s); StringBuffer b = new StringBuffer();
        while (m.find()) m.appendReplacement(b, Matcher.quoteReplacement(new String(Character.toChars(Integer.parseInt(m.group(2), m.group(1).isEmpty() ? 10 : 16)))));
        m.appendTail(b);
        return b.toString().replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ").replace("&amp;", "&");
    }

    /** Matbu sayfa sonunda ortasından bölünmüş paragrafları birleştirir; aradaki hâşiyeler paragrafın altında kalır. */
    static List<Paragraf> birlestir(List<Paragraf> l) {
        List<Paragraf> r = new ArrayList<>(); Paragraf son = null;
        for (Paragraf p : l) {
            if (p.tur != 'H') {
                if (son != null && son.tur == 'Y' && p.tur == 'Y' && p.sayfa == son.sayfa + 1 && yarim(son.s)) { son.s += " " + p.s; son.sayfa = p.sayfa; continue; }
                son = p;
            }
            r.add(p);
        }
        return r;
    }
    private static boolean yarim(String s) {
        s = s.replaceAll("[\uE001-\uE004\\s]", "");
        if (s.isEmpty()) return false;
        char c = s.charAt(s.length() - 1);
        return c == '،' || c == '-' || Character.isLetter(c) || Character.getType(c) == Character.NON_SPACING_MARK;
    }
}
