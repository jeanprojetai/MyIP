package fr.jeanprojetai.myip;

import android.content.SharedPreferences;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;

final class HistoryStore {
    static final int LIMIT = 1000;
    private final SharedPreferences prefs;
    HistoryStore(SharedPreferences prefs) { this.prefs = prefs; }
    List<IpResult> read() {
        List<IpResult> result = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(prefs.getString("history", "[]"));
            for (int i = 0; i < a.length() && result.size() < LIMIT; i++) {
                try { result.add(IpResult.restore(a.getJSONObject(i))); } catch (Exception ignored) { /* Skip damaged record only. */ }
            }
        } catch (Exception ignored) { /* Empty history if local data is damaged. */ }
        return result;
    }
    boolean save(List<IpResult> items) {
        try {
            JSONArray a = new JSONArray();
            for (int i = 0; i < Math.min(items.size(), LIMIT); i++) a.put(items.get(i).toJson());
            return prefs.edit().putString("history", a.toString()).commit();
        } catch (Exception e) { return false; }
    }
    boolean add(IpResult item) { List<IpResult> all = read(); all.add(0, item); return save(all); }
    boolean remove(long timestamp) { List<IpResult> all = read(); all.removeIf(r -> r.timestamp == timestamp); return save(all); }
    boolean clear() { return prefs.edit().remove("history").commit(); }
}
