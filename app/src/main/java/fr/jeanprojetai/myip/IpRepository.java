package fr.jeanprojetai.myip;

import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

final class IpRepository {
    interface Transport { JSONObject get(String url) throws Exception; }
    private final Transport transport;
    IpRepository() { this(IpRepository::fetch); }
    IpRepository(Transport transport) { this.transport = transport; }
    IpResult lookup() throws Exception {
        String[] urls = { "https://ipwho.is/", "https://ipapi.co/json/", "https://api64.ipify.org?format=json" };
        String[] names = { "ipwho.is", "ipapi.co", "ipify" };
        for (int i = 0; i < urls.length; i++) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            try { return IpResult.parse(transport.get(urls[i]), names[i]); }
            catch (Exception e) { if (i == urls.length - 1) throw new Exception("Les services IP ne répondent pas. Vérifiez votre connexion puis réessayez."); }
        }
        throw new IllegalStateException();
    }
    static JSONObject fetch(String url) throws Exception {
        HttpsURLConnection c = (HttpsURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(3500); c.setReadTimeout(3500); c.setUseCaches(false);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("Accept", "application/json"); c.setRequestProperty("User-Agent", "MyIP-Android/1.0");
        try {
            if (c.getResponseCode() != 200) throw new Exception("HTTP " + c.getResponseCode());
            try (InputStream in = c.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[2048]; int n;
                while ((n = in.read(buffer)) != -1) {
                    if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
                    if (out.size() + n > 65536) throw new Exception("Réponse trop longue");
                    out.write(buffer, 0, n);
                }
                return new JSONObject(out.toString(StandardCharsets.UTF_8.name()));
            }
        } finally { c.disconnect(); }
    }
}
