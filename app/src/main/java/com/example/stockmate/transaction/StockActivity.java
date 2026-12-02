package com.example.stockmate.transaction;

import android.database.Cursor;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stockmate.R;
import com.example.stockmate.database.DatabaseHelper;
import com.example.stockmate.product.Product;
import com.example.stockmate.util.UiUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

/**
 * Record Stock In / Stock Out.
 * All stock changes and transaction records are saved atomically
 * by DatabaseHelper.addTransaction(), keeping HistoryActivity automatically in sync.
 */
public class StockActivity extends AppCompatActivity {

    /** Optional: pass product ID via Intent to pre-select that product. */
    public static final String EXTRA_PRODUCT_ID = "product_id";

    private static final int MAX_QTY = 1_000_000;

    private Spinner spnProduct;
    private TextView tvCurrentStock;
    private RadioGroup rgType;
    private TextInputEditText etQuantity, etNote;
    private MaterialButton btnSaveTransaction;

    private DatabaseHelper db;
    private final List<Product> products = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_stock);
        UiUtils.applySystemBarsPadding(this);

        db = new DatabaseHelper(this);

        spnProduct = findViewById(R.id.spnProduct);
        tvCurrentStock = findViewById(R.id.tvCurrentStock);
        rgType = findViewById(R.id.rgType);
        etQuantity = findViewById(R.id.etQuantity);
        etNote = findViewById(R.id.etNote);
        btnSaveTransaction = findViewById(R.id.btnSaveTransaction);

        loadProducts();

        spnProduct.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                showCurrentStock(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        btnSaveTransaction.setOnClickListener(v -> saveTransaction());
    }

    private void loadProducts() {
        products.clear();
        try (Cursor c = db.getAllProducts()) {
            if (c.moveToFirst()) {
                do {
                    products.add(Product.fromCursor(c));
                } while (c.moveToNext());
            }
        }

        if (products.isEmpty()) {
            tvCurrentStock.setText(R.string.no_products_yet);
            btnSaveTransaction.setEnabled(false);
            Toast.makeText(this, R.string.no_products_yet, Toast.LENGTH_LONG).show();
            return;
        }

        List<String> names = new ArrayList<>();
        for (Product p : products) names.add(p.name);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnProduct.setAdapter(adapter);

        // Pre-select a specific product if passed via Intent
        int wantedId = getIntent().getIntExtra(EXTRA_PRODUCT_ID, -1);
        if (wantedId != -1) {
            int i = 0;
            while (i < products.size()) {
                if (products.get(i).id == wantedId) {
                    spnProduct.setSelection(i);
                    break;
                }
                i++;
            }
        }
        showCurrentStock(spnProduct.getSelectedItemPosition());
    }

    private void showCurrentStock(int position) {
        if (position < 0 || position >= products.size()) return;
        Product p = products.get(position);
        tvCurrentStock.setText(getString(
                R.string.current_stock_format, p.stock, p.getUnitOrEmpty()).trim());
    }

    private static String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    private void saveTransaction() {
        int position = spnProduct.getSelectedItemPosition();
        if (position < 0 || position >= products.size()) {
            Toast.makeText(this, "Please select a product", Toast.LENGTH_SHORT).show();
            return;
        }
        Product product = products.get(position);

        String type = rgType.getCheckedRadioButtonId() == R.id.rbOut ? "OUT" : "IN";

        String qtyStr = textOf(etQuantity);
        if (qtyStr.isEmpty()) {
            etQuantity.setError("Quantity is required");
            etQuantity.requestFocus();
            return;
        }
        int qty;
        try {
            qty = Integer.parseInt(qtyStr);
        } catch (NumberFormatException e) {
            etQuantity.setError("Enter a valid quantity");
            etQuantity.requestFocus();
            return;
        }
        if (qty > MAX_QTY) {
            etQuantity.setError("Quantity is too large");
            etQuantity.requestFocus();
            return;
        }

        String note = textOf(etNote);

        int result = db.addTransaction(product.id, type, qty, note.isEmpty() ? null : note);

        switch (result) {
            case 1:
                onTransactionSaved(position, type);
                break;
            case 0:
                etQuantity.setError("Quantity must be greater than 0");
                etQuantity.requestFocus();
                break;
            case -1:
                etQuantity.setError("Not enough stock. Available: " + product.stock
                        + " " + product.getUnitOrEmpty());
                etQuantity.requestFocus();
                Toast.makeText(this, "Stock out failed: quantity exceeds available stock",
                        Toast.LENGTH_LONG).show();
                break;
            case -2:
                Toast.makeText(this, "Product no longer exists", Toast.LENGTH_LONG).show();
                loadProducts(); // Reload product list
                break;
            default:
                Toast.makeText(this, "Unknown error", Toast.LENGTH_SHORT).show();
        }
    }

    private void onTransactionSaved(int position, String type) {
        Product old = products.get(position);

        // Fetch latest stock from database and update in-memory list
        Product updated = old;
        try (Cursor c = db.getProductById(old.id)) {
            if (c.moveToFirst()) updated = Product.fromCursor(c);
        }
        products.set(position, updated);
        showCurrentStock(position);

        etQuantity.setText("");
        etQuantity.setError(null);
        etNote.setText("");

        String msg = "IN".equals(type) ? "Stock in recorded" : "Stock out recorded";
        int status = updated.getStatus();
        if (status == Product.STATUS_OUT) {
            msg += ". Warning: " + updated.name + " is out of stock";
        } else if (status == Product.STATUS_LOW) {
            msg += ". Warning: " + updated.name + " is running low";
        }
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
