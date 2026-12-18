package com.linkguard.app.analysis;

import com.linkguard.app.model.AnalysisResult;
import com.linkguard.app.model.Finding;
import com.linkguard.app.model.RiskLevel;

/** Calcule le score final (0-100) et le niveau de risque à partir des constats. */
public final class RiskScorer {
    private RiskScorer() { }

    public static int clamp(int v) { return Math.max(0, Math.min(100, v)); }

    public static void compute(AnalysisResult r) {
        int total = 0;
        for (Finding f : r.findings) total += f.points;
        int score = clamp(total);
        // Une URL référencée par URLhaus est toujours au minimum au niveau critique.
        if ("LISTED".equals(r.urlhausStatus)) score = Math.max(score, 75);
        r.score = clamp(score);
        r.riskLevel = RiskLevel.fromScore(r.score).name();
    }
}
