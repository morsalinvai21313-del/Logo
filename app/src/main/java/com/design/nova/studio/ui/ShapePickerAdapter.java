package com.design.nova.studio.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.design.nova.studio.R;
import com.design.nova.studio.model.ShapeOption;

import java.util.List;

/**
 * RecyclerView adapter powering the 3-column Shapes Studio grid dialog.
 */
public class ShapePickerAdapter extends RecyclerView.Adapter<ShapePickerAdapter.ShapeViewHolder> {

    public interface OnShapeSelectedListener {
        void onShapeSelected(ShapeOption shape);
    }

    private final List<ShapeOption> shapes;
    private final OnShapeSelectedListener listener;

    public ShapePickerAdapter(List<ShapeOption> shapes, OnShapeSelectedListener listener) {
        this.shapes = shapes;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ShapeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_shape_cell, parent, false);
        return new ShapeViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ShapeViewHolder holder, int position) {
        ShapeOption option = shapes.get(position);
        holder.imgShape.setImageResource(option.getDrawableRes());
        holder.txtName.setText(option.getLabelRes());
        holder.itemView.setContentDescription(holder.itemView.getContext().getString(option.getLabelRes()));
        holder.itemView.setOnClickListener(v -> listener.onShapeSelected(option));
    }

    @Override
    public int getItemCount() {
        return shapes.size();
    }

    static class ShapeViewHolder extends RecyclerView.ViewHolder {
        final ImageView imgShape;
        final TextView txtName;

        ShapeViewHolder(@NonNull View itemView) {
            super(itemView);
            imgShape = itemView.findViewById(R.id.imgShapeIcon);
            txtName = itemView.findViewById(R.id.txtShapeName);
        }
    }
}
