package fr.jeanprojetai.myip;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import java.util.Locale;

final class ExternalActions {
    interface Starter { void start(Intent intent); }
    static boolean open(Intent intent, Starter starter) {
        try { starter.start(intent); return true; }
        catch (ActivityNotFoundException | SecurityException e) { return false; }
    }
    static boolean share(IpResult r, Context context, Starter starter) {
        Context localized = AppLanguage.context(context);
        return open(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, r.shareText(localized)), localized.getString(R.string.share)), starter);
    }
    static boolean map(IpResult r, Starter starter) {
        if (!r.hasLocation()) return false;
        String coordinates = String.format(Locale.US, "%f,%f", r.latitude, r.longitude);
        if (open(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:" + coordinates + "?q=" + Uri.encode(coordinates + " (IP)"))), starter)) return true;
        return open(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/?mlat=" + r.latitude + "&mlon=" + r.longitude + "#map=11/" + r.latitude + "/" + r.longitude)), starter);
    }
}
