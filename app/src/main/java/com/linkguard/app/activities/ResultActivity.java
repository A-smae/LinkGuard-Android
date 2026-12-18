package com.linkguard.app.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.linkguard.app.R;
import com.linkguard.app.database.HistoryRepository;
import com.linkguard.app.model.AnalysisResult;
import com.linkguard.app.model.Finding;
import com.linkguard.app.model.RiskLevel;
import com.linkguard.app.util.AppExecutors;
import com.linkguard.app.util.RiskUi;

public class ResultActivity extends AppCompatActivity {
    public static final String EXTRA_ID = "analysis_id";

    private AnalysisResult result;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_result);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnNew).setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();
        });
        findViewById(R.id.btnCopy).setOnClickListener(v -> copyUrl());
        findViewById(R.id.btnDelete).setOnClickListener(v -> confirmDelete());

        final long id = getIntent().getLongExtra(EXTRA_ID, -1);
        final Context app = getApplicationContext();
        AppExecutors.io(() -> {
            final AnalysisResult r = id < 0 ? null : HistoryRepository.getById(app, id);
            AppExecutors.main(() -> {
                if (isFinishing() || isDestroyed()) return;
                if (r == null) {
                    Toast.makeText(this, "Analyse introuvable.", Toast.LENGTH_LONG).show();
                    finish();
                } else {
                    result = r;
                    bind(r);
                }
            });
        });
    }

    private void bind(AnalysisResult r) {
        RiskLevel level = RiskLevel.fromName(r.riskLevel);
        int color = RiskUi.color(this, level);

        TextView score = findViewById(R.id.scoreView);
        score.setText(String.valueOf(r.score));
        RiskUi.tint(score, color);
        ((TextView) findViewById(R.id.levelView)).setText(level.getLabel());
        ((TextView) findViewById(R.id.adviceView)).setText(level.getAdvice());
        ((TextView) findViewById(R.id.urlView)).setText(r.normalizedUrl);
        ((TextView) findViewById(R.id.dateView)).setText("Analysé le " + RiskUi.formatDate(r.createdAt));

        // --- Constats ---
        LinearLayout fc = findViewById(R.id.findingsContainer);
        fc.removeAllViews();
        LayoutInflater inf = LayoutInflater.from(this);
        if (r.findings != null) {
            for (Finding f : r.findings) {
                View row = inf.inflate(R.layout.item_finding, fc, false);
                TextView pts = row.findViewById(R.id.findingPoints);
                TextView label = row.findViewById(R.id.findingLabel);
                label.setText(f.label);
                if (f.points > 0) {
                    pts.setText("+" + f.points);
                    pts.setTextColor(ContextCompat.getColor(this, R.color.risk_high));
                } else if (f.points < 0) {
                    pts.setText(String.valueOf(f.points));
                    pts.setTextColor(ContextCompat.getColor(this, R.color.risk_low));
                } else {
                    pts.setText("•");
                    pts.setTextColor(ContextCompat.getColor(this, R.color.lg_text_secondary));
                }
                fc.addView(row);
            }
        }

        bindDomain(r, inf);
        bindUrlhaus(r, inf);
    }

    private void bindDomain(AnalysisResult r, LayoutInflater inf) {
        LinearLayout c = findViewById(R.id.domainContainer);
        c.removeAllViews();
        String st = r.rdapStatus == null ? "" : r.rdapStatus;
        switch (st) {
            case "OK":
                addRow(c, inf, "Domaine interrogé", r.rdapDomain);
                addRow(c, inf, "Registrar", r.registrar);
                addRow(c, inf, "Date de création", r.creationDate);
                if (r.domainAgeDays >= 0) addRow(c, inf, "Âge du domaine", formatAge(r.domainAgeDays));
                addRow(c, inf, "Dernière modification", r.lastChangedDate);
                addRow(c, inf, "Date d'expiration", r.expirationDate);
                if (r.domainStatuses != null && !r.domainStatuses.isEmpty()) {
                    addRow(c, inf, "Statuts", android.text.TextUtils.join(", ", r.domainStatuses));
                }
                break;
            case "NOT_FOUND":
                addRow(c, inf, "Domaine interrogé", r.rdapDomain);
                addNote(c, inf, "Aucune fiche RDAP trouvée pour ce domaine (certaines extensions ne publient pas encore de RDAP). Aucun point de risque n'a été ajouté.");
                break;
            case "SKIPPED_IP":
                addNote(c, inf, "L'hôte est une adresse IP : la recherche RDAP par nom de domaine ne s'applique pas.");
                break;
            case "INCOMPLETE":
                addNote(c, inf, "La réponse RDAP était incomplète ou illisible. Aucune information de domaine n'a pu être utilisée.");
                break;
            default:
                addNote(c, inf, "Service RDAP indisponible (réseau ou serveur). L'analyse a continué sans ces informations.");
        }
    }

    private void bindUrlhaus(AnalysisResult r, LayoutInflater inf) {
        LinearLayout c = findViewById(R.id.urlhausContainer);
        c.removeAllViews();
        String st = r.urlhausStatus == null ? "" : r.urlhausStatus;
        switch (st) {
            case "LISTED":
                addRow(c, inf, "Résultat", "URL référencée comme malveillante");
                addRow(c, inf, "Statut de l'URL", r.urlhausUrlStatus);
                addRow(c, inf, "Menace", r.urlhausThreat);
                addRow(c, inf, "Ajoutée le", r.urlhausDateAdded);
                if (r.urlhausTags != null && !r.urlhausTags.isEmpty()) {
                    addRow(c, inf, "Étiquettes", android.text.TextUtils.join(", ", r.urlhausTags));
                }
                addRow(c, inf, "Référence", r.urlhausReference);
                break;
            case "NOT_LISTED":
                addNote(c, inf, "Cette URL exacte n'est pas référencée dans URLhaus. Cela ne garantit pas qu'elle soit sûre.");
                break;
            case "NO_KEY":
                addNote(c, inf, "Vérification non effectuée : aucune clé d'API URLhaus configurée (Paramètres).");
                break;
            case "AUTH_FAILED":
                addNote(c, inf, "Vérification non effectuée : clé d'API URLhaus refusée. Vérifiez-la dans Paramètres.");
                break;
            case "INVALID":
                addNote(c, inf, "URLhaus a refusé cette URL comme invalide.");
                break;
            case "INCOMPLETE":
                addNote(c, inf, "Réponse URLhaus incomplète ou inattendue : aucun verdict.");
                break;
            default:
                addNote(c, inf, "Service URLhaus indisponible. L'analyse a continué sans cette vérification.");
        }
    }

    private static String formatAge(long days) {
        if (days >= 365) {
            long y = days / 365;
            return y + " an(s) (" + days + " jours)";
        }
        return days + " jour(s)";
    }

    private void addRow(LinearLayout parent, LayoutInflater inf, String label, String value) {
        if (value == null || value.trim().isEmpty()) return;
        View row = inf.inflate(R.layout.item_info_row, parent, false);
        ((TextView) row.findViewById(R.id.rowLabel)).setText(label);
        ((TextView) row.findViewById(R.id.rowValue)).setText(value);
        parent.addView(row);
    }

    private void addNote(LinearLayout parent, LayoutInflater inf, String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(14);
        t.setLineSpacing(3f, 1f);
        t.setTextColor(ContextCompat.getColor(this, R.color.lg_navy_secondary));
        t.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        parent.addView(t);
    }

    private void copyUrl() {
        if (result == null) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("URL", result.normalizedUrl));
            Toast.makeText(this, "URL copiée (ne l'ouvrez pas si le risque est élevé).", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDelete() {
        if (result == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Supprimer cette analyse ?")
                .setMessage("Elle sera retirée de l'historique.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    final Context app = getApplicationContext();
                    final long id = result.id;
                    AppExecutors.io(() -> {
                        HistoryRepository.delete(app, id);
                        AppExecutors.main(() -> {
                            if (!isFinishing() && !isDestroyed()) finish();
                        });
                    });
                })
                .show();
    }
}
