package com.linkguard.app.activities;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.linkguard.app.R;
import com.linkguard.app.util.Prefs;

public class SettingsActivity extends AppCompatActivity {

    private TextInputEditText keyInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        keyInput = findViewById(R.id.keyInput);
        keyInput.setText(Prefs.getUrlhausKey(this));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnSaveKey).setOnClickListener(v -> {
            String k = keyInput.getText() == null ? "" : keyInput.getText().toString().trim();
            if (k.isEmpty()) {
                Toast.makeText(this, "Saisissez une clé, ou utilisez « Supprimer la clé ».", Toast.LENGTH_SHORT).show();
                return;
            }
            Prefs.setUrlhausKey(this, k);
            Toast.makeText(this, "Clé enregistrée.", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnRemoveKey).setOnClickListener(v -> {
            Prefs.clearUrlhausKey(this);
            keyInput.setText("");
            Toast.makeText(this, "Clé supprimée.", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnOpenPortal).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://auth.abuse.ch/")));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "Aucun navigateur disponible.", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
