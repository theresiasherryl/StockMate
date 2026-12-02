package com.example.stockmate.product;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockmate.R;
import com.example.stockmate.util.UiUtils;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Adapter for item_product.xml.
 * - Used by ProductActivity with a listener (Edit/Delete buttons visible).
 * - Used by DashboardActivity with listener = null (buttons hidden).
 */
public class ProductAdapter extends ListAdapter<Product, ProductAdapter.VH> {

    public interface Listener {
        void onEdit(Product product);
        void onDelete(Product product);
    }

    private static final DiffUtil.ItemCallback<Product> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull Product oldItem, @NonNull Product newItem) {
                    return oldItem.id == newItem.id;
                }

                @Override
                public boolean areContentsTheSame(@NonNull Product oldItem, @NonNull Product newItem) {
                    return oldItem.id == newItem.id
                            && oldItem.stock == newItem.stock
                            && oldItem.minStock == newItem.minStock
                            && Double.compare(oldItem.price, newItem.price) == 0
                            && Objects.equals(oldItem.name, newItem.name)
                            && Objects.equals(oldItem.category, newItem.category)
                            && Objects.equals(oldItem.unit, newItem.unit);
                }
            };

    private final Listener listener;

    public ProductAdapter(Listener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    public void setItems(List<Product> newItems) {
        submitList(newItems == null ? null : new ArrayList<>(newItems));
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_product, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int position) {
        Product p = getItem(position);
        Context ctx = h.itemView.getContext();

        h.tvName.setText(p.name);
        h.tvCategory.setText(p.category);
        h.tvPrice.setText(UiUtils.formatRupiah(p.price));
        h.tvStock.setText(ctx.getString(R.string.stock_format, p.stock, p.getUnitOrEmpty()).trim());

        // Status badge: tint color updated in code (bg_badge defaults to green)
        int colorRes;
        int labelRes;
        switch (p.getStatus()) {
            case Product.STATUS_OUT:
                colorRes = R.color.stock_out;
                labelRes = R.string.status_out_of_stock;
                break;
            case Product.STATUS_LOW:
                colorRes = R.color.stock_low;
                labelRes = R.string.status_low_stock;
                break;
            default:
                colorRes = R.color.stock_ok;
                labelRes = R.string.status_in_stock;
                break;
        }
        h.tvStatus.setText(labelRes);
        Drawable bg = h.tvStatus.getBackground().mutate(); // mutate: avoid affecting other items
        bg.setTint(ContextCompat.getColor(ctx, colorRes));

        if (listener == null) {
            h.btnEdit.setVisibility(View.GONE);
            h.btnDelete.setVisibility(View.GONE);
        } else {
            h.btnEdit.setVisibility(View.VISIBLE);
            h.btnDelete.setVisibility(View.VISIBLE);
            h.btnEdit.setOnClickListener(v -> listener.onEdit(p));
            h.btnDelete.setOnClickListener(v -> listener.onDelete(p));
        }
    }

    public static class VH extends RecyclerView.ViewHolder {
        final TextView tvName, tvCategory, tvPrice, tvStock, tvStatus;
        final MaterialButton btnEdit, btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tvItemName);
            tvCategory = itemView.findViewById(R.id.tvItemCategory);
            tvPrice = itemView.findViewById(R.id.tvItemPrice);
            tvStock = itemView.findViewById(R.id.tvItemStock);
            tvStatus = itemView.findViewById(R.id.tvItemStatus);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnDelete = itemView.findViewById(R.id.btnDelete);
        }
    }
}
