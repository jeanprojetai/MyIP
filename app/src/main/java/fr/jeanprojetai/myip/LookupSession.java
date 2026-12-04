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
import java.util.function.Supplier;

/** Retained across Activity recreation, with no retained Activity reference. */
final class LookupSession {
    final Handler main = new Handler(Looper.getMainLooper());
    final ExecutorService worker = Executors.newSingleThreadExecutor();
    final ConnectivityManager cm;
    final SharedPreferences prefs;
    final HistoryStore history;
    private final Context context;
    private int errorResource;
    Supplier<LocalNetworkInfo> localInfoSource;
    Runnable listener;
    IpResult result;
    String error = "";
    boolean busy;
    int generation;
    Future<?> pending;
    private final IpRepository repository;
    private final Supplier<String> networkSignature;
    private final long timeoutMillis;
    private Runnable timeout;
    LookupSession(Context context) {
        this(context, new IpRepository(), null, 20000);
    }
    LookupSession(Context context, IpRepository repository, Supplier<String> networkSignature, long timeoutMillis) {
        this.context = context.getApplicationContext();
        this.repository = repository; this.networkSignature = networkSignature; this.timeoutMillis = timeoutMillis;
        cm = context.getSystemService(ConnectivityManager.class);
        localInfoSource = () -> LocalNetworkInfo.capture(cm);
        prefs = context.getSharedPreferences("myip", Context.MODE_PRIVATE);
        history = new HistoryStore(prefs);
    }
    String signature() {
        if (networkSignature != null) return networkSignature.get();
        Network n = cm.getActiveNetwork(); NetworkCapabilities c = cm.getNetworkCapabilities(n);
        return n == null || c == null ? "" : n.toString() + ":" + c.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
    }
    boolean vpn() {
        NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
    }
    String networkLabel() {
        NetworkCapabilities c = cm.getNetworkCapabilities(cm.getActiveNetwork());
        if (c == null) return AppLanguage.text(context, R.string.offline);
        String s = c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi" : c.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "Données mobiles" : c.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "Ethernet" : "Réseau";
        return AppLanguage.network(context, s + (vpn() ? " · VPN actif" : ""));
    }
    String errorText() { return errorResource == 0 ? error : AppLanguage.text(context, errorResource); }
    private void setError(int resource) { errorResource = resource; error = errorText(); }
    void notifyUi() { if (listener != null) listener.run(); }
    void start() {
        if (busy) return;
        if (signature().isEmpty()) { setError(R.string.error_offline); notifyUi(); return; }
        busy = true; error = ""; errorResource = 0;
        int request = ++generation;
        String signature = signature(), network = networkLabel(); boolean vpn = vpn();
        long started = SystemClock.elapsedRealtime();
        pending = worker.submit(() -> {
            IpResult value = null;
            try { value = repository.lookup(); }
            catch (Exception ignored) { }
            IpResult found = value;
            main.post(() -> {
                if (request != generation) return;
                if (timeout != null) main.removeCallbacks(timeout);
                busy = false;
                if (!signature.equals(signature())) { setError(R.string.error_network_changed); }
                else if (found == null) setError(R.string.error_services);
                else {
                    found.network = network; found.vpn = vpn; found.elapsed = SystemClock.elapsedRealtime() - started;
                    result = found;
                    if (prefs.getBoolean("record", true) && !history.add(found)) setError(R.string.error_history_save);
                }
                notifyUi();
            });
        });
        timeout = () -> {
            if (busy && generation == request) { generation++; pending.cancel(true); busy = false; setError(R.string.error_timeout); notifyUi(); }
        };
        main.postDelayed(timeout, timeoutMillis);
        notifyUi();
    }
    void close() { generation++; listener = null; main.removeCallbacksAndMessages(null); worker.shutdownNow(); }
}
