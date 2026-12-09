package com.adrnhvis.mechanicutilization.ui.runs;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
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
            title.setText(itemView.getContext().getString(R.string.run_title, r.id()));
            String statusValue = r.status() == null ? null : r.status().value();
            status.setText(r.status() == null ? Formatter.DASH : r.status().label());
            warnaiStatus(statusValue);
            range.setText(r.dateFrom() == null || r.dateTo() == null
                    ? Formatter.DASH
                    : itemView.getContext().getString(R.string.run_range,
                    Formatter.tanggal(r.dateFrom()), Formatter.tanggal(r.dateTo())));

            if (r.error() != null) {
                // Run gagal: tampilkan kode saja, angka tidak ada.
                summary.setText(r.error().message());
            } else if (r.selectedK() == null) {
                // Run antri atau berjalan: angka belum ada.
                summary.setText(R.string.run_pending_short);
            } else {
                summary.setText(itemView.getContext().getString(R.string.run_summary,
                        angka(r.nPoints()), String.valueOf(r.selectedK()),
                        Formatter.silhouette(r.silhouette())));
            }

            boolean lemah = "weak".equals(r.qualityFlag());
            warning.setVisibility(lemah ? View.VISIBLE : View.GONE);
            warning.setText(R.string.run_weak_short);
        }

        private static String angka(Integer nilai) {
            return nilai == null ? Formatter.DASH : String.valueOf(nilai);
        }

        /** Warna chip dari status.value: completed hijau, failed merah, lainnya abu-abu (PRD §4.3). */
        private void warnaiStatus(String statusValue) {
            int latar;
            int teks;
            if ("completed".equals(statusValue)) {
                latar = R.color.chip_run_completed_bg;
                teks = R.color.chip_run_completed_text;
            } else if ("failed".equals(statusValue)) {
                latar = R.color.chip_run_failed_bg;
                teks = R.color.chip_run_failed_text;
            } else {
                latar = R.color.chip_run_neutral_bg;
                teks = R.color.chip_run_neutral_text;
            }
            status.setChipBackgroundColor(ColorStateList.valueOf(
                    ContextCompat.getColor(itemView.getContext(), latar)));
            status.setTextColor(ContextCompat.getColor(itemView.getContext(), teks));
        }
    }
}
