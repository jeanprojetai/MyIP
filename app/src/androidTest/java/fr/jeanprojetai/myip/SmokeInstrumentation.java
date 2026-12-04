package fr.jeanprojetai.myip;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Device tests with platform APIs only. Synthetic records never enter the user's history. */
public final class SmokeInstrumentation extends Instrumentation {
    private int checks;
    private void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); checks++; }
    private JSONObject json(String s) throws Exception { return new JSONObject(s); }
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle(); MainActivity activity = null;
        SharedPreferences prefs = getTargetContext().getSharedPreferences("instrumentation-fixtures", Context.MODE_PRIVATE);
        try {
            IpResult ipv4 = IpResult.parse(json("{\"success\":true,\"ip\":\"203.0.113.8\",\"city\":\"Paris\",\"country_code\":\"FR\",\"latitude\":48.8,\"longitude\":2.3,\"connection\":{\"isp\":\"Fixture\",\"asn\":64500},\"timezone\":{\"id\":\"Europe/Paris\"}}"), "fixture");
            check(ipv4.family().equals("IPv4") && ipv4.isp.equals("Fixture") && ipv4.hasLocation(), "IPv4/location/ISP");
            check(ipv4.countryLabel().equals("France"), "Country localization");
            IpResult ipv6 = IpResult.parse(json("{\"ip\":\"2001:db8::1\"}"), "fixture");
            check(ipv6.family().equals("IPv6") && !ipv6.hasLocation(), "IPv6 and missing location");
            check(IpResult.validIp("::1") && IpResult.validIp("::ffff:192.0.2.1") && !IpResult.validIp("2001:::garbage") && !IpResult.validIp("example.com"), "Numeric IPv6 validation without DNS");
            check(!IpResult.parse(json("{\"ip\":\"203.0.113.8\",\"latitude\":999,\"longitude\":2}"), "fixture").hasLocation(), "Invalid coordinates rejected");
            boolean invalid = false;
            try { IpResult.parse(json("{\"ip\":\"garbage\"}"), "fixture"); } catch (Exception expected) { invalid = true; }
            check(invalid, "Malformed IP rejected");
            invalid = false;
            try { IpResult.parse(json("{\"success\":false,\"ip\":\"203.0.113.8\"}"), "fixture"); } catch (Exception expected) { invalid = true; }
            check(invalid, "Provider failure rejected");
            AtomicInteger attempts = new AtomicInteger();
            IpResult fallback = new IpRepository(url -> { if (attempts.incrementAndGet() < 3) throw new Exception("fixture outage"); return json("{\"ip\":\"2001:db8::1\"}"); }).lookup();
            check(attempts.get() == 3 && fallback.source.equals("ipify") && !fallback.hasLocation(), "Two provider failures then IP-only fallback");
            invalid = false;
            try { new IpRepository(url -> { throw new Exception("offline"); }).lookup(); } catch (Exception expected) { invalid = true; }
            check(invalid, "All providers unavailable");
            HistoryStore store = new HistoryStore(prefs); store.clear();
            List<IpResult> items = new ArrayList<>();
            for (int i = 0; i < 105; i++) { IpResult r = IpResult.parse(json("{\"ip\":\"203.0.113.8\"}"), "fixture"); r.timestamp = i + 1; items.add(r); }
            check(store.save(items) && store.read().size() == 100, "History bounded at 100");
            check(store.remove(1) && store.read().size() == 99, "Individual deletion");
            check(store.clear() && store.read().isEmpty(), "Clear history");
            prefs.edit().putString("history", "[{\"ip\":\"broken\"}," + ipv4.toJson() + "]").commit();
            check(store.read().size() == 1, "Corrupt record recovery");
            activity = (MainActivity) startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            MainActivity a = activity;
            String originalTheme = a.session.prefs.getString("theme", "dark");
            try {
                for (String theme : new String[]{"light", "dark", "oled", "night", "custom"}) {
                    runOnMainSync(() -> { a.session.prefs.edit().putString("theme", theme).commit(); a.page = "themes"; a.render(); }); waitForIdleSync();
                    check(a.root.findViewWithTag("theme-" + theme) != null, "Theme rendered: " + theme);
                }
                for (String theme : new String[]{"dark", "light", "oled", "night"}) {
                    runOnMainSync(() -> { a.session.prefs.edit().putString("theme", theme).commit(); a.session.result = ipv4; a.page = "check"; a.render(); });
                    waitForIdleSync();
                    runOnMainSync(() -> {
                        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(a.root.getWidth(), a.root.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
                        a.root.draw(new android.graphics.Canvas(b));
                        try (java.io.FileOutputStream out = new java.io.FileOutputStream(new java.io.File(a.getExternalFilesDir(null), "preview-" + theme + ".png"))) { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out); }
                        catch (Exception e) { throw new RuntimeException(e); } finally { b.recycle(); }
                    });
                }
                runOnMainSync(() -> { a.page = "history"; a.render(); }); waitForIdleSync(); check(a.content.getChildCount() > 0, "History page");
                runOnMainSync(() -> { a.session.result = ipv4; a.page = "check"; a.render(); }); waitForIdleSync();
                check(a.root.findViewWithTag("test") != null, "Result page");
            } finally { runOnMainSync(() -> { a.session.prefs.edit().putString("theme", originalTheme).commit(); a.session.result = null; a.render(); }); }
            result.putString("stream", "PASS: " + checks + " checks (parsing, fallbacks, storage, themes, UI)\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable e) { result.putString("stream", "FAIL after " + checks + " checks: " + e + "\n" + android.util.Log.getStackTraceString(e)); finish(Activity.RESULT_CANCELED, result); }
        finally { prefs.edit().clear().commit(); if (activity != null) { MainActivity a = activity; runOnMainSync(a::finish); } }
    }
}
