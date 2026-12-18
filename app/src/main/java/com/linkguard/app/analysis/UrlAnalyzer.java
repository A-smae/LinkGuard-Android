package com.linkguard.app.analysis;

import com.linkguard.app.model.Finding;
import com.linkguard.app.util.DomainUtils;

import java.net.IDN;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Validation, normalisation et analyse locale (sans réseau) d'une URL. */
public final class UrlAnalyzer {

    private UrlAnalyzer() { }

    public static class InvalidUrlException extends Exception {
        public InvalidUrlException(String message) { super(message); }
    }

    public static class ParsedUrl {
        public String original;
        public String normalized;
        public String scheme;
        public String userInfo;
        public String host;      // en minuscules, éventuellement Unicode
        public String asciiHost; // forme ASCII (punycode)
        public int port = -1;
        public String path = "";
        public String query = "";
        public boolean schemeAssumed;
    }

    private static final Set<String> SUSPICIOUS_TLDS = new HashSet<>(Arrays.asList(
            "zip", "mov", "tk", "ml", "ga", "cf", "gq", "top", "xyz", "click", "country",
            "work", "loan", "men", "kim", "rest", "support", "icu", "cyou", "buzz"));
    private static final Set<String> SHORTENERS = new HashSet<>(Arrays.asList(
            "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "ow.ly", "cutt.ly",
            "rb.gy", "buff.ly", "shorturl.at", "tiny.cc"));
    private static final String[] KEYWORDS = {
            "login", "signin", "verify", "verification", "secure", "account", "update",
            "password", "confirm", "banking", "wallet", "suspended", "unlock"};
    private static final String[] BRANDS = {
            "paypal", "apple", "microsoft", "google", "amazon", "facebook", "instagram",
            "netflix", "whatsapp", "binance", "dhl", "linkedin"};
    private static final String[] RISKY_EXT = {
            ".exe", ".apk", ".scr", ".bat", ".cmd", ".msi", ".jar", ".vbs", ".ps1", ".js", ".dmg"};
    // Domaines très connus : on n'applique pas la règle « mots-clés » pour limiter les faux positifs.
    private static final Set<String> TRUSTED = new HashSet<>(Arrays.asList(
            "google.com", "youtube.com", "microsoft.com", "apple.com", "amazon.com", "github.com",
            "wikipedia.org", "mozilla.org", "paypal.com", "facebook.com", "instagram.com",
            "linkedin.com", "netflix.com", "whatsapp.com", "anthropic.com", "claude.ai"));

    // ------------------------------------------------------------------ parsing

    public static ParsedUrl parse(String input) throws InvalidUrlException {
        if (input == null || input.trim().isEmpty()) {
            throw new InvalidUrlException("Veuillez saisir une URL.");
        }
        String s = input.trim();
        if (s.length() > 2048) throw new InvalidUrlException("L'URL est trop longue (2048 caractères maximum).");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isWhitespace(c) || Character.isISOControl(c)) {
                throw new InvalidUrlException("L'URL ne doit contenir ni espace ni caractère de contrôle.");
            }
        }

        ParsedUrl p = new ParsedUrl();
        p.original = input.trim();

        int sep = s.indexOf("://");
        if (sep < 0) {
            if (s.matches("(?i)^[a-z][a-z0-9+.-]*:[^0-9/].*")) {
                throw new InvalidUrlException("Seuls les schémas http et https sont pris en charge.");
            }
            s = "https://" + s;
            p.schemeAssumed = true;
            sep = s.indexOf("://");
        }
        p.scheme = s.substring(0, sep).toLowerCase(Locale.ROOT);
        if (!p.scheme.equals("http") && !p.scheme.equals("https")) {
            throw new InvalidUrlException("Seuls les schémas http et https sont pris en charge.");
        }

        String rest = s.substring(sep + 3);
        int h = rest.indexOf('#');
        if (h >= 0) rest = rest.substring(0, h);
        int end = rest.length();
        for (int i = 0; i < rest.length(); i++) {
            char c = rest.charAt(i);
            if (c == '/' || c == '?') { end = i; break; }
        }
        String authority = rest.substring(0, end);
        String tail = rest.substring(end);
        int q = tail.indexOf('?');
        p.path = q < 0 ? tail : tail.substring(0, q);
        p.query = q < 0 ? "" : tail.substring(q + 1);

        int at = authority.lastIndexOf('@');
        p.userInfo = at >= 0 ? authority.substring(0, at) : null;
        String hostPort = at >= 0 ? authority.substring(at + 1) : authority;

        String host;
        String portStr = null;
        if (hostPort.startsWith("[")) {
            int close = hostPort.indexOf(']');
            if (close < 0) throw new InvalidUrlException("Adresse IPv6 mal formée.");
            host = hostPort.substring(0, close + 1);
            String after = hostPort.substring(close + 1);
            if (!after.isEmpty()) {
                if (!after.startsWith(":")) throw new InvalidUrlException("URL mal formée.");
                portStr = after.substring(1);
            }
            if (!host.matches("^\\[[0-9a-fA-F:.]+\\]$")) throw new InvalidUrlException("Adresse IPv6 invalide.");
        } else {
            int colon = hostPort.lastIndexOf(':');
            if (colon >= 0) {
                host = hostPort.substring(0, colon);
                portStr = hostPort.substring(colon + 1);
            } else {
                host = hostPort;
            }
        }
        host = host.toLowerCase(Locale.ROOT);
        while (host.endsWith(".") && host.length() > 1) host = host.substring(0, host.length() - 1);
        if (host.isEmpty()) throw new InvalidUrlException("Nom de domaine manquant.");

        if (portStr != null) {
            if (!portStr.matches("\\d{1,5}")) throw new InvalidUrlException("Numéro de port invalide.");
            int port = Integer.parseInt(portStr);
            if (port < 1 || port > 65535) throw new InvalidUrlException("Numéro de port invalide.");
            p.port = port;
        }

        if (!host.startsWith("[")) {
            if (host.startsWith(".") || host.contains("..")) throw new InvalidUrlException("Nom de domaine invalide.");
            for (int i = 0; i < host.length(); i++) {
                char c = host.charAt(i);
                if (!(Character.isLetterOrDigit(c) || c == '-' || c == '.' || c == '_')) {
                    throw new InvalidUrlException("Le nom de domaine contient un caractère invalide : « " + c + " ».");
                }
            }
            if (!host.contains(".") && !DomainUtils.isIpLike(host)) {
                throw new InvalidUrlException("Nom de domaine incomplet (exemple attendu : exemple.com).");
            }
        }
        p.host = host;
        try {
            p.asciiHost = host.startsWith("[") ? host : IDN.toASCII(host);
        } catch (IllegalArgumentException e) {
            throw new InvalidUrlException("Nom de domaine invalide.");
        }

        StringBuilder n = new StringBuilder();
        n.append(p.scheme).append("://");
        if (p.userInfo != null) n.append(p.userInfo).append('@');
        n.append(host);
        if (p.port != -1) n.append(':').append(p.port);
        n.append(tail);
        p.normalized = n.toString();
        return p;
    }

    // ------------------------------------------------------------------ analyse locale

    public static List<Finding> analyze(ParsedUrl p) {
        List<Finding> out = new ArrayList<>();
        String host = p.host;
        boolean ip = DomainUtils.isIpLike(host);

        // HTTPS / HTTP
        if (p.schemeAssumed) {
            out.add(info("Aucun schéma fourni : HTTPS supposé pour l'analyse"));
        } else if ("https".equals(p.scheme)) {
            out.add(info("Connexion chiffrée (HTTPS)"));
        } else {
            out.add(risk("Connexion non chiffrée (HTTP)", 15));
        }

        if (ip) {
            out.add(risk("Adresse IP utilisée à la place d'un nom de domaine", 30));
        }
        if (p.userInfo != null) {
            out.add(risk("Identifiants (@) dans l'URL : peut masquer la vraie destination", 25));
        }
        if (p.port != -1 && p.port != 80 && p.port != 443) {
            out.add(risk("Port non standard (" + p.port + ")", 10));
        }

        int len = p.normalized.length();
        if (len > 150) out.add(risk("URL très longue (" + len + " caractères)", 10));
        else if (len > 75) out.add(risk("URL longue (" + len + " caractères)", 5));

        String pathQuery = (p.path + "?" + p.query).toLowerCase(Locale.ROOT);

        if (!ip) {
            String registrable = DomainUtils.registrable(p.asciiHost);

            boolean nonAscii = !host.equals(p.asciiHost);
            if (nonAscii || p.asciiHost.contains("xn--")) {
                out.add(risk("Domaine international (IDN/punycode) : attention aux caractères imitant d'autres lettres", 10));
            }

            int labels = p.asciiHost.split("\\.").length;
            if (labels >= 5) out.add(risk("Nombre excessif de sous-domaines (" + labels + " niveaux)", 10));
            else if (labels == 4) out.add(risk("Beaucoup de sous-domaines (" + labels + " niveaux)", 5));

            int hyphens = 0, digits = 0, letters = 0;
            for (char c : host.toCharArray()) {
                if (c == '-') hyphens++;
                else if (Character.isDigit(c)) digits++;
                else if (c != '.') letters++;
            }
            if (hyphens >= 3) out.add(risk("Nombreux tirets dans le domaine (" + hyphens + ")", 5));
            if (host.length() > 8 && digits + letters > 0 && digits * 100 / (digits + letters) > 40) {
                out.add(risk("Domaine contenant une forte proportion de chiffres", 5));
            }

            String tld = DomainUtils.tld(p.asciiHost);
            if (SUSPICIOUS_TLDS.contains(tld)) {
                out.add(risk("Extension de domaine fréquemment abusée (." + tld + ")", 10));
            }
            if (SHORTENERS.contains(registrable)) {
                out.add(risk("Service de raccourcissement d'URL : destination masquée", 10));
            }

            // Marque connue dans un domaine qui n'appartient pas à la marque
            String regLabel = registrable.split("\\.")[0];
            String[] tokens = p.asciiHost.split("[.\\-_]");
            for (String brand : BRANDS) {
                boolean found = false;
                for (String t : tokens) if (t.equals(brand)) { found = true; break; }
                if (found && !regLabel.equals(brand) && !TRUSTED.contains(registrable)) {
                    out.add(risk("Nom de marque « " + brand + " » utilisé dans un domaine tiers (usurpation possible)", 20));
                    break;
                }
            }

            // Mots-clés sensibles (hors domaines très connus)
            if (!TRUSTED.contains(registrable)) {
                int kw = 0;
                String hay = host + pathQuery;
                StringBuilder found = new StringBuilder();
                for (String k : KEYWORDS) {
                    if (hay.contains(k) && kw < 3) {
                        kw++;
                        if (found.length() > 0) found.append(", ");
                        found.append(k);
                    }
                }
                if (kw > 0) out.add(risk("Mots-clés sensibles dans l'URL (" + found + ")", kw * 5));
            }
        }

        // Extension de fichier risquée
        String pathLower = p.path.toLowerCase(Locale.ROOT);
        for (String ext : RISKY_EXT) {
            if (pathLower.endsWith(ext)) {
                out.add(risk("Téléchargement d'un fichier exécutable (" + ext + ")", 15));
                break;
            }
        }

        // Encodage %xx excessif
        int pct = 0;
        for (int i = 0; i < pathQuery.length(); i++) if (pathQuery.charAt(i) == '%') pct++;
        if (pct >= 5) out.add(risk("Encodage de caractères (%) excessif : possible obfuscation", 5));

        return out;
    }

    private static Finding risk(String label, int points) { return new Finding(label, points, Finding.LOCAL); }

    private static Finding info(String label) { return new Finding(label, 0, Finding.LOCAL); }
}
