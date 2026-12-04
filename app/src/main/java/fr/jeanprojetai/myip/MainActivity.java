package fr.jeanprojetai.myip;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.DateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    LookupSession session;
    LinearLayout root, content;
    String page = "check";
    int bg, card, text, muted, accent, line, onAccent;
    boolean light;
    private ConnectivityManager.NetworkCallback callback;

    @Override public void onCreate(Bundle state) {
        if (getSharedPreferences("myip", MODE_PRIVATE).getString("theme", "dark").equals("light")) setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);
        session = (LookupSession) getLastNonConfigurationInstance();
        if (session == null) session = new LookupSession(getApplicationContext());
        if (state != null) {
            page = state.getString("page", "check");
            if (session.result == null && state.getString("result") != null) {
                try { session.result = IpResult.restore(new org.json.JSONObject(state.getString("result"))); } catch (Exception ignored) { }
            }
        }
        session.listener = this::render;
        callback = new ConnectivityManager.NetworkCallback() {
            @Override public void onAvailable(Network n) { changed(); }
            @Override public void onLost(Network n) { changed(); }
            @Override public void onCapabilitiesChanged(Network n, NetworkCapabilities c) { changed(); }
            void changed() { runOnUiThread(() -> { if (!isDestroyed() && page.equals("check")) render(); }); }
        };
        session.cm.registerDefaultNetworkCallback(callback);
        render();
    }
    @Override public Object onRetainNonConfigurationInstance() { session.listener = null; return session; }
    @Override protected void onSaveInstanceState(Bundle out) {
        out.putString("page", page);
        if (session.result != null) try { out.putString("result", session.result.toJson().toString()); } catch (Exception ignored) { }
        super.onSaveInstanceState(out);
    }
    @Override protected void onDestroy() {
        session.cm.unregisterNetworkCallback(callback);
        session.listener = null;
        if (!isChangingConfigurations()) session.close();
        super.onDestroy();
    }
    int dp(float n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private void palette() {
        String theme = session.prefs.getString("theme", "dark");
        light = theme.equals("light");
        setTheme(light ? android.R.style.Theme_Material_Light_NoActionBar : R.style.AppTheme);
        bg = Color.parseColor(light ? "#F3F7F7" : theme.equals("oled") ? "#000000" : theme.equals("night") ? "#101324" : "#0E171C");
        card = Color.parseColor(light ? "#FFFFFF" : theme.equals("oled") ? "#101212" : theme.equals("night") ? "#1B2036" : "#19252B");
        text = Color.parseColor(light ? "#142B30" : "#EDF5F4");
        muted = Color.parseColor(light ? "#52676B" : "#A4B6BC");
        line = Color.parseColor(light ? "#D8E4E5" : "#2D3D44");
        accent = Color.parseColor(light ? "#08765F" : theme.equals("night") ? "#C1B4FF" : "#60E2C1");
        if (theme.equals("custom")) {
            try { accent = Color.parseColor(session.prefs.getString("accent", "#60E2C1")); } catch (IllegalArgumentException ignored) { }
        }
        int darkInk = Color.parseColor("#08251D");
        onAccent = contrast(accent, darkInk) >= contrast(accent, Color.WHITE) ? darkInk : Color.WHITE;
    }
    private GradientDrawable shape(int color, int radius, boolean border) {
        GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius));
        if (border) d.setStroke(dp(1), line); return d;
    }
    private LinearLayout vertical() { LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    private TextView label(String s, int size, int color, boolean bold) {
        TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        v.setLineSpacing(dp(2), 1); return v;
    }
    private void gap(LinearLayout parent, int height) { View v = new View(this); parent.addView(v, new LinearLayout.LayoutParams(1, dp(height))); }
    private TextView paragraph(LinearLayout parent, String s) { TextView v = label(s, 14, muted, false); parent.addView(v); return v; }
    private Button button(String title, boolean primary, Runnable action) {
        Button b = new Button(this); b.setText(title); b.setTextSize(14); b.setAllCaps(false);
        b.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        b.setTextColor(primary ? onAccent : text); b.setMinHeight(dp(50)); b.setMinimumHeight(dp(50));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setBackground(shape(primary ? accent : card, 16, !primary));
        b.setOnClickListener(v -> action.run()); return b;
    }
    private LinearLayout panel(LinearLayout parent) {
        LinearLayout p = vertical(); p.setPadding(dp(20), dp(20), dp(20), dp(20)); p.setBackground(shape(card, 24, true));
        parent.addView(p, new LinearLayout.LayoutParams(-1, -2)); return p;
    }
    void render() {
        palette();
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        getWindow().setStatusBarColor(bg); getWindow().setNavigationBarColor(bg);
        getWindow().getDecorView().setSystemUiVisibility(light ? View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
        root = vertical(); root.setBackgroundColor(bg);
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
            });
        } else root.setFitsSystemWindows(true);
        setContentView(root); root.requestApplyInsets();

        LinearLayout header = new LinearLayout(this); header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(22), dp(8), dp(22), dp(8));
        BrandView logo = new BrandView(this);
        logo.setBackground(shape(Color.parseColor("#10272B"), 15, false));
        header.addView(logo, new LinearLayout.LayoutParams(dp(46), dp(46)));
        LinearLayout brand = vertical(); brand.setPadding(dp(12), 0, 0, 0);
        brand.addView(label("MyIP", 24, text, true)); brand.addView(label("Votre connexion, en un regard.", 12, muted, false));
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1)); root.addView(header);

        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true); scroll.setClipToPadding(false);
        content = vertical(); content.setPadding(dp(22), dp(18), dp(22), dp(24));
        scroll.addView(content); root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        switch (page) { case "history": historyPage(); break; case "themes": themePage(); break; default: checkPage(); }
        LinearLayout nav = new LinearLayout(this); nav.setPadding(dp(12), dp(8), dp(12), dp(10));
        String[] keys = {"check", "history", "themes"}; String[] titles = {"◎  Vérifier", "◷  Historique", "◐  Apparence"};
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i]; Button b = button(titles[i], page.equals(key), () -> { page = key; render(); });
            b.setTextSize(12); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1); lp.setMargins(dp(3), 0, dp(3), 0); nav.addView(b, lp);
        }
        root.addView(nav);
    }
    private void heading(String eyebrow, String title, String subtitle) {
        content.addView(label(eyebrow, 11, muted, true)); gap(content, 7);
        content.addView(label(title, 30, text, true)); gap(content, 6);
        paragraph(content, subtitle); gap(content, 24);
    }
    private String date(long time) { return DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.MEDIUM, Locale.FRENCH).format(new Date(time)); }
    private void checkPage() {
        heading("RÉSEAU PUBLIC", "Où êtes-vous en ligne ?", "Un test pour connaître l’adresse visible sur Internet.");
        TextView status = label("●  " + session.networkLabel(), 13, muted, true); content.addView(status); gap(content, 16);
        IpResult r = session.result;
        LinearLayout hero = panel(content);
        hero.addView(label(r == null ? "VOTRE ADRESSE IP" : "DERNIÈRE MESURE  ·  " + r.family(), 11, muted, true)); gap(hero, 12);
        TextView ip = label(r == null ? "À vous de tester." : r.ip, r != null && r.ip.length() > 20 ? 23 : 30, text, true);
        if (r != null) { ip.setTypeface(Typeface.MONOSPACE); ip.setTextIsSelectable(true); }
        hero.addView(ip); gap(hero, 10);
        hero.addView(label(r == null ? "Votre IP publique apparaîtra ici." : date(r.timestamp), 12, muted, false));
        gap(hero, 22);
        Button test = button(session.busy ? "Vérification en cours…" : r == null ? "Tester ma connexion  ↗" : "Tester à nouveau  ↻", true, session::start);
        test.setTag("test"); test.setEnabled(!session.busy); if (session.busy) test.setAlpha(0.65f);
        hero.addView(test, new LinearLayout.LayoutParams(-1, -2));
        if (session.busy) { gap(hero, 10); paragraph(hero, "Recherche sécurisée · 20 secondes maximum"); }
        if (!session.error.isEmpty()) {
            gap(content, 14); LinearLayout error = panel(content); error.addView(label("Test non abouti", 16, text, true)); gap(error, 7); paragraph(error, session.error);
            if (r != null) { gap(error, 7); paragraph(error, "La dernière mesure reste affichée ci-dessus."); }
        }
        if (r != null) {
            gap(content, 18);
            LinearLayout actions = new LinearLayout(this);
            Button copy = button("Copier l’IP", false, () -> copy(r.ip));
            Button share = button("Partager", false, () -> share(r));
            LinearLayout.LayoutParams a = new LinearLayout.LayoutParams(0, -2, 1); a.setMargins(0, 0, dp(6), 0); actions.addView(copy, a);
            LinearLayout.LayoutParams b = new LinearLayout.LayoutParams(0, -2, 1); b.setMargins(dp(6), 0, 0, 0); actions.addView(share, b); content.addView(actions);
            gap(content, 20); locationCard(content, r);
            gap(content, 18); LinearLayout details = panel(content);
            details.addView(label("Détails du réseau", 18, text, true)); gap(details, 14);
            detail(details, "Opérateur", empty(r.isp)); detail(details, "Réseau ASN", empty(r.asn));
            detail(details, "Connexion au test", r.network); detail(details, "Fuseau de l’IP", empty(r.timezone));
            detail(details, "Temps de recherche", String.format(Locale.FRENCH, "%.2f s", r.elapsed / 1000.0));
            detail(details, "Source", r.source);
        } else {
            gap(content, 22); LinearLayout info = panel(content);
            info.addView(label("Votre point de sortie sur Internet", 18, text, true)); gap(info, 10);
            paragraph(info, "Ville, pays et opérateur : découvrez ce que votre adresse IP révèle. Avec un VPN, le résultat correspond normalement à son serveur de sortie.");
        }
        gap(content, 22);
        paragraph(content, "Localisation IP approximative, sans accès au GPS. Aucun test automatique. Historique conservé uniquement sur cet appareil.");
        gap(content, 10);
        Button privacy = button("Confidentialité et sources", false, this::privacy); content.addView(privacy);
    }
    private String empty(String s) { return s.isEmpty() ? "Non disponible" : s; }
    private void detail(LinearLayout parent, String title, String value) {
        parent.addView(label(title, 11, muted, false)); gap(parent, 3);
        TextView t = label(value, 14, text, false); t.setTextIsSelectable(true); parent.addView(t); gap(parent, 13);
    }
    private void locationCard(LinearLayout parent, IpResult r) {
        LinearLayout p = panel(parent);
        p.addView(label("◎  EMPLACEMENT DE L’IP", 11, muted, true)); gap(p, 12);
        p.addView(label(r.place(), 22, text, true)); gap(p, 5);
        if (!r.countryLabel().isEmpty()) p.addView(label(r.countryLabel(), 16, text, false));
        gap(p, 12); paragraph(p, "Estimation du fournisseur, parfois éloignée de votre position réelle.");
        if (r.hasLocation()) {
            gap(p, 14); p.addView(label(String.format(Locale.US, "%.4f°  /  %.4f°", r.latitude, r.longitude), 12, muted, false)); gap(p, 12);
            p.addView(button("Ouvrir sur une carte  ↗", false, () -> map(r)));
        }
    }
    private void copy(String value) {
        getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Adresse IP", value));
        if (android.os.Build.VERSION.SDK_INT < 33) toast("Adresse IP copiée");
    }
    private void share(IpResult r) {
        startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, r.shareText()), "Partager la mesure"));
    }
    private void map(IpResult r) {
        String coordinates = String.format(Locale.US, "%f,%f", r.latitude, r.longitude);
        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:" + coordinates + "?q=" + Uri.encode(coordinates + " (Emplacement approximatif de l’IP)")))); }
        catch (android.content.ActivityNotFoundException e) {
            try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/?mlat=" + r.latitude + "&mlon=" + r.longitude + "#map=11/" + r.latitude + "/" + r.longitude))); }
            catch (android.content.ActivityNotFoundException ignored) { toast("Aucune application de carte ni navigateur disponible"); }
        }
    }
    private void historyPage() {
        List<IpResult> items = session.history.read();
        heading("JOURNAL LOCAL", "Vos dernières connexions", "Jusqu’à 100 mesures, de la plus récente à la plus ancienne.");
        Switch record = new Switch(this); record.setText("Enregistrer les prochains tests"); record.setTextSize(14); record.setTextColor(text);
        record.setMinHeight(dp(52)); record.setChecked(session.prefs.getBoolean("record", true));
        record.setOnCheckedChangeListener((v, checked) -> session.prefs.edit().putBoolean("record", checked).apply()); content.addView(record);
        gap(content, 12);
        if (items.isEmpty()) {
            LinearLayout empty = panel(content); empty.addView(label("Le début de votre journal", 21, text, true)); gap(empty, 10);
            paragraph(empty, "Vos tests apparaîtront ici. Vous pourrez les consulter et les supprimer à tout moment."); gap(empty, 18);
            empty.addView(button("Faire un test", true, () -> { page = "check"; render(); })); return;
        }
        content.addView(button("Tout effacer (" + items.size() + ")", false, () -> new AlertDialog.Builder(this).setTitle("Effacer l’historique ?")
            .setMessage("Les mesures enregistrées sur cet appareil seront supprimées.").setNegativeButton("Annuler", null)
            .setPositiveButton("Tout effacer", (d, w) -> { if (!session.history.clear()) toast("Suppression impossible"); render(); }).show()));
        gap(content, 18);
        for (IpResult r : items) {
            LinearLayout row = panel(content); row.addView(label(date(r.timestamp) + " · " + r.family(), 11, muted, false)); gap(row, 8);
            TextView ip = label(r.ip, 20, text, true); ip.setTypeface(Typeface.MONOSPACE); row.addView(ip); gap(row, 6);
            paragraph(row, r.place() + (r.countryLabel().isEmpty() ? "" : " · " + r.countryLabel())); gap(row, 5); paragraph(row, r.network);
            gap(row, 12); row.addView(button("Détails et actions", false, () -> historyDetails(r)));
            gap(content, 12);
        }
    }
    private void historyDetails(IpResult r) {
        new AlertDialog.Builder(this).setTitle(r.ip).setItems(new String[]{"Copier l’IP", "Partager", "Afficher la mesure", "Supprimer cette mesure"}, (dialog, which) -> {
            switch (which) {
                case 0: copy(r.ip); break;
                case 1: share(r); break;
                case 2: new AlertDialog.Builder(this).setTitle("Mesure du " + date(r.timestamp)).setMessage(r.shareText())
                    .setPositiveButton("Fermer", null).setNeutralButton(r.hasLocation() ? "Carte" : "", (d, w) -> { if (r.hasLocation()) map(r); }).show(); break;
                case 3: new AlertDialog.Builder(this).setTitle("Supprimer cette mesure ?").setMessage(r.ip + " · " + date(r.timestamp))
                    .setNegativeButton("Annuler", null).setPositiveButton("Supprimer", (d, w) -> { if (!session.history.remove(r.timestamp)) toast("Suppression impossible"); render(); }).show(); break;
            }
        }).show();
    }
    private void themePage() {
        heading("À VOTRE IMAGE", "Le bon ton, pour vous.", "Choisissez votre ambiance. Elle sera conservée au prochain lancement.");
        String selected = session.prefs.getString("theme", "dark");
        String[] keys = {"light", "dark", "oled", "night", "custom"};
        String[] titles = {"Clair", "Sombre", "OLED", "Nuit", "Personnalisé"};
        String[] desc = {"Blanc doux, en pleine lumière", "Ardoise et menthe, tout simplement", "Noir pur, pour votre écran AMOLED", "Bleu profond et lavande", "Votre propre couleur d’accent"};
        for (int i = 0; i < keys.length; i++) {
            String key = keys[i]; LinearLayout p = panel(content);
            Button choice = button((selected.equals(key) ? "✓  " : "") + titles[i], selected.equals(key), () -> { session.prefs.edit().putString("theme", key).apply(); render(); });
            choice.setTag("theme-" + key); p.addView(choice); gap(p, 8); paragraph(p, desc[i]); gap(content, 12);
        }
        if (selected.equals("custom")) {
            LinearLayout p = panel(content); p.addView(label("Couleur d’accent", 18, text, true)); gap(p, 8);
            paragraph(p, "Format hexadécimal #RRGGBB. Une couleur lumineuse restera plus lisible sur le fond sombre."); gap(p, 14);
            EditText field = new EditText(this); field.setSingleLine(true); field.setTextColor(text); field.setHintTextColor(muted);
            field.setText(session.prefs.getString("accent", "#60E2C1")); field.setContentDescription("Couleur d’accent hexadécimale");
            field.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
            p.addView(field); gap(p, 12);
            p.addView(button("Appliquer ma couleur", true, () -> {
                String value = field.getText().toString().trim();
                if (!value.matches("#[0-9a-fA-F]{6}")) { field.setError("Exemple : #60E2C1"); return; }
                int c = Color.parseColor(value);
                if (contrast(c, bg) < 3.0) { field.setError("Choisissez une couleur plus claire pour un contraste lisible"); return; }
                session.prefs.edit().putString("accent", value).apply(); render();
            }));
        }
        gap(content, 12); paragraph(content, "MyIP 1.0.0 · Android natif\nSans publicité, sans compte, sans suivi.");
    }
    static double contrast(int a, int b) { double x = Color.luminance(a), y = Color.luminance(b); return (Math.max(x, y) + .05) / (Math.min(x, y) + .05); }
    private void privacy() {
        new AlertDialog.Builder(this).setTitle("Vos données restent simples")
            .setMessage("Un appui sur Tester contacte ipwho.is en HTTPS. En cas d’échec, MyIP essaie ipapi.co puis ipify (IP seule). Ces services voient votre IP, nécessaire au test, et appliquent leurs propres quotas et politiques.\n\nLa ville est une estimation liée à l’IP, sans permission GPS. L’adresse affichée est l’IPv4 ou l’IPv6 utilisée pour joindre le service ; ce test ne recense pas toutes les adresses.\n\nLe VPN indiqué est celui signalé par Android sur le réseau actif ; cela ne garantit pas que tout le trafic passe dedans. Le temps indiqué est celui de la recherche, pas un ping.\n\nL’historique reste dans le stockage privé de l’app (100 mesures maximum), sans sauvegarde cloud. Désactivez-le ou effacez-le dans Historique. Aucun outil de suivi intégré. Partager et Carte transmettent les informations à l’application choisie.")
            .setPositiveButton("Compris", null).show();
    }
    private void toast(String message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }
}
