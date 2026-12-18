package com.linkguard.app.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.linkguard.app.R;
import com.linkguard.app.database.HistoryRepository;
import com.linkguard.app.model.HistoryItem;
import com.linkguard.app.model.RiskLevel;
import com.linkguard.app.util.AppExecutors;
import com.linkguard.app.util.RiskUi;

import java.util.ArrayList;
import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView recycler;
    private View emptyView;
    private final Adapter adapter = new Adapter();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        recycler = findViewById(R.id.recycler);
        emptyView = findViewById(R.id.emptyView);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnDeleteAll).setOnClickListener(v -> confirmDeleteAll());
    }

    @Override
    protected void onResume() {
        super.onResume();
        load();
    }

    private void load() {
        final Context app = getApplicationContext();
        AppExecutors.io(() -> {
            final List<HistoryItem> items = HistoryRepository.getAll(app);
            AppExecutors.main(() -> {
                if (isFinishing() || isDestroyed()) return;
                adapter.setItems(items);
                emptyView.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
            });
        });
    }

    private void confirmDelete(final HistoryItem item) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Supprimer cette analyse ?")
                .setMessage(item.host)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (d, w) -> {
                    final Context app = getApplicationContext();
                    AppExecutors.io(() -> {
                        HistoryRepository.delete(app, item.id);
                        AppExecutors.main(this::load);
                    });
                })
                .show();
    }

    private void confirmDeleteAll() {
        if (adapter.getItemCount() == 0) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Vider l'historique ?")
                .setMessage("Toutes les analyses enregistrées seront supprimées.")
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_all, (d, w) -> {
                    final Context app = getApplicationContext();
                    AppExecutors.io(() -> {
                        HistoryRepository.deleteAll(app);
                        AppExecutors.main(this::load);
                    });
                })
                .show();
    }

    private class Adapter extends RecyclerView.Adapter<Adapter.VH> {
        private final List<HistoryItem> items = new ArrayList<>();

        void setItems(List<HistoryItem> list) {
            items.clear();
            items.addAll(list);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            final HistoryItem it = items.get(position);
            RiskLevel level = RiskLevel.fromName(it.riskLevel);
            h.badge.setText(String.valueOf(it.score));
            RiskUi.tint(h.badge, RiskUi.color(HistoryActivity.this, level));
            h.host.setText(it.host);
            h.url.setText(it.url);
            h.meta.setText(level.getLabel() + " • " + RiskUi.formatDate(it.createdAt));
            h.itemView.setOnClickListener(v -> {
                Intent i = new Intent(HistoryActivity.this, ResultActivity.class);
                i.putExtra(ResultActivity.EXTRA_ID, it.id);
                startActivity(i);
            });
            h.delete.setOnClickListener(v -> confirmDelete(it));
        }

        @Override
        public int getItemCount() { return items.size(); }

        class VH extends RecyclerView.ViewHolder {
            final TextView badge, host, url, meta;
            final ImageButton delete;

            VH(@NonNull View v) {
                super(v);
                badge = v.findViewById(R.id.badge);
                host = v.findViewById(R.id.itemHost);
                url = v.findViewById(R.id.itemUrl);
                meta = v.findViewById(R.id.itemMeta);
                delete = v.findViewById(R.id.itemDelete);
            }
        }
    }
}
