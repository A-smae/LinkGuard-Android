package com.linkguard.app.util;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

public final class DomainUtils {
    private DomainUtils() { }

    // Liste réduite de suffixes à deux niveaux (pas de Public Suffix List embarquée : limitation documentée).
    private static final Set<String> SECOND_LEVEL = new HashSet<>(Arrays.asList(
            "co.uk", "org.uk", "ac.uk", "gov.uk", "me.uk", "com.au", "net.au", "org.au",
            "co.jp", "co.nz", "com.br", "com.tr", "co.za", "co.in", "com.mx", "com.ar",
            "com.cn", "com.hk", "com.sg", "com.my", "co.kr",
            "co.ma", "gov.ma", "ac.ma", "org.ma", "net.ma", "press.ma"));

    private static final Pattern IPV4 = Pattern.compile("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$");
    private static final Pattern DECIMAL_IP = Pattern.compile("^\\d{8,10}$");
    private static final Pattern HEX_IP = Pattern.compile("^0x[0-9a-f]{1,8}$");

    public static boolean isIpv4(String host) {
        java.util.regex.Matcher m = IPV4.matcher(host);
        if (!m.matches()) return false;
        for (int i = 1; i <= 4; i++) {
            if (Integer.parseInt(m.group(i)) > 255) return false;
        }
        return true;
    }

    /** IPv4, IPv6 (entre crochets) ou IPv4 obfusquée (décimale / hexadécimale). */
    public static boolean isIpLike(String host) {
        return host.startsWith("[") || isIpv4(host)
                || DECIMAL_IP.matcher(host).matches() || HEX_IP.matcher(host).matches();
    }

    /** Domaine enregistrable approximatif (ex. a.b.exemple.co.uk -> exemple.co.uk). */
    public static String registrable(String host) {
        String[] l = host.split("\\.");
        if (l.length <= 2) return host;
        String last2 = l[l.length - 2] + "." + l[l.length - 1];
        if (SECOND_LEVEL.contains(last2)) return l[l.length - 3] + "." + last2;
        return last2;
    }

    public static String tld(String host) {
        int i = host.lastIndexOf('.');
        return i < 0 ? host : host.substring(i + 1);
    }
}
