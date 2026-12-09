package com.adrnhvis.mechanicutilization.ui.runs;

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
import com.adrnhvis.mechanicutilization.model.response.RunDetail;
import com.adrnhvis.mechanicutilization.util.Formatter;

/**
 * Kartu rekomendasi kapasitas (PRD §4.4, item_recommendation).
 * Warna teks gap dari gap_color: danger merah, success hijau, selain itu abu-abu.
 */
public class RecommendationAdapter
        extends ListAdapter<RunDetail.Recommendation, RecommendationAdapter.Holder> {

    public RecommendationAdapter() {
        super(new DiffUtil.ItemCallback<RunDetail.Recommendation>() {
            @Override
            public boolean areItemsTheSame(@NonNull RunDetail.Recommendation a,
                                           @NonNull RunDetail.Recommendation b) {
                String labelA = a.label() == null ? null : a.label().value();
                String labelB = b.label() == null ? null : b.label().value();
                return labelA != null && labelA.equals(labelB);
            }

            @Override
            public boolean areContentsTheSame(@NonNull RunDetail.Recommendation a,
                                              @NonNull RunDetail.Recommendation b) {
                return a.equals(b);
            }
        });
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_recommendation, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        private final TextView title;
        private final TextView need;
        private final TextView capacity;
        private final TextView mechanics;
        private final TextView contract;
        private final TextView gap;

        Holder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.tv_rec_title);
            need = itemView.findViewById(R.id.tv_rec_need);
            capacity = itemView.findViewById(R.id.tv_rec_capacity);
            mechanics = itemView.findViewById(R.id.tv_rec_mechanics);
            contract = itemView.findViewById(R.id.tv_rec_contract);
            gap = itemView.findViewById(R.id.tv_rec_gap);
        }

        void bind(RunDetail.Recommendation r) {
            title.setText(r.label() == null ? Formatter.DASH : r.label().label());
            need.setText(itemView.getContext().getString(
                    R.string.run_rec_need, Formatter.jam(r.needHours())));
            capacity.setText(itemView.getContext().getString(
                    R.string.run_rec_capacity, Formatter.jam(r.capacityHoursPerMechanic())));
            mechanics.setText(itemView.getContext().getString(R.string.run_rec_mechanics,
                    atauDash(r.mechanicsPerDay()), atauDash(r.mechanicsPerShift())));
            contract.setText(itemView.getContext().getString(
                    R.string.run_rec_contract, atauDash(r.contractMechanicsPerShift())));
            gap.setText(r.gapText() == null ? Formatter.DASH : r.gapText());
            gap.setTextColor(ContextCompat.getColor(itemView.getContext(), warnaGap(r.gapColor())));
        }

        private static String atauDash(Integer nilai) {
            return nilai == null ? Formatter.DASH : String.valueOf(nilai);
        }

        private static int warnaGap(String gapColor) {
            if ("danger".equals(gapColor)) {
                return R.color.gap_danger;
            }
            if ("success".equals(gapColor)) {
                return R.color.gap_success;
            }
            return R.color.gap_gray;
        }
    }
}
