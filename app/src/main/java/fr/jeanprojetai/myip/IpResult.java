package fr.jeanprojetai.myip;

import android.content.Context;
import android.util.Patterns;
import org.json.JSONObject;
import java.util.Locale;

/** A single observation. Missing location is never represented as coordinates (0, 0). */
final class IpResult {
    String ip, city = "", region = "", country = "", countryCode = "", isp = "", timezone = "", source;
    String network = "", asn = "";
    double latitude = Double.NaN, longitude = Double.NaN;
    long timestamp = System.currentTimeMillis(), elapsed;
    boolean vpn;

    static IpResult parse(JSONObject o, String source) throws Exception {
        if ((o.has("success") && !o.optBoolean("success")) || o.optBoolean("error")) throw new Exception("Service indisponible");
        IpResult r = new IpResult();
        r.ip = clean(o, "ip");
        if (!validIp(r.ip)) throw new Exception("Adresse IP invalide");
        r.source = source;
        r.city = clean(o, "city"); r.region = clean(o, "region");
        r.country = clean(o, o.has("country_name") ? "country_name" : "country");
        r.countryCode = clean(o, "country_code");
        JSONObject c = o.optJSONObject("connection");
        r.isp = c != null ? clean(c, "isp") : clean(o, "org");
        r.asn = c != null ? clean(c, "asn") : clean(o, "asn");
        if (!r.asn.isEmpty() && !r.asn.startsWith("AS")) r.asn = "AS" + r.asn;
        JSONObject tz = o.optJSONObject("timezone");
        r.timezone = tz == null ? clean(o, "timezone") : clean(tz, "id");
        double lat = o.optDouble("latitude", Double.NaN), lon = o.optDouble("longitude", Double.NaN);
        if (Double.isFinite(lat) && Double.isFinite(lon) && Math.abs(lat) <= 90 && Math.abs(lon) <= 180) { r.latitude = lat; r.longitude = lon; }
        return r;
    }
    static String clean(JSONObject o, String key) { return o.isNull(key) ? "" : o.optString(key, "").trim(); }
    static boolean validIp(String ip) {
        if (Patterns.IP_ADDRESS.matcher(ip).matches()) return true;
        // A colon and numeric-only alphabet force numeric IPv6 parsing, never a DNS lookup.
        if (!ip.contains(":") || !ip.matches("[0-9a-fA-F:.]+")) return false;
        try { java.net.InetAddress.getByName(ip); return true; } catch (java.net.UnknownHostException e) { return false; }
    }
    boolean hasLocation() { return Double.isFinite(latitude) && Double.isFinite(longitude); }
    String place() {
        String s = city;
        if (!region.isEmpty() && !region.equals(city)) s += (s.isEmpty() ? "" : ", ") + region;
        return s.isEmpty() ? "Localisation indisponible" : s;
    }
    String family() { return ip.contains(":") ? "IPv6" : "IPv4"; }
    String place(Context context) { return city.isEmpty() && region.isEmpty() ? context.getString(R.string.location_unavailable) : place(); }
    String countryLabel(Context context) { return countryCode.matches("[A-Za-z]{2}") ? new Locale("", countryCode).getDisplayCountry(AppLanguage.locale(context)) : country; }
    String shareText(Context context) {
        return "MyIP • " + ip + " (" + family() + ")\n" + place(context) + (countryLabel(context).isEmpty() ? "" : " · " + countryLabel(context))
            + "\n" + isp + "\n" + context.getString(R.string.share_location_note, source);
    }
    JSONObject toJson() throws Exception {
        JSONObject o = new JSONObject();
        o.put("ip", ip).put("city", city).put("region", region).put("country", country).put("country_code", countryCode)
            .put("org", isp).put("asn", asn).put("timezone", timezone).put("source", source)
            .put("timestamp", timestamp).put("elapsed", elapsed).put("network", network).put("vpn", vpn);
        if (hasLocation()) o.put("latitude", latitude).put("longitude", longitude);
        return o;
    }
    static IpResult restore(JSONObject o) throws Exception {
        IpResult r = parse(o, clean(o, "source"));
        r.timestamp = o.getLong("timestamp"); r.elapsed = o.optLong("elapsed");
        r.network = clean(o, "network"); r.vpn = o.optBoolean("vpn"); return r;
    }
}
