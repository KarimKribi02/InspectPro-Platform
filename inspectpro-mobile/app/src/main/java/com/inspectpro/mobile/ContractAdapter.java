package com.inspectpro.mobile;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.inspectpro.mobile.model.Contract;
import com.inspectpro.mobile.model.Vehicle;

import java.util.ArrayList;
import java.util.List;

public class ContractAdapter extends RecyclerView.Adapter<ContractAdapter.VH> {

    public interface OnContractClick {
        void onClick(Contract contract);
    }

    private final List<Contract> items = new ArrayList<>();
    private final OnContractClick listener;

    public ContractAdapter(OnContractClick listener) {
        this.listener = listener;
    }

    public void setItems(List<Contract> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    public static String statusLabel(String status) {
        if ("RESERVED".equals(status)) return "À remettre";
        if ("ACTIVE".equals(status)) return "En location";
        return status == null ? "-" : status;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contract, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Context ctx = h.itemView.getContext();
        Contract c = items.get(position);

        Vehicle v = c.getVehicle();
        if (v != null) {
            String title = ((v.getBrand() != null ? v.getBrand() : "") + " " +
                    (v.getModel() != null ? v.getModel() : "")).trim();
            h.tvVehicle.setText(title.isEmpty() ? "Véhicule" : title);
            String plate = v.getLicensePlate();
            if (plate != null && !plate.trim().isEmpty()) {
                h.tvPlate.setVisibility(View.VISIBLE);
                h.tvPlate.setText(plate);
            } else {
                h.tvPlate.setVisibility(View.GONE);
            }
        } else {
            h.tvVehicle.setText("Véhicule inconnu");
            h.tvPlate.setVisibility(View.GONE);
        }

        h.tvClient.setText(c.getClientName() != null ? c.getClientName() : "-");
        h.tvDates.setText(FormatUtils.formatShortDate(c.getStartDate()) + " → " + FormatUtils.formatShortDate(c.getEndDate()));

        boolean isActive = "ACTIVE".equals(c.getStatus());
        if (isActive) {
            h.badgeStatus.setBackgroundResource(R.drawable.bg_status_amber);
            h.ivStatusIcon.setImageResource(R.drawable.ic_calendar);
            h.ivStatusIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.amber_text));
            h.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.amber_text));
            h.tvStatus.setText("En location");
        } else {
            h.badgeStatus.setBackgroundResource(R.drawable.bg_status_emerald);
            h.ivStatusIcon.setImageResource(R.drawable.ic_check_circle);
            h.ivStatusIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.emerald_text));
            h.tvStatus.setTextColor(ContextCompat.getColor(ctx, R.color.emerald_text));
            h.tvStatus.setText(statusLabel(c.getStatus()));
        }

        h.itemView.setOnClickListener(view -> listener.onClick(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvVehicle, tvPlate, tvClient, tvDates, tvStatus;
        final LinearLayout badgeStatus;
        final ImageView ivStatusIcon;

        VH(@NonNull View itemView) {
            super(itemView);
            tvVehicle = itemView.findViewById(R.id.tvVehicle);
            tvPlate = itemView.findViewById(R.id.tvPlate);
            tvClient = itemView.findViewById(R.id.tvClient);
            tvDates = itemView.findViewById(R.id.tvDates);
            tvStatus = itemView.findViewById(R.id.tvStatus);
            badgeStatus = itemView.findViewById(R.id.badgeStatus);
            ivStatusIcon = itemView.findViewById(R.id.ivStatusIcon);
        }
    }
}
