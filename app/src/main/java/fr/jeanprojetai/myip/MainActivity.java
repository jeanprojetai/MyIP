package fr.jeanprojetai.myip;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class MainActivity extends Activity {
    LookupSession session;
    LinearLayout root, content;
    ScrollView scroll;
    ListView historyList;
    TextView networkStatus;
    LinearLayout localContent;
    private String localFingerprint = "";
    AlertDialog colorDialog;
    AccentPicker colorPicker;
    String page = "check", renderedPage = "", historyQuery = "";
    private final Map<String, Integer> scrollPositions = new HashMap<>();
    int bg, card, text, muted, accent, line, onAccent, vpnColor;
    boolean light, night;
    private ConnectivityManager.NetworkCallback callback;

    @Override protected void attachBaseContext(Context base) { super.attachBaseContext(AppLanguage.context(base)); }

    @Override public void onCreate(Bundle state) {
        if (getSharedPreferences("myip", MODE_PRIVATE).getString("theme", "dark").equals("light")) setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        if (getSharedPreferences("myip", MODE_PRIVATE).getString("theme", "dark").equals("night")) setTheme(R.style.NightTheme);
        super.onCreate(state);
        session = (LookupSession) getLastNonConfigurationInstance();
        if (session == null) session = new LookupSession(getApplicationContext());
        if (state != null) {
            page = state.getString("page", "check"); historyQuery = state.getString("query", "");
            if (page.equals("themes")) page = "settings";
            for (String key : new String[]{"check", "settings"}) scrollPositions.put(key, state.getInt("scroll-" + key));
            if (session.result == null && state.getString("result") != null) {
                try { session.result = IpResult.restore(new org.json.JSONObject(state.getString("result"))); } catch (Exception ignored) { }
            }
        }
        session.listener = this::sessionChanged;
        callback = new ConnectivityManager.NetworkCallback() {
            @Override public void onAvailable(Network n) { changed(); }
            @Override public void onLost(Network n) { changed(); }
            @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities c) { changed(); }
            @Override public void onLinkPropertiesChanged(Network n, LinkProperties properties) { changed(); }
            void changed() { runOnUiThread(() -> { if (!isDestroyed()) updateNetworkStatus(); }); }
        };
        session.cm.registerDefaultNetworkCallback(callback);
        render();
    }
    void updateNetworkStatus() {
        if (networkStatus != null) {
            String status = session.networkLabel();
            if (!status.contentEquals(networkStatus.getText())) networkStatus.setText(status);
        }
        updateLocalNetwork();
    }
    private void sessionChanged() { if (page.equals("check") || page.equals("history")) render(); }
    private void saveScroll() { if (scroll != null) scrollPositions.put(renderedPage, scroll.getScrollY()); }
    @Override public Object onRetainNonConfigurationInstance() { session.listener = null; return session; }
    @Override protected void onSaveInstanceState(Bundle out) {
        saveScroll(); out.putString("page", page); out.putString("query", historyQuery);
        for (String key : scrollPositions.keySet()) out.putInt("scroll-" + key, scrollPositions.get(key));
        if (session.result != null) try { out.putString("result", session.result.toJson().toString()); } catch (Exception ignored) { }
        super.onSaveInstanceState(out);
    }
    @Override protected void onDestroy() {
        if (colorDialog != null) colorDialog.dismiss();
        session.cm.unregisterNetworkCallback(callback); session.listener = null;
        if (!isChangingConfigurations()) session.close(); super.onDestroy();
    }
    int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private String defaultAccent() { return String.format(Locale.US, "#%06X", getColor(R.color.brand_accent) & 0xFFFFFF); }
    private void palette() {
        String theme = session.prefs.getString("theme", "dark"); light = theme.equals("light"); night = theme.equals("night");
        int themeId = night ? R.style.NightTheme : light ? android.R.style.Theme_Material_Light_NoActionBar : R.style.AppTheme;
        android.content.res.Resources.Theme resolved = getResources().newTheme(); resolved.applyStyle(themeId, true); getTheme().setTo(resolved);
        bg = Color.parseColor(light ? "#F3F7F7" : theme.equals("oled") || night ? "#000000" : "#0E171C");
        card = Color.parseColor(light ? "#FFFFFF" : night ? "#000000" : theme.equals("oled") ? "#101212" : "#19252B");
        text = night ? getColor(R.color.night_red) : Color.parseColor(light ? "#142B30" : "#EDF5F4"); muted = Color.parseColor(night ? "#BA0000" : light ? "#52676B" : "#A4B6BC");
        line = Color.parseColor(night ? "#420000" : light ? "#D8E4E5" : "#2D3D44");
        accent = light ? Color.parseColor("#08765F") : night ? getColor(R.color.night_red) : getColor(R.color.brand_accent);
        if (theme.equals("custom")) try { accent = Color.parseColor(session.prefs.getString("accent", defaultAccent())); } catch (IllegalArgumentException ignored) { }
        vpnColor = accent;
        int darkInk = Color.parseColor("#08251D"); onAccent = night ? accent : contrast(accent, darkInk) >= contrast(accent, Color.WHITE) ? darkInk : Color.WHITE;
    }
    private GradientDrawable shape(int color, int radius, boolean border) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); if (border) d.setStroke(dp(1), line); return d;
    }
    private LinearLayout vertical() { LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL)); return v;
    }
    private void gap(LinearLayout parent, int height) { parent.addView(new View(this), new LinearLayout.LayoutParams(1, dp(height))); }
    private TextView paragraph(LinearLayout parent, String s) { TextView v = label(s, 13, muted, false); parent.addView(v); return v; }
    private Button button(String title, boolean primary, Runnable action) {
        Button b = new Button(this); b.setText(title); b.setTextSize(14); b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL)); b.setTextColor(primary ? onAccent : text);
        b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48)); b.setPadding(dp(12), dp(6), dp(12), dp(6));
        GradientDrawable background = shape(night ? bg : primary ? accent : card, 10, !primary);
        if (night && primary) background.setStroke(dp(2), accent);
        b.setBackground(background); b.setOnClickListener(v -> action.run()); return b;
    }
    private LinearLayout panel(LinearLayout parent) {
        LinearLayout p = vertical(); p.setPadding(dp(14), dp(14), dp(14), dp(14)); p.setBackground(shape(card, 12, true));
        parent.addView(p, new LinearLayout.LayoutParams(-1, -2)); return p;
    }
    void render() {
        saveScroll();
        int first = historyList == null ? 0 : historyList.getFirstVisiblePosition();
        int top = historyList == null || historyList.getChildCount() == 0 ? 0 : historyList.getChildAt(0).getTop();
        scroll = null; historyList = null; networkStatus = null; localContent = null; localFingerprint = ""; palette();
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(bg));
        getWindow().getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
        root = vertical(); root.setBackgroundColor(bg);
        if (android.os.Build.VERSION.SDK_INT >= 30) root.setOnApplyWindowInsetsListener((v, insets) -> {
            android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, insets.getInsets(WindowInsets.Type.ime()).bottom)); return insets;
        }); else root.setFitsSystemWindows(true);
        setContentView(root); root.requestApplyInsets();
        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL); header.setPadding(dp(16), dp(6), dp(16), dp(6));
        BrandView logo = new BrandView(this, night); logo.setBackground(shape(night ? bg : Color.parseColor("#10272B"), 8, false)); header.addView(logo, new LinearLayout.LayoutParams(dp(32), dp(32)));
        TextView brand = label("MyIP", 20, text, true); brand.setPadding(dp(10), 0, 0, 0); header.addView(brand); root.addView(header);
        content = vertical(); content.setPadding(dp(16), dp(10), dp(16), dp(12)); content.setFocusableInTouchMode(true);
        if (page.equals("history")) {
            root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1)); historyPage();
            if (renderedPage.equals(page) && historyList != null) historyList.setSelectionFromTop(first, top);
        } else {
            scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setClipToPadding(false);
            scroll.addView(content); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
            if (page.equals("settings")) settingsPage(); else checkPage();
            ScrollView current = scroll; int y = scrollPositions.getOrDefault(page, 0);
            current.post(() -> { if (scroll == current) current.scrollTo(0, y); });
        }
        renderedPage = page;
        LinearLayout nav = new LinearLayout(this); nav.setPadding(dp(10), dp(6), dp(10), dp(6));
        String[] keys = {"check", "history", "settings"}; String[] titles = {getString(R.string.nav_ip), getString(R.string.nav_history), getString(R.string.nav_settings)};
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i]; Button b = button(titles[i], page.equals(key), () -> { if (!page.equals(key)) { page = key; render(); } });
            b.setTag("nav-" + key); b.setTextSize(13); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.setMargins(dp(3), 0, dp(3), 0); nav.addView(b, lp);
        }
        root.addView(nav);
    }
    private String date(long time) { return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT, AppLanguage.locale(this)).format(new Date(time)); }
    private void checkPage() {
        networkStatus = label(session.networkLabel(), 13, muted, false); content.addView(networkStatus); gap(content, 10);
        IpResult r = session.result; LinearLayout hero = panel(content);
        hero.addView(label(getString(R.string.public_ip) + (r == null ? "" : " · " + r.family()), 13, muted, false)); gap(hero, 8);
        TextView ip = label(r == null ? "—" : r.ip, r != null && r.ip.length() > 20 ? 22 : 28, text, true);
        ip.setTypeface(Typeface.MONOSPACE); if (r != null) ip.setTextIsSelectable(true); hero.addView(ip);
        if (r != null) { gap(hero, 6); paragraph(hero, date(r.timestamp)); }
        gap(hero, 12); Button test = button(getString(session.busy ? R.string.testing : R.string.test), true, session::start);
        test.setTextSize(18); test.setTypeface(Typeface.DEFAULT, Typeface.BOLD); test.setMinHeight(dp(56)); test.setMinimumHeight(dp(56));
        test.setTag("test"); test.setEnabled(!session.busy); if (session.busy) test.setAlpha(.65f); hero.addView(test, new LinearLayout.LayoutParams(-1, -2));
        if (!session.error.isEmpty()) {
            gap(content, 10); TextView error = label(session.errorText(), 14, text, false); error.setTag("error"); content.addView(error);
            if (r != null) paragraph(content, getString(R.string.previous_result_kept));
        }
        if (r != null) {
            gap(content, 10); LinearLayout actions = new LinearLayout(this);
            Button copy = button(getString(R.string.copy), false, () -> copy(r.ip)), share = button(getString(R.string.share), false, () -> share(r));
            LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, -2, 1); a.setMargins(0, 0, dp(4), 0); actions.addView(copy, a);
            LinearLayout.LayoutParams b = new LinearLayout.LayoutParams(0, -2, 1); b.setMargins(dp(4), 0, 0, 0); actions.addView(share, b); content.addView(actions);
        }
        if (r == null) { gap(content, 12); localDetails(panel(content)); return; }
        gap(content, 12); LinearLayout location = panel(content); location.addView(label(getString(R.string.location_title), 13, muted, false)); gap(location, 8);
        location.addView(label(r.place(this), 20, text, true)); if (!r.countryLabel(this).isEmpty()) { gap(location, 4); location.addView(label(r.countryLabel(this), 15, text, false)); }
        if (r.hasLocation()) { gap(location, 8); paragraph(location, String.format(Locale.US, "%.4f, %.4f", r.latitude, r.longitude)); gap(location, 10); location.addView(button(getString(R.string.map), false, () -> map(r))); }
        gap(content, 12); LinearLayout details = panel(content); details.addView(label(getString(R.string.network_details), 17, text, true)); gap(details, 10);
        detail(details, getString(R.string.provider), empty(r.isp)); detail(details, "ASN", empty(r.asn)); detail(details, getString(R.string.connection), empty(AppLanguage.network(this, r.network)));
        detail(details, getString(R.string.timezone), empty(r.timezone)); detail(details, getString(R.string.lookup_time), String.format(AppLanguage.locale(this), "%.2f s", r.elapsed / 1000.0)); detail(details, getString(R.string.source), r.source);
        gap(details, 12); localDetails(details);
    }
    private void localDetails(LinearLayout parent) {
        parent.addView(label(getString(R.string.active_network), 17, text, true)); gap(parent, 8);
        localContent = vertical(); localContent.setTag("local-network"); parent.addView(localContent); updateLocalNetwork();
    }
    void updateLocalNetwork() {
        if (localContent == null) return;
        LocalNetworkInfo info = session.localInfoSource.get(); String fingerprint = info.fingerprint();
        if (fingerprint.equals(localFingerprint)) return;
        localFingerprint = fingerprint; localContent.removeAllViews();
        detail(localContent, getString(R.string.connection), AppLanguage.network(this, info.network));
        if (!info.iface.isEmpty()) detail(localContent, getString(R.string.network_interface), info.iface);
        if (info.addresses.isEmpty()) detail(localContent, getString(R.string.local_ip), getString(R.string.unavailable));
        for (LocalNetworkInfo.Address address : info.addresses) localAddress(address);
        if (info.gateways.isEmpty()) detail(localContent, getString(R.string.gateway), getString(R.string.not_provided));
        for (LocalNetworkInfo.Address address : info.gateways) localAddress(address);
    }
    private void localAddress(LocalNetworkInfo.Address address) {
        LinearLayout row = new LinearLayout(this); row.setGravity(Gravity.CENTER_VERTICAL); row.setMinimumHeight(dp(48));
        String title = AppLanguage.addressLabel(this, address.label);
        row.addView(label(title, 12, muted, false), new LinearLayout.LayoutParams(dp(86), -2));
        TextView value = label(address.value, 13, text, false); value.setTypeface(Typeface.MONOSPACE); value.setTextIsSelectable(true); row.addView(value, new LinearLayout.LayoutParams(0, -2, 1));
        Button copy = button("⧉", false, () -> copy(address.value)); copy.setTextSize(18); copy.setContentDescription(getString(R.string.copy_address, title.replace('\n', ' '), address.value));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(48), dp(48)); params.setMargins(dp(8), 0, 0, 0); row.addView(copy, params); localContent.addView(row);
    }
    private String empty(String s) { return s.isEmpty() ? "—" : s; }
    private void detail(LinearLayout parent, String title, String value) {
        LinearLayout row = new LinearLayout(this); row.setPadding(0, dp(6), 0, dp(6));
        row.addView(label(title, 13, muted, false), new LinearLayout.LayoutParams(dp(86), -2));
        TextView t = label(value, 14, text, false); t.setTextIsSelectable(true); row.addView(t, new LinearLayout.LayoutParams(0, -2, 1)); parent.addView(row);
    }
    private void copy(String value) {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText(getString(R.string.ip_address), value)); if (android.os.Build.VERSION.SDK_INT < 33) toast(getString(R.string.ip_copied));
    }
    private void share(IpResult r) { if (!ExternalActions.share(r, this, this::startActivity)) toast(getString(R.string.no_share_app)); }
    private void map(IpResult r) { if (!ExternalActions.map(r, this::startActivity)) toast(getString(R.string.no_map_app)); }

    private void historyPage() {
        List<IpResult> items = session.history.read();
        LinearLayout toolbar = new LinearLayout(this); toolbar.setGravity(Gravity.CENTER_VERTICAL);
        Switch record = new Switch(this); record.setText(R.string.record_history); record.setTextColor(text); record.setTextSize(14); record.setMinHeight(dp(48)); record.setChecked(session.prefs.getBoolean("record", true));
        if (night) {
            record.setThumbTintList(android.content.res.ColorStateList.valueOf(accent));
            record.setTrackTintList(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}}, new int[]{Color.rgb(100, 0, 0), line}));
        }
        record.setSwitchPadding(dp(8));
        record.setOnCheckedChangeListener((v, checked) -> session.prefs.edit().putBoolean("record", checked).apply()); toolbar.addView(record, new LinearLayout.LayoutParams(-2, -2));
        toolbar.addView(new View(this), new LinearLayout.LayoutParams(dp(12), 1, 1));
        if (!items.isEmpty()) toolbar.addView(button(getString(R.string.clear), false, () -> new AlertDialog.Builder(this).setTitle(R.string.clear_history_title)
            .setMessage(getResources().getQuantityString(R.plurals.history_entries, items.size(), items.size())).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.clear, (d, w) -> { if (!session.history.clear()) toast(getString(R.string.delete_failed)); render(); }).show()));
        content.addView(toolbar);
        if (items.isEmpty()) { gap(content, 14); paragraph(content, getString(R.string.history_empty)); return; }
        EditText search = new EditText(this); search.setSingleLine(true); search.setTextColor(text); search.setHintTextColor(muted); search.setTextSize(14);
        search.setHint(R.string.history_search_hint); search.setContentDescription(getString(R.string.history_search_description)); search.setTag("history-search"); search.setText(historyQuery);
        search.setInputType(android.text.InputType.TYPE_CLASS_TEXT); content.addView(search);
        TextView count = label("", 12, muted, false); count.setPadding(0, dp(4), 0, dp(4)); content.addView(count);
        historyList = new ListView(this); historyList.setTag("history-list"); historyList.setDivider(new android.graphics.drawable.ColorDrawable(line)); historyList.setDividerHeight(dp(1));
        historyList.setFastScrollEnabled(true); historyList.setBackgroundColor(bg); historyList.setEmptyView(null);
        HistoryAdapter adapter = new HistoryAdapter(items, count); historyList.setAdapter(adapter);
        historyList.setOnItemClickListener((parent, v, position, id) -> historyDetails(adapter.visible.get(position)));
        content.addView(historyList, new LinearLayout.LayoutParams(-1, 0, 1)); adapter.filter(historyQuery);
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { historyQuery = s.toString(); adapter.filter(historyQuery); }
            @Override public void afterTextChanged(Editable e) { }
        });
    }
    final class HistoryAdapter extends BaseAdapter {
        final List<IpResult> all, visible = new ArrayList<>(); final TextView count;
        final List<Integer> numbers = new ArrayList<>();
        HistoryAdapter(List<IpResult> all, TextView count) { this.all = all; this.count = count; }
        void filter(String query) {
            String q = query.trim().toLowerCase(Locale.ROOT); visible.clear(); numbers.clear();
            for (int i = 0; i < all.size(); i++) {
                IpResult r = all.get(i);
                if (q.isEmpty() || (r.ip + " " + r.city + " " + r.region + " " + r.countryLabel(MainActivity.this) + " " + r.isp).toLowerCase(Locale.ROOT).contains(q)) { visible.add(r); numbers.add(i + 1); }
            }
            count.setText(getString(R.string.history_count, visible.size(), all.size(), HistoryStore.LIMIT)); notifyDataSetChanged();
        }
        @Override public int getCount() { return visible.size(); }
        @Override public IpResult getItem(int position) { return visible.get(position); }
        @Override public long getItemId(int position) { return visible.get(position).timestamp; }
        @Override public View getView(int position, View recycled, ViewGroup parent) {
            LinearLayout row;
            if (recycled == null) {
                row = new LinearLayout(MainActivity.this); row.setPadding(dp(4), dp(10), dp(4), dp(10)); row.setMinimumHeight(dp(64)); row.setGravity(Gravity.CENTER_VERTICAL);
                TextView number = label("", 12, muted, false); number.setTag("entry-number"); row.addView(number, new LinearLayout.LayoutParams(dp(48), -2));
                LinearLayout entry = vertical(); row.addView(entry, new LinearLayout.LayoutParams(0, -2, 1));
                TextView ip = label("", 16, text, true); ip.setTypeface(Typeface.MONOSPACE); entry.addView(ip);
                TextView meta = label("", 12, muted, false); meta.setPadding(0, dp(4), 0, 0); entry.addView(meta);
            } else row = (LinearLayout) recycled;
            IpResult r = getItem(position); ((TextView) row.getChildAt(0)).setText(String.valueOf(numbers.get(position)));
            boolean filled = r.vpn && contrast(vpnColor, bg) < 3;
            int vpnInk = filled ? onAccent : vpnColor;
            row.setBackgroundColor(filled ? vpnColor : Color.TRANSPARENT);
            ((TextView) row.getChildAt(0)).setTextColor(r.vpn ? vpnInk : muted);
            LinearLayout entry = (LinearLayout) row.getChildAt(1); TextView ip = (TextView) entry.getChildAt(0), meta = (TextView) entry.getChildAt(1);
            ip.setText(r.ip); ip.setTextColor(r.vpn ? vpnInk : text); meta.setTextColor(r.vpn ? vpnInk : muted);
            meta.setText(date(r.timestamp) + " · " + (r.city.isEmpty() ? empty(r.countryLabel(MainActivity.this)) : r.city) + (r.vpn ? " · VPN" : "")); return row;
        }
    }
    private void historyDetails(IpResult r) {
        new AlertDialog.Builder(this).setTitle(r.ip).setItems(new String[]{getString(R.string.details), getString(R.string.copy), getString(R.string.share), getString(R.string.delete)}, (dialog, which) -> {
            switch (which) {
                case 0:
                    AlertDialog.Builder details = new AlertDialog.Builder(this).setTitle(date(r.timestamp))
                        .setMessage(r.shareText(this) + "\n" + AppLanguage.network(this, r.network) + "\n" + empty(r.asn) + " · " + empty(r.timezone)).setPositiveButton(R.string.close, null);
                    if (r.hasLocation()) details.setNeutralButton(R.string.map, (d, w) -> map(r)); details.show(); break;
                case 1: copy(r.ip); break;
                case 2: share(r); break;
                case 3: new AlertDialog.Builder(this).setTitle(R.string.delete_entry_title).setMessage(r.ip + " · " + date(r.timestamp)).setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete, (d, w) -> { if (!session.history.remove(r.timestamp)) toast(getString(R.string.delete_failed)); render(); }).show(); break;
            }
        }).show();
    }
    private void settingsPage() {
        content.addView(label(getString(R.string.language), 18, text, true)); gap(content, 10);
        LinearLayout languages = new LinearLayout(this);
        String code = AppLanguage.code(this);
        Button french = button(night ? "Français" : getString(R.string.language_fr), code.equals("fr"), () -> changeLanguage("fr")); french.setTag("language-fr"); french.setContentDescription("Français");
        Button english = button(night ? "English" : getString(R.string.language_en), code.equals("en"), () -> changeLanguage("en")); english.setTag("language-en"); english.setContentDescription("English");
        LinearLayout.LayoutParams frParams = new LinearLayout.LayoutParams(0, -2, 1); frParams.setMargins(0, 0, dp(4), 0); languages.addView(french, frParams);
        LinearLayout.LayoutParams enParams = new LinearLayout.LayoutParams(0, -2, 1); enParams.setMargins(dp(4), 0, 0, 0); languages.addView(english, enParams); content.addView(languages);
        gap(content, 20); content.addView(label(getString(R.string.appearance), 18, text, true)); gap(content, 12);
        String selected = session.prefs.getString("theme", "dark"); String[] keys = {"light", "dark", "oled", "night", "custom"}; String[] titles = {getString(R.string.theme_light), getString(R.string.theme_dark), getString(R.string.theme_oled), getString(R.string.theme_night), getString(R.string.theme_custom)};
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i]; Button choice = button((selected.equals(key) ? "✓  " : "") + titles[i], selected.equals(key), () -> { session.prefs.edit().putString("theme", key).apply(); render(); });
            choice.setTag("theme-" + key); content.addView(choice, new LinearLayout.LayoutParams(-1, -2)); gap(content, 8);
        }
        if (selected.equals("custom")) {
            gap(content, 6);
            EditText field = new EditText(this); field.setSingleLine(true); field.setTextColor(text); field.setHintTextColor(muted); field.setText(session.prefs.getString("accent", defaultAccent())); field.setContentDescription(getString(R.string.accent_hex_description));
            field.setTag("accent-hex");
            Button picker = button(getString(R.string.choose_color), false, () -> openColorPicker(field)); picker.setTag("open-color-picker"); content.addView(picker, new LinearLayout.LayoutParams(-1, -2)); gap(content, 8);
            paragraph(content, getString(R.string.accent_format));
            field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS); content.addView(field); gap(content, 8);
            Button apply = button(getString(R.string.apply), true, () -> {
                String value = field.getText().toString().trim(); if (!value.matches("#[0-9a-fA-F]{6}")) { field.setError(getString(R.string.hex_format_error)); return; }
                session.prefs.edit().putString("accent", value).apply(); render();
            }); apply.setTag("apply-accent"); content.addView(apply);
        }
        gap(content, 16); content.addView(button(getString(R.string.about), false, () -> new AlertDialog.Builder(this).setTitle("MyIP " + getString(R.string.app_version))
            .setMessage(R.string.about_text).setPositiveButton(R.string.close, null).show()));
        gap(content, 10); TextView version = label(getString(R.string.version_label, getString(R.string.app_version)), 13, muted, false);
        version.setTag("app-version"); version.setGravity(Gravity.CENTER); content.addView(version, new LinearLayout.LayoutParams(-1, -2));
    }
    void changeLanguage(String code) {
        if ((!code.equals("fr") && !code.equals("en")) || AppLanguage.code(this).equals(code)) return;
        session.prefs.edit().putString("language", code).apply(); recreate();
    }
    private void openColorPicker(EditText field) {
        if (colorDialog != null && colorDialog.isShowing()) return;
        String current = field.getText().toString().trim(); int initial = current.matches("#[0-9a-fA-F]{6}") ? Color.parseColor(current) : accent;
        AccentPicker picker = new AccentPicker(this, initial, text); colorPicker = picker;
        ScrollView container = new ScrollView(this); container.addView(picker);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(R.string.accent_color).setView(container).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.apply, null).create();
        colorDialog = dialog; dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            session.prefs.edit().putString("accent", picker.hex()).apply(); dialog.dismiss(); render();
        });
    }
    static double contrast(int a, int b) { double x = Color.luminance(a), y = Color.luminance(b); return (Math.max(x, y) + .05) / (Math.min(x, y) + .05); }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); }
}
