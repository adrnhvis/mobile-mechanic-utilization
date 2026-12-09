package com.adrnhvis.mechanicutilization.ui.anomaly;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.model.response.AnomalyItem;
import com.adrnhvis.mechanicutilization.model.response.EnumValue;
import com.adrnhvis.mechanicutilization.util.Formatter;
import com.google.android.material.chip.Chip;

/** Baris anomali (PRD §4.5): label kode dan severity dari API, lokasi, tanggal, dan pesan. */
public class AnomalyAdapter extends ListAdapter<AnomalyItem, AnomalyAdapter.Holder> {

    public AnomalyAdapter() {
        super(new DiffUtil.ItemCallback<AnomalyItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull AnomalyItem a, @NonNull AnomalyItem b) {
                return a.id() == b.id();
            }

            @Override
            public boolean areContentsTheSame(@NonNull AnomalyItem a, @NonNull AnomalyItem b) {
                return a.equals(b);
            }
        });
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_anomaly, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final Chip severity;
        private final TextView meta;
        private final TextView message;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_title);
            severity = itemView.findViewById(R.id.chip_severity);
            meta = itemView.findViewById(R.id.tv_meta);
            message = itemView.findViewById(R.id.tv_message);
        }

        void bind(AnomalyItem a) {
            // Label selalu dari API (PRD §4.5), bukan dari daftar tetap di aplikasi.
            title.setText(label(a.code()));
            severity.setText(label(a.severity()));
            StringBuilder lokasi = new StringBuilder();
            if (a.sheetName() != null) {
                lokasi.append(a.sheetName());
            }
            if (a.excelRow() != null) {
                lokasi.append(" · baris ").append(a.excelRow());
            }
            if (a.workDate() != null) {
                lokasi.append(" · ").append(Formatter.tanggal(a.workDate()));
            }
            meta.setText(lokasi.toString());
            message.setText(a.message() == null ? "" : a.message());
        }

        private static String label(EnumValue e) {
            if (e == null) {
                return "-";
            }
            return e.label() != null ? e.label() : e.value();
        }
    }
}
