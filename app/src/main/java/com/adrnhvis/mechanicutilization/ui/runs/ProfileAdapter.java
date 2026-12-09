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
import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.util.Formatter;

/**
 * Kartu profil cluster (PRD §4.4, item_cluster_profile). Semua angka diformat di Formatter.
 */
public class ProfileAdapter extends ListAdapter<RunDetail.Profile, ProfileAdapter.Holder> {

    public ProfileAdapter() {
        super(new DiffUtil.ItemCallback<RunDetail.Profile>() {
            @Override
            public boolean areItemsTheSame(@NonNull RunDetail.Profile a, @NonNull RunDetail.Profile b) {
                String labelA = a.label() == null ? null : a.label().value();
                String labelB = b.label() == null ? null : b.label().value();
                return labelA != null && labelA.equals(labelB);
            }

            @Override
            public boolean areContentsTheSame(@NonNull RunDetail.Profile a, @NonNull RunDetail.Profile b) {
                return a.equals(b);
            }
        });
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_cluster_profile, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final TextView members;
        private final TextView censored;
        private final TextView features;
        private final TextView warning;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_profile_title);
            members = itemView.findViewById(R.id.tv_profile_members);
            censored = itemView.findViewById(R.id.tv_profile_censored);
            features = itemView.findViewById(R.id.tv_profile_features);
            warning = itemView.findViewById(R.id.tv_profile_warning);
        }

        void bind(RunDetail.Profile p) {
            String label = p.label() == null ? Formatter.DASH : p.label().label();
            title.setText(label);
            members.setText(itemView.getContext().getString(
                    R.string.run_profile_members, label, p.memberCount(), p.memberPercent()));
            censored.setText(itemView.getContext().getString(R.string.run_profile_censored_vst,
                    Formatter.angkaRingkas(p.censoredPercent()),
                    Formatter.angkaRingkas(p.vstDefaultPercent())));

            String daftarFitur = daftarFitur(p);
            features.setText(daftarFitur);
            features.setVisibility(daftarFitur.isEmpty() ? View.GONE : View.VISIBLE);

            warning.setText(R.string.run_profile_warning);
            warning.setVisibility(p.vstDefaultWarning() ? View.VISIBLE : View.GONE);
        }

        /** Satu baris per fitur: "vst_demand_minutes: 1820". */
        private static String daftarFitur(RunDetail.Profile p) {
            if (p.featureMeans() == null || p.featureMeans().isEmpty()) {
                return "";
            }
            StringBuilder sb = new StringBuilder();
            for (RunDetail.FeatureMean f : p.featureMeans()) {
                if (sb.length() > 0) {
                    sb.append('\n');
                }
                sb.append(f.feature() == null ? Formatter.DASH : f.feature())
                        .append(": ").append(Formatter.angkaRingkas(f.value()));
            }
            return sb.toString();
        }
    }
}
