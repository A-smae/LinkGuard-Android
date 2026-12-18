package com.linkguard.app.model;

/** Un constat d'analyse (point de risque ou information). points == 0 : information neutre. */
public class Finding {
    public static final String LOCAL = "LOCAL";
    public static final String RDAP = "RDAP";
    public static final String URLHAUS = "URLHAUS";

    public String label;
    public int points;
    public String source;

    public Finding() { }

    public Finding(String label, int points, String source) {
        this.label = label;
        this.points = points;
        this.source = source;
    }
}
