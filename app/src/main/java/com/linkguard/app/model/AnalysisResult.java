package com.linkguard.app.model;

import java.util.ArrayList;
import java.util.List;

/** Résultat complet d'une analyse (sérialisé en JSON dans SQLite). */
public class AnalysisResult {
    public long id;
    public String originalInput;
    public String normalizedUrl;
    public String host;
    public String scheme;
    public int score;
    public String riskLevel = RiskLevel.LOW.name();
    public long createdAt;
    public List<Finding> findings = new ArrayList<>();

    // --- RDAP ---
    /** OK, NOT_FOUND, UNAVAILABLE, INCOMPLETE, SKIPPED_IP */
    public String rdapStatus;
    public String rdapDomain;
    public String registrar;
    public String creationDate;
    public String expirationDate;
    public String lastChangedDate;
    public long domainAgeDays = -1;
    public List<String> domainStatuses = new ArrayList<>();

    // --- URLhaus ---
    /** LISTED, NOT_LISTED, NO_KEY, AUTH_FAILED, UNAVAILABLE, INCOMPLETE, INVALID */
    public String urlhausStatus;
    public String urlhausUrlStatus;
    public String urlhausThreat;
    public String urlhausDateAdded;
    public String urlhausReference;
    public List<String> urlhausTags = new ArrayList<>();
}
