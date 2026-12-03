package com.inspectpro.mobile;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.inspectpro.mobile.model.Damage;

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

    public List<Damage> getDamages() {
        return new ArrayList<>(damages);
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_damage, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Damage d = damages.get(position);
        h.tvZone.setText(d.getZone() + " • " + d.getSeverity());
        h.tvDesc.setText(d.getDescription() == null || d.getDescription().isEmpty() ? "(sans description)" : d.getDescription());
        Glide.with(h.ivPhoto).load(new java.io.File(localPhotos.get(position))).centerCrop().into(h.ivPhoto);
    }

    @Override
    public int getItemCount() {
        return damages.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ImageView ivPhoto;
        final TextView tvZone, tvDesc;

        VH(@NonNull View v) {
            super(v);
            ivPhoto = v.findViewById(R.id.ivPhoto);
            tvZone = v.findViewById(R.id.tvZone);
            tvDesc = v.findViewById(R.id.tvDesc);
        }
    }
}

