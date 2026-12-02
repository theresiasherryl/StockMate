package com.example.stockmate.product;

import android.database.Cursor;

import com.example.stockmate.database.DatabaseHelper;

/**
 * Simple model representing a row in the products table.
 * Built from a DatabaseHelper Cursor (getAllProducts, getProductById, searchProducts).
 */
public class Product {

    public static final int STATUS_IN_STOCK = 0;
    public static final int STATUS_LOW = 1;
    public static final int STATUS_OUT = 2;

    public final int id;
    public final String name;
    public final String category;
    public final double price;
    public final int stock;
    public final int minStock;
    public final String unit;

    public Product(int id, String name, String category, double price,
                   int stock, int minStock, String unit) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stock = stock;
        this.minStock = minStock;
        this.unit = unit;
    }

    /** Cursor must already be positioned on a valid row (moveToFirst / moveToNext). */
    public static Product fromCursor(Cursor c) {
        return new Product(
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.P_ID)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.P_NAME)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.P_CATEGORY)),
                c.getDouble(c.getColumnIndexOrThrow(DatabaseHelper.P_PRICE)),
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.P_STOCK)),
                c.getInt(c.getColumnIndexOrThrow(DatabaseHelper.P_MIN_STOCK)),
                c.getString(c.getColumnIndexOrThrow(DatabaseHelper.P_UNIT)));
    }

    /**
     * Out of stock : stock == 0
     * Low stock    : stock > 0 and stock <= min_stock
     * In stock     : stock > min_stock
     */
    public int getStatus() {
        if (stock <= 0) return STATUS_OUT;
        if (stock <= minStock) return STATUS_LOW;
        return STATUS_IN_STOCK;
    }

    public String getUnitOrEmpty() {
        return unit == null ? "" : unit;
    }
}
