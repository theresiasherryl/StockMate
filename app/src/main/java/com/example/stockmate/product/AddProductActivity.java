package com.example.stockmate.product;

import android.os.Bundle;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stockmate.R;
import com.example.stockmate.database.DatabaseHelper;
import com.example.stockmate.util.UiUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

public class AddProductActivity extends AppCompatActivity {

    private TextInputEditText etName, etPrice, etStock, etMinStock;
    private Spinner spnCategory, spnUnit;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_product);
        UiUtils.applySystemBarsPadding(this);

        db = new DatabaseHelper(this);

        etName = findViewById(R.id.etName);
        etPrice = findViewById(R.id.etPrice);
        etStock = findViewById(R.id.etStock);
        etMinStock = findViewById(R.id.etMinStock);
        spnCategory = findViewById(R.id.spnCategory); // Populated from android:entries="@array/categories"
        spnUnit = findViewById(R.id.spnUnit);         // Populated from android:entries="@array/units"
        MaterialButton btnSave = findViewById(R.id.btnSave);
        MaterialButton btnCancel = findViewById(R.id.btnCancel);

        btnSave.setOnClickListener(v -> saveProduct());
        btnCancel.setOnClickListener(v -> finish());
    }

    private static String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    private void saveProduct() {
        String name = textOf(etName);
        String priceStr = textOf(etPrice);
        String stockStr = textOf(etStock);
        String minStr = textOf(etMinStock);

        // ----- Validation -----
        if (name.isEmpty()) {
            etName.setError("Product name is required");
            etName.requestFocus();
            return;
        }

        double price;
        try {
            price = Double.parseDouble(priceStr);
        } catch (NumberFormatException e) {
            etPrice.setError("Enter a valid price");
            etPrice.requestFocus();
            return;
        }
        if (price < 0) {
            etPrice.setError("Price cannot be negative");
            etPrice.requestFocus();
            return;
        }

        int stock;
        try {
            stock = Integer.parseInt(stockStr);
        } catch (NumberFormatException e) {
            etStock.setError("Enter a valid stock number");
            etStock.requestFocus();
            return;
        }
        if (stock < 0) {
            etStock.setError("Stock cannot be negative");
            etStock.requestFocus();
            return;
        }

        int minStock;
        try {
            minStock = Integer.parseInt(minStr);
        } catch (NumberFormatException e) {
            etMinStock.setError("Enter a valid minimum stock");
            etMinStock.requestFocus();
            return;
        }
        if (minStock < 0) {
            etMinStock.setError("Minimum stock cannot be negative");
            etMinStock.requestFocus();
            return;
        }

        String category = (String) spnCategory.getSelectedItem();
        String unit = (String) spnUnit.getSelectedItem();

        // ----- Save -----
        // Product is created with stock 0; initial stock is recorded as an IN transaction
        // so stock quantity and transaction history stay consistent.
        long newId = db.addProduct(name, category, price, 0, minStock, unit);
        if (newId == -1) {
            Toast.makeText(this, "Failed to save product", Toast.LENGTH_SHORT).show();
            return;
        }

        if (stock > 0) {
            int result = db.addTransaction((int) newId, "IN", stock, "Initial stock");
            if (result != 1) {
                Toast.makeText(this, "Product saved, but initial stock could not be recorded",
                        Toast.LENGTH_LONG).show();
                finish();
                return;
            }
        }

        Toast.makeText(this, "Product saved", Toast.LENGTH_SHORT).show();
        finish(); // Return to ProductActivity (onResume refreshes the list)
    }
}
