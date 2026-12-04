package com.inspectpro.mobile;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.inspectpro.mobile.model.Damage;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class DamageAdapter extends RecyclerView.Adapter<DamageAdapter.VH> {

    private final List<Damage> damages = new ArrayList<>();
    private final List<String> localPhotos = new ArrayList<>();

    public void add(Damage d, String localPhotoPath) {
        damages.add(d);
        localPhotos.add(localPhotoPath);
        notifyItemInserted(damages.size() - 1);
    }

    public void removeAt(int position) {
        if (position < 0 || position >= damages.size()) return;
        damages.remove(position);
        localPhotos.remove(position);
        notifyItemRemoved(position);
        notifyItemRangeChanged(position, damages.size() - position);
    }

    public List<Damage> getDamages() {
        return new ArrayList<>(damages);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_damage, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Context ctx = h.itemView.getContext();
        Damage d = damages.get(position);

        h.tvZoneBadge.setText(FormatUtils.formatZoneLabel(d.getZone()));

        String sev = d.getSeverity();
        if ("HIGH".equals(sev)) {
            h.tvSeverityBadge.setText("Critique");
            h.tvSeverityBadge.setBackgroundResource(R.drawable.bg_status_red);
            h.tvSeverityBadge.setTextColor(ContextCompat.getColor(ctx, R.color.red_text));
        } else if ("LOW".equals(sev)) {
            h.tvSeverityBadge.setText("Mineur");
            h.tvSeverityBadge.setBackgroundResource(R.drawable.bg_status_emerald);
            h.tvSeverityBadge.setTextColor(ContextCompat.getColor(ctx, R.color.emerald_text));
        } else {
            h.tvSeverityBadge.setText("Moyen");
            h.tvSeverityBadge.setBackgroundResource(R.drawable.bg_status_amber);
            h.tvSeverityBadge.setTextColor(ContextCompat.getColor(ctx, R.color.amber_text));
        }

        String desc = d.getDescription();
        if (desc == null || desc.trim().isEmpty()) {
            h.tvDesc.setVisibility(View.GONE);
        } else {
            h.tvDesc.setVisibility(View.VISIBLE);
            h.tvDesc.setText(desc);
        }

        Glide.with(h.ivPhoto)
                .load(new File(localPhotos.get(position)))
                .centerCrop()
                .into(h.ivPhoto);

        h.btnDelete.setOnClickListener(v -> {
            int pos = h.getBindingAdapterPosition();
            if (pos != RecyclerView.NO_POSITION) {
                removeAt(pos);
            }
        });
    }

    @Override
    public int getItemCount() {
        return damages.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView ivPhoto;
        final TextView tvZoneBadge, tvSeverityBadge, tvDesc;
        final ImageButton btnDelete;

        VH(@NonNull View v) {
            super(v);
            ivPhoto = v.findViewById(R.id.ivPhoto);
            tvZoneBadge = v.findViewById(R.id.tvZoneBadge);
            tvSeverityBadge = v.findViewById(R.id.tvSeverityBadge);
            tvDesc = v.findViewById(R.id.tvDesc);
            btnDelete = v.findViewById(R.id.btnDelete);
        }
    }
}
