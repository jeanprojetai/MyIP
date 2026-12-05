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
import java.util.Arrays;
import java.util.Collections;
import java.net.InetAddress;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** Device tests with platform APIs only. Synthetic records never enter the user's history. */
public final class SmokeInstrumentation extends Instrumentation {
    private int checks;
    private void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); checks++; }
    private JSONObject json(String s) throws Exception { return new JSONObject(s); }
    private InetAddress ip(String value) throws Exception { return InetAddress.getByName(value); }
    private boolean shows(android.view.View root, String text) {
        ArrayList<android.view.View> matches = new ArrayList<>(); root.findViewsWithText(matches, text, android.view.View.FIND_VIEWS_WITH_TEXT); return !matches.isEmpty();
    }
    private void capture(MainActivity a, String name) {
        captureView(a, a.root, name);
    }
    private void checkNightPixels(android.view.View view, String name) {
        runOnMainSync(() -> {
            android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(view.getWidth(), view.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
            try {
                view.draw(new android.graphics.Canvas(bitmap));
                int[] pixels = new int[bitmap.getWidth() * bitmap.getHeight()]; bitmap.getPixels(pixels, 0, bitmap.getWidth(), 0, 0, bitmap.getWidth(), bitmap.getHeight());
                int other = 0, black = 0;
                for (int pixel : pixels) {
                    if (android.graphics.Color.alpha(pixel) < 250) continue;
                    if (android.graphics.Color.green(pixel) > 2 || android.graphics.Color.blue(pixel) > 2) other++;
                    if ((pixel & 0xFFFFFF) == 0) black++;
                }
                check(other == 0 && black > pixels.length * .85, name + " uses only red on predominantly pure black (other pixels: " + other + ")");
            } finally { bitmap.recycle(); }
        });
    }
    private void captureView(MainActivity a, android.view.View view, String name) {
        runOnMainSync(() -> {
            android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(view.getWidth(), view.getHeight(), android.graphics.Bitmap.Config.ARGB_8888);
            view.draw(new android.graphics.Canvas(b));
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(new java.io.File(a.getExternalFilesDir(null), "preview-" + name + ".png"))) { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out); }
            catch (Exception e) { throw new RuntimeException(e); } finally { b.recycle(); }
        });
    }
    private LookupSession lookup(IpRepository repository, Supplier<String> signature, long timeout, IpResult previous) throws Exception {
        LookupSession s = new LookupSession(getTargetContext(), repository, signature, timeout);
        boolean recording = s.prefs.getBoolean("record", true);
        CountDownLatch done = new CountDownLatch(1);
        try {
            runOnMainSync(() -> { s.prefs.edit().putBoolean("record", false).commit(); s.result = previous; s.listener = () -> { if (!s.busy) done.countDown(); }; s.start(); });
            check(done.await(3, TimeUnit.SECONDS), "Lookup completes within deadline"); return s;
        } finally { runOnMainSync(() -> { s.prefs.edit().putBoolean("record", recording).commit(); s.close(); }); }
    }
    private MainActivity switchLanguage(MainActivity previous, String language) throws Exception {
        CountDownLatch ready = new CountDownLatch(1); AtomicReference<MainActivity> next = new AtomicReference<>();
        android.app.Application app = (android.app.Application) getTargetContext().getApplicationContext();
        android.app.Application.ActivityLifecycleCallbacks observer = new android.app.Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) { }
            @Override public void onActivityStarted(Activity a) { }
            @Override public void onActivityResumed(Activity a) { if (a instanceof MainActivity && a != previous) { next.set((MainActivity) a); ready.countDown(); } }
            @Override public void onActivityPaused(Activity a) { }
            @Override public void onActivityStopped(Activity a) { }
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) { }
            @Override public void onActivityDestroyed(Activity a) { }
        };
        runOnMainSync(() -> { app.registerActivityLifecycleCallbacks(observer); previous.root.findViewWithTag("language-" + language).performClick(); });
        try { check(ready.await(5, TimeUnit.SECONDS), "Language flag recreates activity"); waitForIdleSync(); return next.get(); }
        finally { runOnMainSync(() -> app.unregisterActivityLifecycleCallbacks(observer)); }
    }
    @Override public void onCreate(Bundle arguments) { super.onCreate(arguments); start(); }
    @Override public void onStart() {
        Bundle result = new Bundle(); MainActivity activity = null;
        SharedPreferences prefs = getTargetContext().getSharedPreferences("instrumentation-fixtures", Context.MODE_PRIVATE);
        try {
            IpResult ipv4 = IpResult.parse(json("{\"success\":true,\"ip\":\"203.0.113.8\",\"city\":\"Paris\",\"country_code\":\"FR\",\"latitude\":48.8,\"longitude\":2.3,\"connection\":{\"isp\":\"Fixture\",\"asn\":64500},\"timezone\":{\"id\":\"Europe/Paris\"}}"), "fixture");
            check(ipv4.family().equals("IPv4") && ipv4.isp.equals("Fixture") && ipv4.hasLocation(), "IPv4/location/ISP");
            check(ipv4.countryLabel(getTargetContext()).equals("France"), "Country localization");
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
            AtomicInteger offlineCalls = new AtomicInteger();
            LookupSession offline = lookup(new IpRepository(url -> { offlineCalls.incrementAndGet(); return ipv4.toJson(); }), () -> "", 500, ipv4);
            check(offlineCalls.get() == 0 && offline.error.contains("Aucun réseau") && offline.result == ipv4, "Offline error without network request; previous result kept");
            AtomicReference<String> network = new AtomicReference<>("network-a");
            LookupSession unstable = lookup(new IpRepository(url -> { network.set("network-b"); return ipv4.toJson(); }), network::get, 500, ipv6);
            check(unstable.error.contains("Réseau modifié") && unstable.result == ipv6, "Network change rejects stale result");
            LookupSession timeout = lookup(new IpRepository(url -> { Thread.sleep(1500); return ipv4.toJson(); }), () -> "network-a", 80, ipv6);
            check(timeout.error.contains("Délai dépassé") && timeout.result == ipv6 && !timeout.busy, "Timeout releases UI and keeps previous result");
            AtomicInteger mapCalls = new AtomicInteger();
            check(ExternalActions.map(ipv4, intent -> { mapCalls.incrementAndGet(); }), "Native map handler");
            check(ExternalActions.map(ipv4, intent -> { if (intent.getData().getScheme().equals("geo")) throw new android.content.ActivityNotFoundException(); check(intent.getData().getScheme().equals("https"), "Browser fallback uses HTTPS"); }), "Missing map falls back to browser");
            check(!ExternalActions.map(ipv4, intent -> { throw new android.content.ActivityNotFoundException(); }), "Missing map and browser handled");
            check(!ExternalActions.map(ipv6, intent -> { throw new AssertionError("No coordinates must not launch map"); }), "Missing coordinates handled");
            check(!ExternalActions.share(ipv4, getTargetContext(), intent -> { throw new android.content.ActivityNotFoundException(); }), "Missing share handler handled");
            check(!ExternalActions.share(ipv4, getTargetContext(), intent -> { throw new SecurityException(); }), "Blocked share handler handled");
            List<InetAddress> localIps = Arrays.asList(ip("192.0.2.10"), ip("2001:db8::10"), ip("fe80::10"), ip("192.0.2.10"), ip("0.0.0.0"), ip("127.0.0.1"), ip("ff02::1"));
            List<LocalNetworkInfo.NextHop> localRoutes = Arrays.asList(
                new LocalNetworkInfo.NextHop(ip("192.0.2.1"), "wlan0", true, true), new LocalNetworkInfo.NextHop(ip("fe80::1"), "wlan0", true, true),
                new LocalNetworkInfo.NextHop(ip("192.0.2.1"), "wlan0", true, true), new LocalNetworkInfo.NextHop(ip("192.0.2.253"), "wlan0", false, true),
                new LocalNetworkInfo.NextHop(ip("0.0.0.0"), "wlan0", true, true), new LocalNetworkInfo.NextHop(null, "wlan0", true, true),
                new LocalNetworkInfo.NextHop(ip("192.0.2.252"), "wlan0", true, false), new LocalNetworkInfo.NextHop(ip("192.0.2.254"), "eth0", true, true));
            LocalNetworkInfo wifi = LocalNetworkInfo.create("Wi-Fi", "wlan0", false, localIps, localRoutes);
            check(wifi.addresses.size() == 3, "Local IPv4/IPv6 deduplicated; unspecified, loopback and multicast excluded");
            check(wifi.addresses.get(0).value.equals("192.0.2.10") && wifi.addresses.get(2).value.endsWith("%wlan0"), "IPv4 first and link-local IPv6 carries interface scope");
            check(wifi.gateways.size() == 2 && wifi.gateways.get(0).value.equals("192.0.2.1") && wifi.gateways.get(1).value.endsWith("%wlan0"), "Only unicast default gateways on active interface retained");
            List<InetAddress> reordered = new ArrayList<>(localIps); Collections.reverse(reordered);
            check(wifi.fingerprint().equals(LocalNetworkInfo.create("Wi-Fi", "wlan0", false, reordered, localRoutes).fingerprint()), "Address ordering cannot trigger unnecessary UI rebuild");
            LocalNetworkInfo tunnel = LocalNetworkInfo.create("VPN", "tun0", true, Collections.singletonList(ip("10.8.0.2")), Collections.singletonList(new LocalNetworkInfo.NextHop(ip("0.0.0.0"), "tun0", true, true)));
            check(tunnel.vpn && tunnel.iface.equals("tun0") && tunnel.gateways.isEmpty(), "VPN tunnel is identified without inventing a physical gateway");
            check(LocalNetworkInfo.empty("Hors ligne").addresses.isEmpty() && LocalNetworkInfo.empty("Hors ligne").gateways.isEmpty(), "No local addresses or gateway invented offline");
            check(LocalNetworkInfo.create("Réseau", null, false, Collections.singletonList(ip("2001:db8::10")), Collections.emptyList()).addresses.size() == 1, "IPv6-only network and unknown interface handled");
            HistoryStore store = new HistoryStore(prefs); store.clear();
            List<IpResult> items = new ArrayList<>();
            for (int i = 0; i < 1005; i++) { IpResult r = IpResult.parse(json("{\"ip\":\"203.0.113.8\"}"), "fixture"); r.timestamp = ipv4.timestamp - i * 60000L; r.city = i == 500 ? "UniqueCity" : "Paris"; r.vpn = i % 3 == 0; r.network = r.vpn ? "Wi-Fi · VPN actif" : "Wi-Fi"; items.add(r); }
            check(store.save(items) && store.read().size() == 1000, "History bounded at 1000");
            check(store.read().get(0).vpn && !store.read().get(1).vpn, "History keeps the VPN state observed at test time");
            check(store.remove(items.get(0).timestamp) && store.read().size() == 999, "Individual deletion");
            check(store.clear() && store.read().isEmpty(), "Clear history");
            prefs.edit().putString("history", "[{\"ip\":\"broken\"}," + ipv4.toJson() + "]").commit();
            check(store.read().size() == 1, "Corrupt record recovery");
            activity = (MainActivity) startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            MainActivity a = activity;
            android.view.View[] icon = {null};
            runOnMainSync(() -> { icon[0] = new android.view.View(a); icon[0].setBackground(a.getDrawable(R.mipmap.ic_launcher)); icon[0].layout(0, 0, 512, 512); });
            captureView(a, icon[0], "icon");
            String originalTheme = a.session.prefs.getString("theme", "dark");
            String originalHistory = a.session.prefs.getString("history", "[]");
            String originalAccent = a.session.prefs.getString("accent", "#404CFF");
            String originalLanguage = a.session.prefs.getString("language", "fr");
            Supplier<LocalNetworkInfo> originalLocal = a.session.localInfoSource;
            try {
                runOnMainSync(() -> a.session.localInfoSource = () -> wifi);
                for (String theme : new String[]{"light", "dark", "oled", "night", "custom"}) {
                    runOnMainSync(() -> { a.session.prefs.edit().putString("theme", theme).commit(); a.page = "settings"; a.render(); }); waitForIdleSync();
                    check(a.root.findViewWithTag("theme-" + theme) != null, "Theme rendered: " + theme);
                    check(a.vpnColor == a.accent && MainActivity.contrast(a.vpnColor, a.bg) >= 3, "VPN color matches navigation accent in theme: " + theme);
                }
                runOnMainSync(() -> a.root.findViewWithTag("open-color-picker").performClick()); waitForIdleSync();
                check(a.colorDialog.isShowing(), "Color picker opens from custom theme");
                runOnMainSync(() -> { a.colorPicker.hue.setProgress(240); a.colorPicker.saturation.setProgress(100); a.colorPicker.brightness.setProgress(100); }); waitForIdleSync();
                check(a.colorPicker.hex().equals("#0000FF"), "HSV sliders update selected color");
                runOnMainSync(() -> a.colorDialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick()); waitForIdleSync();
                check(!a.colorDialog.isShowing() && a.session.prefs.getString("accent", "").equals("#0000FF"), "Apply accepts saturated blue instead of silently rejecting it");
                runOnMainSync(() -> a.root.findViewWithTag("open-color-picker").performClick()); waitForIdleSync();
                runOnMainSync(() -> a.colorPicker.setColor(android.graphics.Color.BLACK));
                runOnMainSync(() -> a.colorDialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).performClick()); waitForIdleSync();
                check(!a.colorDialog.isShowing() && a.session.prefs.getString("accent", "").equals("#0000FF"), "Cancel preserves saved accent");
                runOnMainSync(() -> a.root.findViewWithTag("open-color-picker").performClick()); waitForIdleSync();
                runOnMainSync(() -> {
                    android.view.View plane = a.colorPicker.findViewWithTag("picker-plane");
                    android.view.MotionEvent down = android.view.MotionEvent.obtain(0, 0, android.view.MotionEvent.ACTION_DOWN, -40, plane.getHeight() + 40, 0);
                    plane.dispatchTouchEvent(down); down.recycle();
                    check(a.colorPicker.hex().equals("#000000"), "Palette touch clamps to dark corner");
                    android.view.MotionEvent up = android.view.MotionEvent.obtain(0, 1, android.view.MotionEvent.ACTION_UP, plane.getWidth() + 40, -40, 0);
                    plane.dispatchTouchEvent(up); up.recycle();
                    a.colorPicker.hue.setProgress(60);
                }); waitForIdleSync();
                check(a.colorPicker.hex().equals("#FFFF00"), "Palette touch updates saturation and brightness");
                captureView(a, a.colorDialog.getWindow().getDecorView(), "picker");
                runOnMainSync(() -> a.colorDialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick()); waitForIdleSync();
                check(!a.colorDialog.isShowing() && a.session.prefs.getString("accent", "").equals("#FFFF00") && ((android.widget.EditText) a.root.findViewWithTag("accent-hex")).getText().toString().equals("#FFFF00"), "Apply saves color and synchronizes hex input");
                check(a.vpnColor == android.graphics.Color.YELLOW && a.vpnColor == a.accent, "Custom accent is also used for VPN entries");
                capture(a, "custom");
                for (String selected : new String[]{"#000000", "#101010", "#404CFF", "#FFFFFF", "#0000FF", "#404CFF"}) {
                    runOnMainSync(() -> a.root.findViewWithTag("open-color-picker").performClick()); waitForIdleSync();
                    android.app.AlertDialog dialog = a.colorDialog;
                    runOnMainSync(() -> {
                        a.root.findViewWithTag("open-color-picker").performClick();
                        check(a.colorDialog == dialog, "Repeated open keeps one picker");
                        a.colorPicker.setColor(android.graphics.Color.parseColor(selected));
                        dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).performClick();
                    }); waitForIdleSync();
                    check(!dialog.isShowing() && a.session.prefs.getString("accent", "").equals(selected)
                        && ((android.widget.EditText) a.root.findViewWithTag("accent-hex")).getText().toString().equals(selected), "Repeated Apply saves exact color: " + selected);
                }
                runOnMainSync(() -> {
                    android.widget.EditText field = a.root.findViewWithTag("accent-hex"); field.setText("invalid");
                    a.root.findViewWithTag("apply-accent").performClick();
                    check(field.getError() != null && a.session.prefs.getString("accent", "").equals("#404CFF"), "Invalid hex is rejected visibly");
                    field.setText("#000000"); a.root.findViewWithTag("apply-accent").performClick();
                }); waitForIdleSync();
                check(a.accent == android.graphics.Color.BLACK, "Manual hex also accepts dark colors");
                runOnMainSync(() -> {
                    a.session.history.save(items); a.page = "history"; a.render();
                    MainActivity.HistoryAdapter adapter = (MainActivity.HistoryAdapter) a.historyList.getAdapter();
                    android.view.View row = adapter.getView(0, null, a.historyList);
                    android.widget.LinearLayout body = (android.widget.LinearLayout) ((android.widget.LinearLayout) row).getChildAt(1);
                    check(((android.graphics.drawable.ColorDrawable) row.getBackground()).getColor() == a.accent
                        && MainActivity.contrast(((android.widget.TextView) body.getChildAt(0)).getCurrentTextColor(), a.accent) >= 4.5, "Dark custom VPN rows remain readable");
                    adapter.getView(1, row, a.historyList);
                    check(((android.graphics.drawable.ColorDrawable) row.getBackground()).getColor() == android.graphics.Color.TRANSPARENT, "Recycled ordinary row clears custom VPN background");
                    a.session.prefs.edit().putString("accent", "#404CFF").commit();
                });
                for (String theme : new String[]{"dark", "light", "oled", "night"}) {
                    runOnMainSync(() -> { a.session.prefs.edit().putString("theme", theme).commit(); a.session.result = ipv4; a.page = "check"; a.render(); });
                    waitForIdleSync();
                    capture(a, theme);
                    if (theme.equals("dark")) {
                        runOnMainSync(() -> a.scroll.scrollTo(0, 10000)); waitForIdleSync(); capture(a, "local-network");
                        runOnMainSync(() -> a.scroll.scrollTo(0, 0)); waitForIdleSync();
                    }
                }
                checkNightPixels(a.root, "Night result");
                runOnMainSync(() -> { a.page = "settings"; a.render(); }); waitForIdleSync();
                checkNightPixels(a.root, "Night settings"); capture(a, "night-settings");
                android.app.AlertDialog[] nightDialog = {null};
                runOnMainSync(() -> nightDialog[0] = new android.app.AlertDialog.Builder(a).setTitle(R.string.clear_history_title).setMessage("1000").setPositiveButton(R.string.clear, null).setNegativeButton(R.string.cancel, null).show()); waitForIdleSync();
                checkNightPixels(nightDialog[0].getWindow().getDecorView(), "Night dialog");
                captureView(a, nightDialog[0].getWindow().getDecorView(), "night-dialog");
                runOnMainSync(() -> nightDialog[0].dismiss());
                runOnMainSync(() -> { a.session.history.save(items); a.page = "history"; a.render(); }); waitForIdleSync();
                checkNightPixels(a.root, "Night history"); capture(a, "night-history");
                runOnMainSync(() -> { a.session.prefs.edit().putString("theme", "dark").commit(); a.render(); }); waitForIdleSync();
                android.util.TypedValue restoredAccent = new android.util.TypedValue(); a.getTheme().resolveAttribute(android.R.attr.colorAccent, restoredAccent, true);
                check(a.accent == a.getColor(R.color.brand_accent) && restoredAccent.data == a.getColor(R.color.brand_accent), "Leaving Night restores normal accent and native controls");
                check(a.historyList.getCount() == 1000 && a.historyList.getChildCount() < 40, "1000 entries rendered with recycled visible rows only");
                check(((android.widget.TextView) a.historyList.getChildAt(0).findViewWithTag("entry-number")).getText().toString().equals("1"), "Newest history row is numbered 1");
                runOnMainSync(() -> {
                    MainActivity.HistoryAdapter adapter = (MainActivity.HistoryAdapter) a.historyList.getAdapter();
                    android.view.View recycled = adapter.getView(500, null, a.historyList);
                    adapter.getView(999, recycled, a.historyList);
                    check(((android.widget.TextView) recycled.findViewWithTag("entry-number")).getText().toString().equals("1000"), "Recycled history row updates its number");
                    adapter.getView(0, recycled, a.historyList);
                    android.widget.LinearLayout body = (android.widget.LinearLayout) ((android.widget.LinearLayout) recycled).getChildAt(1);
                    check(((android.widget.TextView) body.getChildAt(0)).getCurrentTextColor() == a.vpnColor && ((android.widget.TextView) body.getChildAt(1)).getText().toString().contains("VPN"), "VPN history row uses distinct color and label");
                    adapter.getView(1, recycled, a.historyList);
                    check(((android.widget.TextView) body.getChildAt(0)).getCurrentTextColor() == a.text && !((android.widget.TextView) body.getChildAt(1)).getText().toString().contains("VPN"), "Recycling resets VPN styling on ordinary entries");
                });
                capture(a, "history");
                runOnMainSync(() -> ((android.widget.EditText) a.root.findViewWithTag("history-search")).setText("UniqueCity")); waitForIdleSync();
                check(a.historyList.getCount() == 1, "History search filters 1000 records");
                check(((android.widget.TextView) a.historyList.getChildAt(0).findViewWithTag("entry-number")).getText().toString().equals("501"), "Search keeps original row number");
                runOnMainSync(() -> ((android.widget.EditText) a.root.findViewWithTag("history-search")).setText("no-match-fixture")); waitForIdleSync();
                check(a.historyList.getCount() == 0, "Empty search results handled");
                runOnMainSync(() -> { a.session.result = null; a.page = "check"; a.render(); }); waitForIdleSync();
                check(shows(a.localContent, "192.0.2.10") && !a.session.busy, "Local IP visible without running an Internet lookup");
                runOnMainSync(() -> { a.session.localInfoSource = () -> LocalNetworkInfo.empty("Hors ligne"); a.updateNetworkStatus(); }); waitForIdleSync();
                check(!shows(a.localContent, "192.0.2.10") && shows(a.localContent, "Non disponible"), "Disconnected network clears stale local IP");
                runOnMainSync(() -> { a.session.localInfoSource = () -> tunnel; a.updateNetworkStatus(); }); waitForIdleSync();
                check(shows(a.localContent, "10.8.0.2") && shows(a.localContent, "tun0") && shows(a.localContent, "Non fournie"), "VPN UI shows tunnel IP and missing gateway explicitly");
                IpResult tall = IpResult.restore(ipv4.toJson());
                for (int i = 0; i < 30; i++) tall.isp += "\nFixture";
                runOnMainSync(() -> { a.session.localInfoSource = () -> wifi; a.session.result = tall; a.page = "check"; a.render(); }); waitForIdleSync();
                check(a.root.findViewWithTag("test") != null, "Result page");
                runOnMainSync(() -> a.scroll.scrollTo(0, 10000)); waitForIdleSync();
                int[] y = {0}; Object[] rootBefore = {null};
                runOnMainSync(() -> { y[0] = a.scroll.getScrollY(); rootBefore[0] = a.root; for (int i = 0; i < 50; i++) a.updateNetworkStatus(); }); waitForIdleSync();
                check(y[0] > 0 && a.root == rootBefore[0] && a.scroll.getScrollY() == y[0], "50 network notifications preserve view tree and scroll");
                List<InetAddress> updatedIps = Arrays.asList(ip("192.0.2.11"), ip("2001:db8::10"), ip("fe80::10"));
                LocalNetworkInfo updated = LocalNetworkInfo.create("Wi-Fi", "wlan0", false, updatedIps, localRoutes);
                runOnMainSync(() -> { a.session.localInfoSource = () -> updated; a.updateNetworkStatus(); }); waitForIdleSync();
                check(shows(a.localContent, "192.0.2.11") && !shows(a.localContent, "192.0.2.10") && a.root == rootBefore[0] && a.scroll.getScrollY() == y[0], "Local address changes update in place without resetting scroll");
                runOnMainSync(a::render); waitForIdleSync();
                check(a.scroll.getScrollY() == y[0], "Result redraw preserves scroll");
            } finally { runOnMainSync(() -> { if (a.colorDialog != null) a.colorDialog.dismiss(); a.session.prefs.edit().putString("theme", originalTheme).putString("accent", originalAccent).putString("history", originalHistory).commit(); a.session.localInfoSource = originalLocal; a.session.result = null; a.render(); }); }
            try {
                runOnMainSync(() -> { a.session.localInfoSource = () -> wifi; a.session.history.save(items); a.session.prefs.edit().putString("theme", "custom").commit(); a.page = "settings"; a.render(); }); waitForIdleSync();
                activity = switchLanguage(a, "en"); MainActivity english = activity;
                check(english.page.equals("settings") && shows(english.root, "Settings") && shows(english.content, "Language") && shows(english.content, "Appearance"), "English settings screen is localized after flag selection");
                check(english.session.history.read().size() == 1000 && english.session.prefs.getString("accent", "").equals(originalAccent), "Changing language keeps history and accent");
                check(AppLanguage.network(english, "Données mobiles · VPN actif").equals("Mobile data · VPN active"), "Previously recorded French network labels translate into English");
                check(english.getResources().getQuantityString(R.plurals.history_entries, 1, 1).equals("1 entry") && english.getResources().getQuantityString(R.plurals.history_entries, 2, 2).equals("2 entries"), "English history plural forms");
                check(AppLanguage.addressLabel(english, "Passerelle\nIPv4").equals("Gateway\nIPv4"), "Local network labels translate into English");
                IpResult german = IpResult.restore(ipv4.toJson()); german.countryCode = "DE";
                check(german.countryLabel(english).equals("Germany") && ipv4.shareText(english).contains("Approximate IP location"), "Country names and share text follow selected language");
                capture(english, "settings-en");
                runOnMainSync(() -> english.root.findViewWithTag("open-color-picker").performClick()); waitForIdleSync();
                check(shows(english.colorPicker, "Hue") && shows(english.colorPicker, "Brightness"), "Color picker is localized into English");
                captureView(english, english.colorDialog.getWindow().getDecorView(), "picker-en");
                runOnMainSync(() -> english.colorDialog.getButton(android.app.AlertDialog.BUTTON_NEGATIVE).performClick());
                LookupSession englishOffline = lookup(new IpRepository(url -> { throw new AssertionError("Offline must not query Internet"); }), () -> "", 500, ipv4);
                check(englishOffline.errorText().equals("No network available."), "Network errors follow English preference");
                runOnMainSync(() -> { english.page = "check"; english.session.result = ipv4; english.render(); }); waitForIdleSync();
                check(shows(english.root, "Public IP") && shows(english.root, "Test") && shows(english.localContent, "Gateway"), "IP page and local network are localized into English");
                capture(english, "ip-en");
                runOnMainSync(() -> { english.page = "history"; english.historyQuery = ""; english.render(); }); waitForIdleSync();
                check(shows(english.content, "Record") && shows(english.content, "Clear"), "History actions are localized into English");
                capture(english, "history-en");
                runOnMainSync(english::finish); waitForIdleSync();
                activity = (MainActivity) startActivitySync(new Intent(getTargetContext(), MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); MainActivity restarted = activity;
                check(AppLanguage.code(restarted).equals("en") && shows(restarted.root, "Settings"), "English preference survives a fresh Activity launch");
                runOnMainSync(() -> { restarted.session.localInfoSource = () -> wifi; restarted.page = "settings"; restarted.render(); }); waitForIdleSync();
                activity = switchLanguage(restarted, "fr"); MainActivity french = activity;
                check(shows(french.root, "Réglages") && shows(french.content, "Apparence") && AppLanguage.code(french).equals("fr"), "French flag restores French interface");
                check(englishOffline.errorText().equals("Aucun réseau disponible."), "Retained error text follows language change without a new lookup");
                check(french.session.history.read().size() == 1000 && french.session.prefs.getString("accent", "").equals(originalAccent), "Round-trip language switch keeps stored user data");
                capture(french, "settings-fr");
            } finally {
                MainActivity current = activity;
                runOnMainSync(() -> { if (current.colorDialog != null) current.colorDialog.dismiss(); current.session.prefs.edit().putString("language", originalLanguage).putString("theme", originalTheme).putString("accent", originalAccent).putString("history", originalHistory).commit(); });
            }
            result.putString("stream", "PASS: " + checks + " checks (French/English settings, accent, local network, errors, history, lifecycle, scroll)\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable e) { result.putString("stream", "FAIL after " + checks + " checks: " + e + "\n" + android.util.Log.getStackTraceString(e)); finish(Activity.RESULT_CANCELED, result); }
        finally { prefs.edit().clear().commit(); if (activity != null) { MainActivity a = activity; runOnMainSync(a::finish); } }
    }
}
