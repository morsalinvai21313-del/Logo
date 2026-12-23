package com.design.nova.studio.layers;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.design.nova.studio.R;
import com.design.nova.studio.canvas.LayerRenderer;
import com.design.nova.studio.models.LayerModel;

import java.util.List;

/**
 * Full-featured Layer Management RecyclerView adapter.
 * Displays layers top-to-bottom (reversed relative to ProjectModel.layers bottom-to-top render order).
 */
public class LayersListAdapter extends RecyclerView.Adapter<LayersListAdapter.VH> {

    public interface Listener {
        void onSelectLayer(LayerModel layer);
        void onToggleMultiSelect(LayerModel layer, boolean checked);
        void onToggleLock(LayerModel layer);
        void onToggleVisibility(LayerModel layer);
        void onRenameOrEdit(LayerModel layer);
        void onDelete(LayerModel layer);
        void onStartDrag(RecyclerView.ViewHolder holder);
    }

    private final List<LayerModel> displayLayers; // index 0 = top-most layer
    private final Listener listener;
    private String selectedLayerId = null;
    private boolean multiSelectMode = false;
    private int accentColor = 0xFF2F5AF6;
    private int accentSoftColor = 0xFFEEF2FF;

    public LayersListAdapter(List<LayerModel> displayLayers, Listener listener) {
        this.displayLayers = displayLayers;
        this.listener = listener;
    }

    public void setAccentColors(int accent, int accentSoft) {
        this.accentColor = accent;
        this.accentSoftColor = accentSoft;
        notifyDataSetChanged();
    }

    public void setSelectedLayerId(String id) {
        this.selectedLayerId = id;
    }

    public void setMultiSelectMode(boolean enabled) {
        this.multiSelectMode = enabled;
        notifyDataSetChanged();
    }

    public boolean isMultiSelectMode() {
        return multiSelectMode;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_layer_row, parent, false);
        return new VH(v);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        LayerModel layer = displayLayers.get(position);
        Context ctx = h.itemView.getContext();

        h.txtName.setText(layer.name);
        h.txtType.setText(typeLabel(ctx, layer.type) + (layer.locked ? " • Locked" : ""));

        // Render crisp mini thumbnail directly from LayerRenderer
        try {
            Bitmap thumb = LayerRenderer.renderLayerThumbnail(ctx, layer, 84);
            h.imgThumb.setImageBitmap(thumb);
        } catch (Exception e) {
            h.imgThumb.setImageResource(fallbackIcon(layer.type));
        }

        boolean isSelected = layer.id.equals(selectedLayerId) || (multiSelectMode && layer.multiSelected);
        float d = ctx.getResources().getDisplayMetrics().density;
        if (isSelected) {
            h.root.setBackground(com.design.nova.studio.utils.AppThemeManager.createRoundedPill(
                    accentSoftColor, accentColor, Math.round(10 * d), Math.round(1.5f * d)));
        } else {
            h.root.setBackgroundResource(R.drawable.bg_card_rounded);
        }
        h.root.setAlpha(layer.visible ? 1.0f : 0.6f);

        // Lock state
        h.btnLock.setImageResource(layer.locked ? R.drawable.ic_lock : R.drawable.ic_unlock);
        h.btnLock.setColorFilter(layer.locked ? accentColor : ContextCompat.getColor(ctx, R.color.text_tertiary));

        // Visibility state
        h.btnVisibility.setImageResource(layer.visible ? R.drawable.ic_eye : R.drawable.ic_eye_off);
        h.btnVisibility.setColorFilter(layer.visible ? accentColor : ContextCompat.getColor(ctx, R.color.text_tertiary));

        // Multi-select checkbox
        h.cbMulti.setOnCheckedChangeListener(null);
        h.cbMulti.setVisibility(multiSelectMode ? View.VISIBLE : View.GONE);
        h.cbMulti.setButtonTintList(android.content.res.ColorStateList.valueOf(accentColor));
        h.cbMulti.setChecked(layer.multiSelected);
        h.cbMulti.setOnCheckedChangeListener((buttonView, isChecked) -> {
            layer.multiSelected = isChecked;
            listener.onToggleMultiSelect(layer, isChecked);
        });

        h.root.setOnClickListener(v -> {
            if (multiSelectMode) {
                boolean next = !layer.multiSelected;
                layer.multiSelected = next;
                h.cbMulti.setChecked(next);
            } else {
                listener.onSelectLayer(layer);
            }
        });

        h.btnLock.setOnClickListener(v -> listener.onToggleLock(layer));
        h.btnRename.setOnClickListener(v -> listener.onRenameOrEdit(layer));
        h.btnVisibility.setOnClickListener(v -> listener.onToggleVisibility(layer));
        h.btnDelete.setOnClickListener(v -> listener.onDelete(layer));
        h.dragHandle.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                listener.onStartDrag(h);
            }
            return false;
        });
    }

    @Override
    public int getItemCount() {
        return displayLayers.size();
    }

    private String typeLabel(Context ctx, LayerModel.LayerType t) {
        switch (t) {
            case SHAPE: return ctx.getString(R.string.layer_type_shape);
            case IMAGE: return ctx.getString(R.string.layer_type_image);
            case DRAWING: return "Drawing Layer";
            case GROUP: return "Group Layer";
            case TEXT:
            default: return ctx.getString(R.string.layer_type_text);
        }
    }

    private int fallbackIcon(LayerModel.LayerType t) {
        switch (t) {
            case SHAPE: return R.drawable.ic_shapes_group;
            case IMAGE: return R.drawable.ic_nav_image;
            case DRAWING: return R.drawable.ic_brush;
            case GROUP: return R.drawable.ic_layers;
            default: return R.drawable.ic_nav_text;
        }
    }

    static class VH extends RecyclerView.ViewHolder {
        final View root;
        final View dragHandle;
        final CheckBox cbMulti;
        final ImageView imgThumb;
        final TextView txtName;
        final TextView txtType;
        final ImageButton btnLock;
        final ImageButton btnRename;
        final ImageButton btnVisibility;
        final ImageButton btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.layerRowCard);
            dragHandle = itemView.findViewById(R.id.btnLayerDrag);
            cbMulti = itemView.findViewById(R.id.cbLayerMultiSelect);
            imgThumb = itemView.findViewById(R.id.imgLayerThumb);
            txtName = itemView.findViewById(R.id.txtLayerName);
            txtType = itemView.findViewById(R.id.txtLayerType);
            btnLock = itemView.findViewById(R.id.btnLayerLock);
            btnRename = itemView.findViewById(R.id.btnLayerRename);
            btnVisibility = itemView.findViewById(R.id.btnLayerVisibility);
            btnDelete = itemView.findViewById(R.id.btnLayerDelete);
        }
    }
}
