
package com.example.stockmate.transaction;

import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockmate.R;
import com.example.stockmate.database.DatabaseHelper;

import java.util.ArrayList;

public class HistoryActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private RecyclerView rvHistory;
    private TextView tvEmpty;
    private Spinner spnFilterType;

    private HistoryAdapter adapter;
    private final ArrayList<HistoryItem> allHistory = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        db = new DatabaseHelper(this);

        rvHistory = findViewById(R.id.rvHistory);
        tvEmpty = findViewById(R.id.tvEmpty);
        spnFilterType = findViewById(R.id.spnFilterType);

        rvHistory.setLayoutManager(new LinearLayoutManager(this));

        adapter = new HistoryAdapter();
        rvHistory.setAdapter(adapter);

        loadHistory();

        spnFilterType.setOnItemSelectedListener(
                new android.widget.AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            android.widget.AdapterView<?> parent,
                            View view, int position, long id) {
                        filterHistory(position);
                    }

                    @Override
                    public void onNothingSelected(
                            android.widget.AdapterView<?> parent) {
                    }
                }
        );
    }

    private void loadHistory() {
        allHistory.clear();

        Cursor cursor = db.getHistory();

        if (cursor != null) {
            try {
                while (cursor.moveToNext()) {
                    String product = cursor.getString(
                            cursor.getColumnIndexOrThrow("product_name"));

                    String type = cursor.getString(
                            cursor.getColumnIndexOrThrow("type"));

                    int quantity = cursor.getInt(
                            cursor.getColumnIndexOrThrow("quantity"));

                    String date = cursor.getString(
                            cursor.getColumnIndexOrThrow("transaction_date"));

                    String note = cursor.getString(
                            cursor.getColumnIndexOrThrow("note"));

                    allHistory.add(new HistoryItem(
                            product, type, quantity, date, note));
                }
            } finally {
                cursor.close();
            }
        }

        filterHistory(spnFilterType.getSelectedItemPosition());
    }

    private void filterHistory(int position) {
        ArrayList<HistoryItem> filtered = new ArrayList<>();

        for (HistoryItem item : allHistory) {
            if (position == 0
                    || (position == 1 && item.type.equalsIgnoreCase("IN"))
                    || (position == 2 && item.type.equalsIgnoreCase("OUT"))) {
                filtered.add(item);
            }
        }

        adapter.setItems(filtered);

        boolean isEmpty = filtered.isEmpty();
        tvEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvHistory.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }

    private static class HistoryItem {
        String product;
        String type;
        int quantity;
        String date;
        String note;

        HistoryItem(String product, String type, int quantity,
                    String date, String note) {
            this.product = product;
            this.type = type;
            this.quantity = quantity;
            this.date = date;
            this.note = note;
        }
    }

    private class HistoryAdapter
            extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {

        private final ArrayList<HistoryItem> items = new ArrayList<>();

        void setItems(ArrayList<HistoryItem> newItems) {
            items.clear();
            items.addAll(newItems);
            notifyDataSetChanged();
        }

        @Override
        public HistoryViewHolder onCreateViewHolder(
                ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_history, parent, false);
            return new HistoryViewHolder(view);
        }

        @Override
        public void onBindViewHolder(
                HistoryViewHolder holder, int position) {

            HistoryItem item = items.get(position);

            holder.tvProduct.setText(item.product);
            holder.tvDate.setText(item.date);
            holder.tvNote.setText(
                    item.note == null || item.note.trim().isEmpty()
                            ? "No note" : item.note);

            boolean isStockIn = item.type.equalsIgnoreCase("IN");

            holder.tvType.setText(isStockIn ? "IN" : "OUT");
            holder.tvQuantity.setText(
                    (isStockIn ? "+" : "-") + item.quantity);

            int color = Color.parseColor(
                    isStockIn ? "#2E7D32" : "#C62828");

            holder.tvType.setBackgroundTintList(
                    android.content.res.ColorStateList.valueOf(color));

            holder.tvQuantity.setTextColor(color);
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class HistoryViewHolder extends RecyclerView.ViewHolder {

            TextView tvProduct, tvDate, tvNote, tvQuantity, tvType;

            HistoryViewHolder(View itemView) {
                super(itemView);

                tvProduct = itemView.findViewById(R.id.tvHistProduct);
                tvDate = itemView.findViewById(R.id.tvHistDate);
                tvNote = itemView.findViewById(R.id.tvHistNote);
                tvQuantity = itemView.findViewById(R.id.tvHistQty);
                tvType = itemView.findViewById(R.id.tvHistType);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (db != null && adapter != null) {
            loadHistory();
        }
    }
}
