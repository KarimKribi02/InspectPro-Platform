package com.inspectpro.mobile;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

    /** Libellé du statut contrat. */
    public static String statusLabel(String status) {
        if ("RESERVED".equals(status)) return "À remettre";
        if ("ACTIVE".equals(status)) return "En location";
        return status == null ? "-" : status;
    }

    public static int statusColor(String status) {
        if ("RESERVED".equals(status)) return R.color.status_reserved;
        if ("ACTIVE".equals(status)) return R.color.status_active;
        return R.color.status_other;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_contract, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Contract c = items.get(position);
        h.tvClient.setText(c.getClientName());
        Vehicle v = c.getVehicle();
        if (v != null) {
            h.tvVehicle.setText(v.getBrand() + " " + v.getModel());
            h.tvPlate.setText(v.getLicensePlate());
        } else {
            h.tvVehicle.setText("Véhicule inconnu");
            h.tvPlate.setText("");
        }
        h.tvStatus.setText(statusLabel(c.getStatus()));
        h.tvStatus.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(h.itemView.getContext(), statusColor(c.getStatus()))));
        h.itemView.setOnClickListener(v1 -> listener.onClick(c));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvClient, tvVehicle, tvPlate, tvStatus;

        VH(@NonNull View itemView) {
            super(itemView);
            tvClient = itemView.findViewById(R.id.tvClient);
            tvVehicle = itemView.findViewById(R.id.tvVehicle);
            tvPlate = itemView.findViewById(R.id.tvPlate);
            tvStatus = itemView.findViewById(R.id.tvStatus);
        }
    }
}

