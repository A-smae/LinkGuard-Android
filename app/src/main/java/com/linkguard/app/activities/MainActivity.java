package com.linkguard.app.activities;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.linkguard.app.R;
import com.linkguard.app.analysis.AnalysisManager;
import com.linkguard.app.model.AnalysisResult;
import com.linkguard.app.util.Prefs;

public class MainActivity extends AppCompatActivity {

    private TextInputLayout inputLayout;
    private TextInputEditText urlInput;
    private MaterialButton btnAnalyze;
    private ProgressBar progress;
    private TextView keyStatus;
    private boolean loading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        inputLayout = findViewById(R.id.inputLayout);
        urlInput = findViewById(R.id.urlInput);
        btnAnalyze = findViewById(R.id.btnAnalyze);
        progress = findViewById(R.id.progress);
        keyStatus = findViewById(R.id.keyStatus);

        btnAnalyze.setOnClickListener(v -> startAnalysis());
        findViewById(R.id.btnPaste).setOnClickListener(v -> pasteFromClipboard());
        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));
        findViewById(R.id.btnSettings).setOnClickListener(v ->
                startActivity(new Intent(this, SettingsActivity.class)));
        urlInput.setOnEditorActionListener((tv, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_GO) {
                startAnalysis();
                return true;
            }
            return false;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean hasKey = !Prefs.getUrlhausKey(this).isEmpty();
        keyStatus.setText(hasKey
                ? "URLhaus : clé configurée, la vérification est active."
                : "URLhaus : aucune clé configurée. Ajoutez-la dans Paramètres (icône clé) pour activer la vérification.");
    }

    private void pasteFromClipboard() {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null && cm.hasPrimaryClip() && cm.getPrimaryClip() != null
                && cm.getPrimaryClip().getItemCount() > 0) {
            CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (text != null && text.length() > 0) {
                urlInput.setText(text.toString().trim());
                urlInput.setSelection(urlInput.length());
                return;
            }
        }
        Toast.makeText(this, "Le presse-papiers est vide.", Toast.LENGTH_SHORT).show();
    }

    private void startAnalysis() {
        if (loading) return;
        inputLayout.setError(null);
        String text = urlInput.getText() == null ? "" : urlInput.getText().toString();
        setLoading(true);
        AnalysisManager.analyze(getApplicationContext(), text, new AnalysisManager.Callback() {
            @Override
            public void onSuccess(AnalysisResult result) {
                if (isFinishing() || isDestroyed()) return;
                setLoading(false);
                Intent i = new Intent(MainActivity.this, ResultActivity.class);
                i.putExtra(ResultActivity.EXTRA_ID, result.id);
                startActivity(i);
            }

            @Override
            public void onInvalidInput(String message) {
                if (isFinishing() || isDestroyed()) return;
                setLoading(false);
                inputLayout.setError(message);
            }

            @Override
            public void onError(String message) {
                if (isFinishing() || isDestroyed()) return;
                setLoading(false);
                Toast.makeText(MainActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setLoading(boolean on) {
        loading = on;
        progress.setVisibility(on ? View.VISIBLE : View.GONE);
        btnAnalyze.setEnabled(!on);
        btnAnalyze.setText(on ? "Analyse en cours…" : getString(R.string.analyze));
    }
}
