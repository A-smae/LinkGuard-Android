package com.linkguard.app.model;

public enum RiskLevel {
    LOW("Risque faible", "Aucun signal d'alerte majeur détecté. Restez tout de même vigilant."),
    MEDIUM("Risque modéré", "Quelques éléments inhabituels. Vérifiez l'expéditeur avant d'ouvrir ce lien."),
    HIGH("Risque élevé", "Plusieurs indicateurs suspects. Évitez d'ouvrir ce lien et de saisir des informations personnelles."),
    CRITICAL("Risque critique", "Lien très probablement malveillant. N'ouvrez pas ce lien.");

    private final String label;
    private final String advice;

    RiskLevel(String label, String advice) {
        this.label = label;
        this.advice = advice;
    }

    public String getLabel() { return label; }
    public String getAdvice() { return advice; }

    /** Seuils : 0-24 faible, 25-49 modéré, 50-74 élevé, 75-100 critique. */
    public static RiskLevel fromScore(int score) {
        if (score >= 75) return CRITICAL;
        if (score >= 50) return HIGH;
        if (score >= 25) return MEDIUM;
        return LOW;
    }

    public static RiskLevel fromName(String name) {
        try {
            return valueOf(name);
        } catch (Exception e) {
            return LOW;
        }
    }
}
