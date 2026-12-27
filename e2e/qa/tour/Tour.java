import android.app.UiAutomation;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import java.io.*;
import java.util.*;
import java.util.regex.*;

/** Runs a file of steps inside the phone: finds, taps, waits for a still screen, captures and audits. */
public class Tour {
    static UiAutomation ui; static PrintWriter log; static String out; static float dp; static int W, H;
    static String pkg;
    static boolean skip; static long t0 = SystemClock.uptimeMillis();

    static class N { String text, desc, cls; Rect r = new Rect(); boolean click, scroll, edit, sel; String all; }

    public static void main(String[] a) throws Exception {
        Looper.prepareMainLooper();
        HandlerThread ht = new HandlerThread("ui"); ht.start();
        Object con = Class.forName("android.app.UiAutomationConnection").getDeclaredConstructor().newInstance();
        ui = (UiAutomation) UiAutomation.class.getDeclaredConstructor(Looper.class, Class.forName("android.app.IUiAutomationConnection")).newInstance(ht.getLooper(), con);
        UiAutomation.class.getDeclaredMethod("connect").invoke(ui);
        AccessibilityServiceInfo i = ui.getServiceInfo();
        i.flags |= AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS; ui.setServiceInfo(i);
        out = a[1]; new File(out).mkdirs(); dp = Float.parseFloat(a[2]); pkg = a[3];
        log = new PrintWriter(new FileWriter(out + "/log.txt"), true);
        try (BufferedReader r = new BufferedReader(new FileReader(a[0]))) {
            for (String s; (s = r.readLine()) != null; ) {
                s = s.trim(); if (s.isEmpty() || s.startsWith("#")) continue;
                long t = SystemClock.uptimeMillis(); String res;
                if (s.startsWith("=")) skip = false; if (skip) continue;
                try { res = step(s); } catch (Throwable e) { res = "FAIL " + e; skip = true; try { shot("fail-" + (t - t0)); } catch (Throwable x) {} }
                log.println((SystemClock.uptimeMillis() - t) + "ms\t" + s + "\t" + res);
            }
        }
        log.println("TOTAL " + (SystemClock.uptimeMillis() - t0) + "ms"); System.exit(0);
    }

    static String step(String s) throws Exception {
        String[] p = s.split(" ", 2); String v = p[0], g = p.length > 1 ? p[1] : "";
        switch (v) {
            case "sh": return sh(g);
            case "=": { // a block starts at a tab of the bar, whatever the last one left open
                for (int k = 0; k < 5; k++) { still(1500); for (N n : nodes()) if (n.all.matches(g) && n.r.centerY() > H * 0.85) { if (on(n)) return "already"; touch(n.r.centerX(), n.r.centerY(), 0); still(2500); return "ok " + k; }
                    if (k == 2) step("fresh"); else ui.performGlobalAction(1); }
                throw new Exception("no bar"); }
            case "start": sh("am start -W -n " + pkg + "/eu.kanade.tachiyomi.ui.main.MainActivity"); still(3000); return "ok";
            case "fresh": sh("am force-stop " + pkg); return step("start");
            case "tap": { N n = find(g, 2500); touch(n.r.centerX(), n.r.centerY(), 0); still(2500); return n.r.toString(); }
            case "try": { try { return step("tapnow " + g); } catch (Exception e) { return "absent"; } }
            case "tapnow": { N n = find(g, 300); touch(n.r.centerX(), n.r.centerY(), 0); still(2500); return "ok"; }
            case "hold": { N n = find(g, 2500); touch(n.r.centerX(), n.r.centerY(), 700); still(2000); return "ok"; }
            case "at": { String[] c = g.split(","); touch(at(c[0], W), at(c[1], H), 0); still(2500); return "ok"; }
            case "wait": { N n = find(g, 12000); still(1500); return n.all; }
            case "ms": SystemClock.sleep(Integer.parseInt(g)); return "ok";
            case "still": still(3000); return "ok";
            case "up": swipe(W / 2, H * 3 / 4, H / 4, 200); still(2500); return "ok";
            case "down": swipe(W / 2, H * 3 / 10, H * 8 / 10, 200); still(2500); return "ok";
            case "back": ui.performGlobalAction(1); still(2500); return "ok";
            case "text": { Bundle b = new Bundle(); b.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", g);
                for (AccessibilityNodeInfo r : roots()) { AccessibilityNodeInfo e = edit(r); if (e != null) { e.performAction(0x200000, b); still(1500); return "ok"; } }
                throw new Exception("no field"); }
            case "enter": key(66); still(1500); return "ok";
            case "ls": { StringBuilder b = new StringBuilder(); for (N n : nodes()) if (!n.all.isEmpty()) b.append(n.all.replace("\n", "/")).append(" | "); return b.toString(); }
            case "shot": return shot(g);
            case "pages": { // captures every page of a scrolling screen
                String last = ""; int k = 0;
                for (; k < 5; k++) { String now = sign(); if (now.equals(last)) break; last = now; shot(g + "-" + k); swipe(W / 2, H * 3 / 4, H / 4, 350); still(2500); }
                return k + " pages"; }
            case "row": { // scrolls until the row shows, then taps it
                for (int k = 0; k < 8; k++) { try { return step("tapnow " + g); } catch (Exception e) { swipe(W / 2, H * 3 / 4, H * 2 / 5, 250); still(1500); } }
                throw new Exception("row missing " + g); }
            case "film": { // film name ms step : samples screens while the step runs
                String[] f = g.split(" ", 3); long end = SystemClock.uptimeMillis() + Long.parseLong(f[1]);
                N n = f[2].startsWith("tap ") ? find(f[2].substring(4), 2500) : null; List<Bitmap> bs = new ArrayList<>(); List<Long> ts = new ArrayList<>();
                long s0 = SystemClock.uptimeMillis();
                if (n != null) touch(n.r.centerX(), n.r.centerY(), 0); else ui.performGlobalAction(1);
                while (SystemClock.uptimeMillis() < end) { Bitmap b = ui.takeScreenshot(); ts.add(SystemClock.uptimeMillis() - s0); if (b != null) { bs.add(small(b, 240)); b.recycle(); } }
                Bitmap last = null; int k = 0; StringBuilder q = new StringBuilder();
                for (int j = 0; j < bs.size(); j++) if (last == null || diff(last, bs.get(j)) > 0.002) { last = bs.get(j); save(last, out + "/film-" + f[0] + "-" + String.format("%05d", ts.get(j)) + ".jpg"); k++; q.append(ts.get(j)).append(' '); }
                return bs.size() + " samples, kept " + q; }
        }
        throw new Exception("unknown step");
    }

    /** A value with a point is a fraction of the screen, any other a pixel. */
    static int at(String v, int size) { return v.contains(".") ? Math.round(Float.parseFloat(v) * size) : Integer.parseInt(v); }

    static String sh(String c) throws Exception {
        java.lang.Process p = new ProcessBuilder("sh", "-c", c).redirectErrorStream(true).start();
        ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] k = new byte[4096]; int n;
        while ((n = p.getInputStream().read(k)) > 0) b.write(k, 0, n);
        return b.toString().trim().replace("\n", " / ");
    }

    static List<AccessibilityNodeInfo> roots() {
        List<AccessibilityNodeInfo> l = new ArrayList<>();
        for (AccessibilityWindowInfo w : ui.getWindows()) if (w.getType() != AccessibilityWindowInfo.TYPE_SYSTEM && w.getRoot() != null) l.add(w.getRoot());
        return l;
    }
    static AccessibilityNodeInfo edit(AccessibilityNodeInfo n) {
        if (n == null) return null; if (n.isEditable()) return n;
        for (int i = 0; i < n.getChildCount(); i++) { AccessibilityNodeInfo e = edit(n.getChild(i)); if (e != null) return e; } return null;
    }
    static List<N> nodes() { ui.clearCache(); List<N> l = new ArrayList<>(); for (AccessibilityNodeInfo r : roots()) walk(r, l); return l; }
    static void walk(AccessibilityNodeInfo n, List<N> l) {
        if (n == null || !n.isVisibleToUser()) return;
        N m = new N(); m.text = n.getText() == null ? "" : n.getText().toString(); m.desc = n.getContentDescription() == null ? "" : n.getContentDescription().toString();
        m.cls = String.valueOf(n.getClassName()); m.all = m.text.isEmpty() ? m.desc : m.text; n.getBoundsInScreen(m.r); m.click = n.isClickable() || n.isCheckable(); m.scroll = n.isScrollable(); m.edit = n.isEditable(); m.sel = n.isSelected();
        l.add(m); int at = l.size();
        for (int i = 0; i < n.getChildCount(); i++) walk(n.getChild(i), l);
        if (m.click && m.all.isEmpty()) for (int i = at; i < l.size(); i++) if (!l.get(i).all.isEmpty()) { m.desc = "(" + l.get(i).all + ")"; break; }
    }
    static boolean on(N n) { for (N m : nodes()) if (m.sel && m.r.contains(n.r.centerX(), n.r.centerY()) && m.r.top > H * 0.8) return true; return false; }
    static N find(String re, long ms) throws Exception {
        Pattern p = Pattern.compile("^(?:" + re + ")$"); long end = SystemClock.uptimeMillis() + ms;
        do { N best = null; for (N n : nodes()) if ((p.matcher(n.text).find() || p.matcher(n.desc).find()) && n.r.height() > 4 && n.r.centerY() > 60) best = n; // the last one is on top: bars and sheets
            if (best != null) return best; SystemClock.sleep(60); } while (SystemClock.uptimeMillis() < end);
        throw new Exception("not found " + re);
    }
    static void ev(int a, float x, float y, long d) { MotionEvent e = MotionEvent.obtain(d, SystemClock.uptimeMillis(), a, x, y, 0); e.setSource(InputDevice.SOURCE_TOUCHSCREEN); ui.injectInputEvent(e, a != 2); e.recycle(); }
    static void touch(int x, int y, int ms) { long d = SystemClock.uptimeMillis(); ev(0, x, y, d); SystemClock.sleep(Math.max(ms, 40)); ev(1, x, y, d); }
    static void swipe(int x, int y1, int y2, int ms) { long d = SystemClock.uptimeMillis(); ev(0, x, y1, d); int k = ms / 10; for (int i = 1; i <= k; i++) { SystemClock.sleep(10); ev(2, x, y1 + (y2 - y1) * i / (float) k, d); } SystemClock.sleep(90); ev(2, x, y2, d); ev(1, x, y2, d); }
    static void key(int c) { long d = SystemClock.uptimeMillis(); ui.injectInputEvent(new KeyEvent(d, d, 0, c, 0), true); ui.injectInputEvent(new KeyEvent(d, d, 1, c, 0), true); }

    static Bitmap small(Bitmap b, int w) { Bitmap s = b.copy(Bitmap.Config.ARGB_8888, false); Bitmap r = Bitmap.createScaledBitmap(s, w, w * s.getHeight() / s.getWidth(), true); if (r != s) s.recycle(); return r; }
    static double diff(Bitmap a, Bitmap b) {
        if (a.getWidth() != b.getWidth() || a.getHeight() != b.getHeight()) return 1; int w = a.getWidth(), h = a.getHeight(), c = 0; int[] p = new int[w * h], q = new int[w * h]; a.getPixels(p, 0, w, 0, 0, w, h); b.getPixels(q, 0, w, 0, 0, w, h);
        for (int i = w * h / 20; i < p.length; i++) if (Math.abs((p[i] >> 8 & 255) - (q[i] >> 8 & 255)) + Math.abs((p[i] & 255) - (q[i] & 255)) > 12) c++; return c / (double) p.length;
    }
    /** Two equal pictures 90 ms apart, or [ms] at most. */
    static void still(long ms) {
        long end = SystemClock.uptimeMillis() + ms; Bitmap last = null; SystemClock.sleep(120);
        while (SystemClock.uptimeMillis() < end) { Bitmap f = ui.takeScreenshot(); if (f == null) { SystemClock.sleep(50); continue; } W = f.getWidth(); H = f.getHeight(); Bitmap b = small(f, 120); f.recycle(); if (last != null && diff(last, b) < 0.001) return; last = b; SystemClock.sleep(90); }
    }
    static String sign() { StringBuilder b = new StringBuilder(); for (N n : nodes()) if (!n.all.isEmpty()) b.append(n.all).append(n.r.top / 8); return b.toString(); }
    static void save(Bitmap b, String f) throws Exception { try (FileOutputStream o = new FileOutputStream(f)) { b.compress(Bitmap.CompressFormat.JPEG, 80, o); } }

    static double lum(int c) { double[] v = {Color.red(c) / 255.0, Color.green(c) / 255.0, Color.blue(c) / 255.0}; for (int i = 0; i < 3; i++) v[i] = v[i] <= .03928 ? v[i] / 12.92 : Math.pow((v[i] + .055) / 1.055, 2.4); return .2126 * v[0] + .7152 * v[1] + .0722 * v[2]; }
    static double ratio(Bitmap b, Rect r) { // the commonest color is the ground; the farthest one with enough pixels is the ink
        Map<Integer, Integer> m = new HashMap<>(); int k = 0;
        for (int y = Math.max(0, r.top); y < Math.min(b.getHeight(), r.bottom); y++) for (int x = Math.max(0, r.left); x < Math.min(b.getWidth(), r.right); x++) { m.merge(b.getPixel(x, y) & 0xF8F8F8, 1, Integer::sum); k++; }
        if (k < 40) return 99; int g = 0, gc = 0; for (Map.Entry<Integer, Integer> e : m.entrySet()) if (e.getValue() > gc) { gc = e.getValue(); g = e.getKey(); } if (gc < k * .35) return 99;
        double best = 1, lg = lum(g); for (Map.Entry<Integer, Integer> e : m.entrySet()) if (e.getValue() >= Math.max(3, k / 400)) { double l = lum(e.getKey()), q = (Math.max(l, lg) + .05) / (Math.min(l, lg) + .05); if (q > best) best = q; } return best;
    }
    static String shot(String name) throws Exception {
        Bitmap f = ui.takeScreenshot().copy(Bitmap.Config.ARGB_8888, false); W = f.getWidth(); H = f.getHeight(); save(small(f, W / 2 * 1), out + "/" + name + ".jpg");
        List<N> l = nodes(); StringBuilder b = new StringBuilder(); TreeMap<Integer, Integer> left = new TreeMap<>();
        for (N n : l) { int w = Math.round(n.r.width() / dp), h = Math.round(n.r.height() / dp); if (w <= 0 || h <= 0) continue; boolean edge = n.r.top <= 90 * dp / 2 || n.r.bottom >= H - 50 * dp || n.r.left <= 0 || n.r.right >= W;
            if (n.click && n.all.isEmpty() && n.desc.isEmpty()) b.append("\n\tNOLABEL " + n.r);
            if (n.click && !edge && (w < 47 || h < 47)) b.append("\n\tSMALL " + w + "x" + h + "dp '" + cut(n.all + n.desc) + "'");
            if (!n.text.isEmpty()) { double q = ratio(f, n.r); if (q < 4.5) b.append(String.format("\n\tCONTRAST %.1f '%s' %s", q, cut(n.text), n.r.toShortString())); }
            if (!n.text.isEmpty()) left.merge(Math.round(n.r.left / dp), 1, Integer::sum); }
        for (int i = 0; i < l.size(); i++) for (int j = i + 1; j < l.size(); j++) { N p = l.get(i), q = l.get(j); if (p.text.isEmpty() || q.text.isEmpty()) continue; Rect x = new Rect(); if (x.setIntersect(p.r, q.r) && !p.r.contains(q.r) && !q.r.contains(p.r) && x.width() > 6 * dp && x.height() > 6 * dp) b.append("\n\tOVERLAP '" + cut(p.text) + "' x '" + cut(q.text) + "'"); }
        f.recycle(); return "left" + left + b;
    }
    static String cut(String s) { s = s.replace("\n", "/"); return s.length() > 40 ? s.substring(0, 40) : s; }
}
