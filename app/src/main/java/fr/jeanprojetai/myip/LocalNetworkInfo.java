package fr.jeanprojetai.myip;

import android.net.ConnectivityManager;
import android.net.LinkAddress;
import android.net.LinkProperties;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.RouteInfo;
import android.os.Build;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Current default network only; never saved with a public-IP observation. */
final class LocalNetworkInfo {
    final String network, iface;
    final boolean vpn;
    final List<Address> addresses, gateways;

    static final class Address {
        final String label, value;
        Address(String label, String value) { this.label = label; this.value = value; }
    }
    static final class NextHop {
        final InetAddress gateway;
        final String iface;
        final boolean defaultRoute, unicast;
        NextHop(InetAddress gateway, String iface, boolean defaultRoute, boolean unicast) {
            this.gateway = gateway; this.iface = iface; this.defaultRoute = defaultRoute; this.unicast = unicast;
        }
    }
    private LocalNetworkInfo(String network, String iface, boolean vpn, List<Address> addresses, List<Address> gateways) {
        this.network = network; this.iface = iface; this.vpn = vpn;
        this.addresses = Collections.unmodifiableList(addresses); this.gateways = Collections.unmodifiableList(gateways);
    }
    static LocalNetworkInfo capture(ConnectivityManager cm) {
        try {
            Network n = cm.getActiveNetwork();
            if (n == null) return empty("Hors ligne");
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            LinkProperties link = cm.getLinkProperties(n);
            boolean vpn = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN);
            String type = vpn ? "VPN" : caps == null ? "Réseau" : caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ? "Wi-Fi"
                : caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) ? "Données mobiles" : caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ? "Ethernet" : "Réseau";
            if (link == null) return create(type, "", vpn, Collections.emptyList(), Collections.emptyList());
            List<InetAddress> ips = new ArrayList<>();
            for (LinkAddress address : link.getLinkAddresses()) ips.add(address.getAddress());
            List<NextHop> hops = new ArrayList<>();
            for (RouteInfo route : link.getRoutes()) {
                boolean unicast = Build.VERSION.SDK_INT < 33 || route.getType() == RouteInfo.RTN_UNICAST;
                hops.add(new NextHop(route.getGateway(), route.getInterface(), route.isDefaultRoute(), unicast));
            }
            return create(type, link.getInterfaceName(), vpn, ips, hops);
        } catch (SecurityException e) { return empty("Accès réseau indisponible"); }
    }
    static LocalNetworkInfo empty(String network) { return create(network, "", false, Collections.emptyList(), Collections.emptyList()); }
    static LocalNetworkInfo create(String network, String iface, boolean vpn, List<InetAddress> ips, List<NextHop> routes) {
        String name = iface == null ? "" : iface;
        Map<String, Address> addresses = new TreeMap<>(), gateways = new TreeMap<>();
        for (InetAddress ip : ips) {
            if (!usable(ip)) continue;
            String value = format(ip, name), family = ip instanceof Inet4Address ? "IPv4" : "IPv6";
            addresses.put(key(ip, value), new Address(family + (ip.isLinkLocalAddress() ? "\nlien local" : ""), value));
        }
        for (NextHop route : routes) {
            if (!route.defaultRoute || !route.unicast || !usable(route.gateway)) continue;
            if (route.iface != null && !route.iface.isEmpty() && !name.isEmpty() && !route.iface.equals(name)) continue;
            String value = format(route.gateway, name), family = route.gateway instanceof Inet4Address ? "IPv4" : "IPv6";
            gateways.put(key(route.gateway, value), new Address("Passerelle\n" + family, value));
        }
        return new LocalNetworkInfo(network, name, vpn, new ArrayList<>(addresses.values()), new ArrayList<>(gateways.values()));
    }
    private static boolean usable(InetAddress ip) { return ip != null && !ip.isAnyLocalAddress() && !ip.isLoopbackAddress() && !ip.isMulticastAddress(); }
    private static String key(InetAddress ip, String value) { return (ip instanceof Inet4Address ? "0" : ip.isLinkLocalAddress() ? "2" : "1") + value; }
    private static String format(InetAddress ip, String iface) {
        String value = ip.getHostAddress();
        if (ip instanceof Inet6Address && ip.isLinkLocalAddress() && !value.contains("%") && !iface.isEmpty()) value += "%" + iface;
        return value;
    }
    String fingerprint() {
        StringBuilder value = new StringBuilder(network).append('|').append(iface).append('|').append(vpn);
        for (Address address : addresses) value.append('|').append(address.label).append('=').append(address.value);
        value.append("|gateways");
        for (Address address : gateways) value.append('|').append(address.label).append('=').append(address.value);
        return value.toString();
    }
}
