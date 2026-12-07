package com.adrnhvis.mechanicutilization.ui.runs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.model.response.RunSummary;
import com.google.android.material.chip.Chip;
import com.adrnhvis.mechanicutilization.util.Formatter;

/**
 * Baris riwayat run (PRD §4.3): Run #id, rentang tanggal, status, dan ringkasan angka.
 */
public class RunAdapter extends ListAdapter<RunSummary, RunAdapter.Holder> {

    public interface OnRunClick {
        void onClick(RunSummary run);
    }

    private final OnRunClick onClick;

    public RunAdapter(OnRunClick onClick) {
        super(new DiffUtil.ItemCallback<RunSummary>() {
            @Override
            public boolean areItemsTheSame(@NonNull RunSummary a, @NonNull RunSummary b) {
                return a.id() == b.id();
            }

            @Override
            public boolean areContentsTheSame(@NonNull RunSummary a, @NonNull RunSummary b) {
                return a.equals(b);
            }
        });
        this.onClick = onClick;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_run, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        RunSummary run = getItem(position);
        holder.bind(run);
        holder.itemView.setOnClickListener(v -> onClick.onClick(run));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final Chip status;
        private final TextView range;
        private final TextView summary;
        private final TextView warning;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_title);
            status = itemView.findViewById(R.id.chip_status);
            range = itemView.findViewById(R.id.tv_range);
            summary = itemView.findViewById(R.id.tv_summary);
            warning = itemView.findViewById(R.id.tv_warning);
        }

        void bind(RunSummary r) {
            title.setText("Run #" + r.id());
            status.setText(r.status() == null ? Formatter.DASH : r.status().label());
            range.setText(r.dateFrom() == null || r.dateTo() == null
                    ? Formatter.DASH
                    : r.dateFrom() + " s.d. " + r.dateTo());

            if (r.error() != null) {
                // Run gagal: tampilkan kode saja, angka tidak ada.
                summary.setText(r.error().message());
            } else if (r.selectedK() == null) {
                // Run antri atau berjalan: angka belum ada.
                summary.setText("Masih diproses");
            } else {
                summary.setText(r.nPoints() + " hari · k=" + r.selectedK()
                        + " · silhouette " + Formatter.silhouette(r.silhouette()));
            }

            boolean lemah = "weak".equals(r.qualityFlag());
            warning.setVisibility(lemah ? View.VISIBLE : View.GONE);
            warning.setText("⚠ Struktur cluster lemah");
        }
    }
}
