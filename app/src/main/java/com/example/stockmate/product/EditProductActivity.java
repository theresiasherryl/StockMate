package com.example.stockmate.product;

import android.database.Cursor;
import android.os.Bundle;
import android.view.ViewParent;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stockmate.R;
import com.example.stockmate.database.DatabaseHelper;
import com.example.stockmate.util.UiUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;

/**
 * Edit product. Expects Intent extra ProductActivity.EXTRA_PRODUCT_ID.
 * Stock CANNOT be edited here (field is disabled); stock changes only go through
 * Stock In / Out so History always matches the stock count.
 */
public class EditProductActivity extends AppCompatActivity {

    private TextInputEditText etName, etPrice, etStock, etMinStock;
    private Spinner spnCategory, spnUnit;
    private DatabaseHelper db;
    private int productId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_product);
        UiUtils.applySystemBarsPadding(this);

        db = new DatabaseHelper(this);

        etName = findViewById(R.id.etName);
        etPrice = findViewById(R.id.etPrice);
        etStock = findViewById(R.id.etStock);
        etMinStock = findViewById(R.id.etMinStock);
        spnCategory = findViewById(R.id.spnCategory);
        spnUnit = findViewById(R.id.spnUnit);
        MaterialButton btnSave = findViewById(R.id.btnSave);
        MaterialButton btnCancel = findViewById(R.id.btnCancel);

        productId = getIntent().getIntExtra(ProductActivity.EXTRA_PRODUCT_ID, -1);
        Product product = loadProduct(productId);
        if (product == null) {
            Toast.makeText(this, "Product not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        fillForm(product);

        btnSave.setOnClickListener(v -> saveChanges());
        btnCancel.setOnClickListener(v -> finish());
    }

    private Product loadProduct(int id) {
        if (id == -1) return null;
        try (Cursor c = db.getProductById(id)) {
            return c.moveToFirst() ? Product.fromCursor(c) : null;
        }
    }

    private void fillForm(Product p) {
        etName.setText(p.name);
        etPrice.setText(trimZeros(p.price));
        etMinStock.setText(getString(R.string.count_format, p.minStock));

        // Stock: display-only, cannot be edited
        etStock.setText(getString(R.string.count_format, p.stock));
        etStock.setEnabled(false);
        ViewParent parent = etStock.getParent().getParent(); // EditText -> FrameLayout -> TextInputLayout
        if (parent instanceof TextInputLayout) {
            ((TextInputLayout) parent).setHelperText("Change stock using Stock In / Out");
        }

        // Select matching spinner item. Text must match arrays.xml exactly.
        selectSpinnerItem(spnCategory, R.array.categories, p.category);
        selectSpinnerItem(spnUnit, R.array.units, p.unit);
    }

    private void selectSpinnerItem(Spinner spinner, int arrayRes, String value) {
        String[] items = getResources().getStringArray(arrayRes);
        int index = Arrays.asList(items).indexOf(value);
        if (index >= 0) spinner.setSelection(index);
    }

    /** 15000.0 -> "15000", 15000.5 -> "15000.5" */
    private String trimZeros(double value) {
        if (value == Math.rint(value)) return String.valueOf((long) value);
        return String.valueOf(value);
    }

    private static String textOf(TextInputEditText field) {
        return field.getText() != null ? field.getText().toString().trim() : "";
    }

    private void saveChanges() {
        String name = textOf(etName);
        String priceStr = textOf(etPrice);
        String minStr = textOf(etMinStock);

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

        if (db.updateProduct(productId, name, category, price, minStock, unit)) {
            Toast.makeText(this, "Product updated", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Failed to update product", Toast.LENGTH_SHORT).show();
        }
    }
}
