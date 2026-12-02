package com.example.stockmate.main;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockmate.R;
import com.example.stockmate.auth.LoginActivity;
import com.example.stockmate.database.DatabaseHelper;
import com.example.stockmate.product.Product;
import com.example.stockmate.product.ProductActivity;
import com.example.stockmate.product.ProductAdapter;
import com.example.stockmate.transaction.HistoryActivity;
import com.example.stockmate.transaction.StockActivity;
import com.example.stockmate.util.UiUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.example.stockmate.transaction.HistoryActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * Dashboard: stock summary + menu to Products, Stock In/Out, History, and Logout.
 * Summary is recalculated in onResume() so it stays up to date after returning from other screens.
 */
public class DashboardActivity extends AppCompatActivity {

    private TextView tvTotalProducts, tvLowStockCount, tvOutOfStockCount, tvEmptyLowStock;
    private RecyclerView rvLowStock;

    private DatabaseHelper db;
    private ProductAdapter restockAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        UiUtils.applySystemBarsPadding(this);

        db = new DatabaseHelper(this);

        TextView tvGreeting = findViewById(R.id.tvGreeting);
        tvTotalProducts = findViewById(R.id.tvTotalProducts);
        tvLowStockCount = findViewById(R.id.tvLowStockCount);
        tvOutOfStockCount = findViewById(R.id.tvOutOfStockCount);
        tvEmptyLowStock = findViewById(R.id.tvEmptyLowStock);
        rvLowStock = findViewById(R.id.rvLowStock);
        MaterialCardView cardProducts = findViewById(R.id.cardProducts);
        MaterialCardView cardStock = findViewById(R.id.cardStock);
        MaterialCardView cardHistory = findViewById(R.id.cardHistory);
        MaterialButton btnLogout = findViewById(R.id.btnLogout);

        // User name from session saved by LoginActivity
        SharedPreferences prefs = getSharedPreferences("stockmate_prefs", MODE_PRIVATE);
        String name = prefs.getString("user_name", null);
        tvGreeting.setText(name == null || name.isEmpty() ? "Hello!" : "Hello, " + name + "!");

        // Restock list: reuses ProductAdapter without Edit/Delete buttons (listener = null)
        restockAdapter = new ProductAdapter(null);
        rvLowStock.setLayoutManager(new LinearLayoutManager(this));
        rvLowStock.setAdapter(restockAdapter);

        // Navigation via Intent
        cardProducts.setOnClickListener(v ->
                startActivity(new Intent(this, ProductActivity.class)));
        cardStock.setOnClickListener(v ->
                startActivity(new Intent(this, StockActivity.class)));
        cardHistory.setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));
        btnLogout.setOnClickListener(v -> logout());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadSummary();
    }

    private void loadSummary() {
        int total = 0;
        int low = 0;
        int out = 0;
        List<Product> needRestock = new ArrayList<>();
        List<Product> outList = new ArrayList<>();

        try (Cursor c = db.getAllProducts()) {
            if (c.moveToFirst()) {
                do {
                    Product p = Product.fromCursor(c);
                    total++;
                    switch (p.getStatus()) {
                        case Product.STATUS_OUT:
                            out++;
                            outList.add(p);
                            break;
                        case Product.STATUS_LOW:
                            low++;
                            needRestock.add(p);
                            break;
                        default:
                            break;
                    }
                } while (c.moveToNext());
            }
        }
        needRestock.addAll(0, outList); // Out-of-stock items appear at the top

        tvTotalProducts.setText(getString(R.string.count_format, total));
        tvLowStockCount.setText(getString(R.string.count_format, low));
        tvOutOfStockCount.setText(getString(R.string.count_format, out));

        restockAdapter.setItems(needRestock);
        boolean empty = needRestock.isEmpty();
        rvLowStock.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmptyLowStock.setVisibility(empty ? View.VISIBLE : View.GONE);
        tvEmptyLowStock.setText(total == 0
                ? "No products yet. Open Products to add one."
                : "All stock levels are healthy");
    }

    private void logout() {
        getSharedPreferences("stockmate_prefs", MODE_PRIVATE).edit().clear().apply();
        Intent i = new Intent(this, LoginActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
    }
}
