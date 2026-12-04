package fr.jeanprojetai.myip;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Retained across Activity recreation, with no retained Activity reference. */
final class LookupSession {
    final Handler main = new Handler(Looper.getMainLooper());
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    final ConnectivityManager cm;
    final SharedPreferences prefs;
    final HistoryStore history;
    Runnable listener;
    IpResult result;
    String error = "";
    boolean busy;
    int generation;
    Future<?> pending;
    LookupSession(Context context) {
        cm = context.getSystemService(ConnectivityManager.class);
        prefs = context.getSharedPreferences("myip", Context.MODE_PRIVATE);
        history = new HistoryStore(prefs);
    }
    String signature() {
        Network n = cm.getActiveNetwork(); NetworkCapabilities c = cm.getNetworkCapabilities(n);
        return n == null || c == null ? "" : n.toString() + ":" + c.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
    }
    boolean vpn() {
        NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
    }
    String networkLabel() {
        NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
        if (c == null) return "Hors ligne";
        String s = c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi" : c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "Données mobiles" : c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "Ethernet" : "Réseau";
        return s + (vpn() ? " · VPN actif" : "");
    }
    void notifyUi() { if (listener != null) listener.run(); }
    void start() {
        if (busy) return;
        if (signature().isEmpty()) { error = "Vous êtes hors ligne. Connectez-vous au Wi-Fi ou aux données mobiles puis réessayez."; notifyUi(); return; }
        busy = true; error = "";
        int request = ++generation;
        String signature = signature(), network = networkLabel(); boolean vpn = vpn();
        long started = SystemClock.elapsedRealtime();
        pending = worker.submit(() -> {
            IpResult value = null; String failure = "";
            try { value = new IpRepository().lookup(); }
            catch (Exception e) { failure = e.getMessage(); }
            IpResult found = value; String message = failure;
            main.post(() -> {
                if (request != generation) return;
                busy = false;
                if (!signature.equals(signature())) { error = "Le réseau a changé pendant le test. Relancez une vérification."; }
                else if (found == null) error = message == null ? "Échec du test. Réessayez." : message;
                else {
                    found.network = network; found.vpn = vpn; found.elapsed = SystemClock.elapsedRealtime() - started;
                    result = found;
                    if (prefs.getBoolean("record", true) && !history.add(found)) error = "Résultat disponible, mais l’historique n’a pas pu être enregistré.";
                }
                notifyUi();
            });
        });
        main.postDelayed(() -> {
            if (busy && generation == request) { generation++; pending.cancel(true); busy = false; error = "Le test a dépassé 20 secondes. Réessayez sur un réseau stable."; notifyUi(); }
        }, 20000);
        notifyUi();
    }
    void close() { generation++; listener = null; main.removeCallbacksAndMessages(null); worker.shutdownNow(); }
}
