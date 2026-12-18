package com.linkguard.app.analysis;

import android.content.Context;

import com.linkguard.app.api.ApiClient;
import com.linkguard.app.database.HistoryRepository;
import com.linkguard.app.model.AnalysisResult;
import com.linkguard.app.model.Finding;
import com.linkguard.app.model.RdapResponse;
import com.linkguard.app.model.UrlhausResponse;
import com.linkguard.app.util.AppExecutors;
import com.linkguard.app.util.DomainUtils;
import com.linkguard.app.util.Prefs;

import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;

import retrofit2.Response;

/**
 * Orchestre : validation -> analyse locale -> RDAP -> URLhaus -> score -> sauvegarde SQLite.
 * Tout s'exécute hors du thread principal ; les callbacks reviennent sur le thread principal.
 */
public final class AnalysisManager {

    public interface Callback {
        void onSuccess(AnalysisResult result);
        void onInvalidInput(String message);
        void onError(String message);
    }

    private AnalysisManager() { }

    public static void analyze(final Context context, final String input, final Callback cb) {
        final Context app = context.getApplicationContext();
        AppExecutors.io(new Runnable() {
            @Override
            public void run() {
                try {
                    final AnalysisResult r = runAnalysis(app, input);
                    AppExecutors.main(new Runnable() { @Override public void run() { cb.onSuccess(r); } });
                } catch (final UrlAnalyzer.InvalidUrlException e) {
                    AppExecutors.main(new Runnable() { @Override public void run() { cb.onInvalidInput(e.getMessage()); } });
                } catch (Throwable t) {
                    AppExecutors.main(new Runnable() {
                        @Override public void run() { cb.onError("Une erreur inattendue est survenue pendant l'analyse."); }
                    });
                }
            }
        });
    }

    static AnalysisResult runAnalysis(Context app, String input) throws UrlAnalyzer.InvalidUrlException {
        UrlAnalyzer.ParsedUrl p = UrlAnalyzer.parse(input);

        AnalysisResult r = new AnalysisResult();
        r.originalInput = p.original;
        r.normalizedUrl = p.normalized;
        r.host = p.host;
        r.scheme = p.scheme;
        r.createdAt = System.currentTimeMillis();
        r.findings = new ArrayList<>(UrlAnalyzer.analyze(p));

        queryRdap(p, r);
        queryUrlhaus(app, p, r);

        RiskScorer.compute(r);
        r.id = HistoryRepository.insert(app, r);
        return r;
    }

    // ------------------------------------------------------------------ RDAP

    private static void queryRdap(UrlAnalyzer.ParsedUrl p, AnalysisResult r) {
        if (DomainUtils.isIpLike(p.host)) {
            r.rdapStatus = "SKIPPED_IP";
            return;
        }
        String domain = DomainUtils.registrable(p.asciiHost);
        r.rdapDomain = domain;
        try {
            Response<RdapResponse> resp = ApiClient.rdap().getDomain(domain).execute();
            if (resp.code() == 404) {
                r.rdapStatus = "NOT_FOUND";
                return;
            }
            if (!resp.isSuccessful()) {
                r.rdapStatus = "UNAVAILABLE";
                return;
            }
            RdapResponse body = resp.body();
            if (body == null) {
                r.rdapStatus = "INCOMPLETE";
                return;
            }
            r.rdapStatus = "OK";
            r.registrar = body.registrarName();
            r.creationDate = body.eventDate("registration");
            r.expirationDate = body.eventDate("expiration");
            r.lastChangedDate = body.eventDate("last changed");
            if (body.status != null) r.domainStatuses = new ArrayList<>(body.status);

            long age = ageInDays(r.creationDate);
            r.domainAgeDays = age;
            if (age < 0) {
                r.findings.add(new Finding("Date de création du domaine non fournie par le registre", 0, Finding.RDAP));
            } else if (age < 30) {
                r.findings.add(new Finding("Domaine enregistré il y a seulement " + age + " jour(s)", 25, Finding.RDAP));
            } else if (age < 90) {
                r.findings.add(new Finding("Domaine très récent (" + age + " jours)", 15, Finding.RDAP));
            } else if (age < 365) {
                r.findings.add(new Finding("Domaine de moins d'un an", 5, Finding.RDAP));
            } else if (age >= 5 * 365) {
                r.findings.add(new Finding("Domaine ancien (plus de 5 ans)", -10, Finding.RDAP));
            } else {
                r.findings.add(new Finding("Domaine enregistré depuis plus d'un an", 0, Finding.RDAP));
            }
            if (r.domainStatuses != null) {
                for (String s : r.domainStatuses) {
                    String l = s == null ? "" : s.toLowerCase(Locale.ROOT);
                    if (l.contains("pending delete") || l.contains("redemption")) {
                        r.findings.add(new Finding("Domaine en cours de suppression / période de rédemption", 10, Finding.RDAP));
                        break;
                    }
                }
            }
        } catch (IOException e) {
            r.rdapStatus = "UNAVAILABLE";
        } catch (RuntimeException e) {
            r.rdapStatus = "INCOMPLETE"; // réponse JSON inattendue
        }
    }

    /** Âge en jours à partir d'une date AAAA-MM-JJ, ou -1 si inconnue/invalide. */
    static long ageInDays(String isoDate) {
        if (isoDate == null || isoDate.length() < 10) return -1;
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            f.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d = f.parse(isoDate.substring(0, 10));
            if (d == null) return -1;
            long diff = System.currentTimeMillis() - d.getTime();
            return diff < 0 ? 0 : TimeUnit.MILLISECONDS.toDays(diff);
        } catch (ParseException e) {
            return -1;
        }
    }

    // ------------------------------------------------------------------ URLhaus

    private static void queryUrlhaus(Context app, UrlAnalyzer.ParsedUrl p, AnalysisResult r) {
        String key = Prefs.getUrlhausKey(app);
        if (key.isEmpty()) {
            r.urlhausStatus = "NO_KEY";
            return;
        }
        try {
            Response<UrlhausResponse> resp = ApiClient.urlhaus().lookupUrl(key, p.normalized).execute();
            if (resp.code() == 401 || resp.code() == 403) {
                r.urlhausStatus = "AUTH_FAILED";
                return;
            }
            if (!resp.isSuccessful()) {
                r.urlhausStatus = "UNAVAILABLE";
                return;
            }
            UrlhausResponse body = resp.body();
            if (body == null || body.queryStatus == null) {
                r.urlhausStatus = "INCOMPLETE";
                return;
            }
            String qs = body.queryStatus;
            if ("ok".equals(qs)) {
                r.urlhausStatus = "LISTED";
                r.urlhausUrlStatus = body.urlStatus;
                r.urlhausThreat = body.threat;
                r.urlhausDateAdded = body.dateAdded;
                r.urlhausReference = body.urlhausReference;
                if (body.tags != null) r.urlhausTags = new ArrayList<>(body.tags);
                boolean online = "online".equalsIgnoreCase(body.urlStatus);
                r.findings.add(new Finding(online
                        ? "Référencée par URLhaus : distribue activement du contenu malveillant"
                        : "Référencée par URLhaus comme URL malveillante (statut : "
                        + (body.urlStatus == null ? "inconnu" : body.urlStatus) + ")",
                        online ? 100 : 70, Finding.URLHAUS));
            } else if ("no_results".equals(qs)) {
                r.urlhausStatus = "NOT_LISTED";
                r.findings.add(new Finding("Non référencée par URLhaus", 0, Finding.URLHAUS));
            } else if ("invalid_url".equals(qs)) {
                r.urlhausStatus = "INVALID";
            } else if ("unknown_auth_key".equals(qs) || "invalid_auth_key".equals(qs)) {
                r.urlhausStatus = "AUTH_FAILED";
            } else {
                r.urlhausStatus = "INCOMPLETE";
            }
        } catch (IOException e) {
            r.urlhausStatus = "UNAVAILABLE";
        } catch (RuntimeException e) {
            r.urlhausStatus = "INCOMPLETE";
        }
    }
}
