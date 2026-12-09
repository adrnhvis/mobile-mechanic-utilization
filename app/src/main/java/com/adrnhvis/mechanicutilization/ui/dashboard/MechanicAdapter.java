package com.adrnhvis.mechanicutilization.ui.dashboard;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.adrnhvis.mechanicutilization.R;
import com.adrnhvis.mechanicutilization.model.response.DashboardMetrics.MechanicStat;
import com.adrnhvis.mechanicutilization.util.Formatter;

/**
 * Baris per mekanik (PRD §4.2). Angka diformat di Formatter; adapter tidak menghitung apa pun.
 */
public class MechanicAdapter extends ListAdapter<MechanicStat, MechanicAdapter.Holder> {

    public MechanicAdapter() {
        super(new DiffUtil.ItemCallback<MechanicStat>() {
            @Override
            public boolean areItemsTheSame(@NonNull MechanicStat a, @NonNull MechanicStat b) {
                return a.mechanicId() == b.mechanicId();
            }

            @Override
            public boolean areContentsTheSame(@NonNull MechanicStat a, @NonNull MechanicStat b) {
                return a.equals(b);
            }
        });
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_mechanic, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final TextView code;
        private final TextView name;
        private final TextView util;
        private final TextView eff;
        private final TextView recorded;

        Holder(@NonNull View itemView) {
            super(itemView);
            code = itemView.findViewById(R.id.tv_code);
            name = itemView.findViewById(R.id.tv_name);
            util = itemView.findViewById(R.id.tv_util);
            eff = itemView.findViewById(R.id.tv_eff);
            recorded = itemView.findViewById(R.id.tv_recorded);
        }

        void bind(MechanicStat m) {
            code.setText(m.code() == null ? Formatter.DASH : m.code());
            name.setText(m.name() == null ? Formatter.DASH : m.name());
            util.setText(Formatter.basisPointKePersen(m.utilizationBp()));
            eff.setText(Formatter.basisPointKePersen(m.efficiencyBp()));
            recorded.setText(itemView.getContext().getString(R.string.mechanic_recorded,
                    Formatter.menitKeJam(m.recordedMinutes())));
        }
    }
}
