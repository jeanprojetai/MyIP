package fr.jeanprojetai.myip;

import android.content.Context;
import android.content.res.Configuration;
import android.os.LocaleList;
import java.util.Locale;

/** Per-app language, isolated from the device locale and other apps. */
final class AppLanguage {
    static String code(Context context) { return "en".equals(context.getSharedPreferences("myip", Context.MODE_PRIVATE).getString("language", "fr")) ? "en" : "fr"; }
    static Locale locale(Context context) { return code(context).equals("en") ? Locale.UK : Locale.FRANCE; }
    static Context context(Context context) {
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocales(new LocaleList(locale(context))); config.setLayoutDirection(locale(context));
        return context.createConfigurationContext(config);
    }
    static String text(Context context, int id) { return context(context).getString(id); }
    static String network(Context context, String raw) {
        boolean vpn = raw.endsWith(" · VPN actif") || raw.endsWith(" · VPN active");
        String base = raw.replace(" · VPN actif", "").replace(" · VPN active", "");
        int key = switch (base) {
            case "Hors ligne", "Offline" -> R.string.offline;
            case "Données mobiles", "Mobile data" -> R.string.mobile_data;
            case "Réseau", "Network" -> R.string.network;
            case "Accès réseau indisponible", "Network access unavailable" -> R.string.network_access_unavailable;
            default -> 0;
        };
        Context localized = context(context); String value = key == 0 ? base : localized.getString(key);
        return vpn ? localized.getString(R.string.vpn_active_network, value) : value;
    }
    static String addressLabel(Context context, String raw) {
        if (raw.startsWith("Passerelle\n")) return context.getString(R.string.gateway_family, raw.substring(raw.indexOf('\n') + 1));
        if (raw.endsWith("\nlien local")) return context.getString(R.string.link_local_family, raw.substring(0, raw.indexOf('\n')));
        return raw;
    }
}
