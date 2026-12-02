package com.example.stockmate.product;

import android.content.Intent;
import android.database.Cursor;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.stockmate.R;
import com.example.stockmate.database.DatabaseHelper;
import com.example.stockmate.util.UiUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Product list + Search + Category filter.
 * Search and filter share a single query (DatabaseHelper.searchProducts),
 * so using both together satisfies both criteria.
 */
public class ProductActivity extends AppCompatActivity implements ProductAdapter.Listener {

    public static final String EXTRA_PRODUCT_ID = "product_id";

    private EditText etSearch;
    private Spinner spnFilterCategory;
    private RecyclerView rvProducts;
    private TextView tvEmpty;

    private DatabaseHelper db;
    private ProductAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_product);
        UiUtils.applySystemBarsPadding(this);

        db = new DatabaseHelper(this);

        etSearch = findViewById(R.id.etSearch);
        spnFilterCategory = findViewById(R.id.spnFilterCategory);
        rvProducts = findViewById(R.id.rvProducts);
        tvEmpty = findViewById(R.id.tvEmpty);
        FloatingActionButton fabAdd = findViewById(R.id.fabAdd);

        adapter = new ProductAdapter(this);
        rvProducts.setLayoutManager(new LinearLayoutManager(this));
        rvProducts.setAdapter(adapter);

        setupFilterSpinner();

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) {}
            @Override public void afterTextChanged(Editable s) { loadProducts(); }
        });

        fabAdd.setOnClickListener(v ->
                startActivity(new Intent(this, AddProductActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProducts(); // Refresh after returning from Add/Edit or Stock
    }

    /** Index 0 = "All", remaining items from R.array.categories (do not duplicate in Java). */
    private void setupFilterSpinner() {
        List<String> options = new ArrayList<>();
        options.add("All");
        Collections.addAll(options, getResources().getStringArray(R.array.categories));

        ArrayAdapter<String> spAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, options);
        spAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnFilterCategory.setAdapter(spAdapter);

        spnFilterCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadProducts();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void loadProducts() {
        String keyword = etSearch.getText().toString().trim();

        // DatabaseHelper.searchProducts treats null or "All" as no category filter.
        String category = spnFilterCategory.getSelectedItemPosition() > 0
                ? (String) spnFilterCategory.getSelectedItem()
                : null;

        List<Product> list = new ArrayList<>();
        try (Cursor c = db.searchProducts(keyword, category)) {
            if (c.moveToFirst()) {
                do {
                    list.add(Product.fromCursor(c));
                } while (c.moveToNext());
            }
        }
        adapter.setItems(list);

        boolean empty = list.isEmpty();
        rvProducts.setVisibility(empty ? View.GONE : View.VISIBLE);
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            boolean filtering = !keyword.isEmpty() || category != null;
            tvEmpty.setText(filtering
                    ? "No products match your search or filter."
                    : "No products yet. Tap + to add one.");
        }
    }

    // ===== ProductAdapter.Listener =====

    @Override
    public void onEdit(Product product) {
        Intent i = new Intent(this, EditProductActivity.class);
        i.putExtra(EXTRA_PRODUCT_ID, product.id);
        startActivity(i);
    }

    @Override
    public void onDelete(Product product) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete product")
                .setMessage("Delete \"" + product.name + "\"? Its stock history will also be deleted. "
                        + "This cannot be undone.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (db.deleteProduct(product.id)) {
                        Toast.makeText(this, "Product deleted", Toast.LENGTH_SHORT).show();
                        loadProducts();
                    } else {
                        Toast.makeText(this, "Failed to delete product", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }
}
