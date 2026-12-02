package com.example.stockmate.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;

public class DatabaseHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "stockmate.db";
    public static final int DB_VERSION = 1;

    // ===== Users table =====
    public static final String T_USERS = "users";
    public static final String U_ID = "id";
    public static final String U_NAME = "name";
    public static final String U_EMAIL = "email";
    public static final String U_PASSWORD = "password_hash";
    public static final String U_BUSINESS = "business_type";
    public static final String U_CREATED = "created_at";

    // ===== Products table =====
    public static final String T_PRODUCTS = "products";
    public static final String P_ID = "id";
    public static final String P_NAME = "name";
    public static final String P_CATEGORY = "category";
    public static final String P_PRICE = "price";
    public static final String P_STOCK = "stock";
    public static final String P_MIN_STOCK = "min_stock";
    public static final String P_UNIT = "unit";

    // ===== Transactions table =====
    public static final String T_TRANS = "transactions";
    public static final String T_ID = "id";
    public static final String T_PRODUCT_ID = "product_id";
    public static final String T_TYPE = "type";          // "IN" or "OUT"
    public static final String T_QTY = "quantity";
    public static final String T_DATE = "transaction_date";
    public static final String T_NOTE = "note";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true); // required to enable FOREIGN KEY constraints
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + T_USERS + " ("
                + U_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + U_NAME + " TEXT NOT NULL, "
                + U_EMAIL + " TEXT NOT NULL UNIQUE, "
                + U_PASSWORD + " TEXT NOT NULL, "
                + U_BUSINESS + " TEXT, "
                + U_CREATED + " TEXT)");

        db.execSQL("CREATE TABLE " + T_PRODUCTS + " ("
                + P_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + P_NAME + " TEXT NOT NULL, "
                + P_CATEGORY + " TEXT, "
                + P_PRICE + " REAL NOT NULL DEFAULT 0, "
                + P_STOCK + " INTEGER NOT NULL DEFAULT 0 CHECK(" + P_STOCK + " >= 0), "
                + P_MIN_STOCK + " INTEGER NOT NULL DEFAULT 0, "
                + P_UNIT + " TEXT)");

        db.execSQL("CREATE TABLE " + T_TRANS + " ("
                + T_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + T_PRODUCT_ID + " INTEGER NOT NULL, "
                + T_TYPE + " TEXT NOT NULL CHECK(" + T_TYPE + " IN ('IN','OUT')), "
                + T_QTY + " INTEGER NOT NULL CHECK(" + T_QTY + " > 0), "
                + T_DATE + " TEXT NOT NULL, "
                + T_NOTE + " TEXT, "
                + "FOREIGN KEY(" + T_PRODUCT_ID + ") REFERENCES "
                + T_PRODUCTS + "(" + P_ID + ") ON DELETE CASCADE)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldV, int newV) {
        db.execSQL("DROP TABLE IF EXISTS " + T_TRANS);
        db.execSQL("DROP TABLE IF EXISTS " + T_PRODUCTS);
        db.execSQL("DROP TABLE IF EXISTS " + T_USERS);
        onCreate(db);
    }

    // =====================================================
    //  USERS
    // =====================================================
    public boolean registerUser(String name, String email, String password, String businessType) {
        ContentValues cv = new ContentValues();
        cv.put(U_NAME, name);
        cv.put(U_EMAIL, email.trim().toLowerCase());
        cv.put(U_PASSWORD, hashPassword(password));
        cv.put(U_BUSINESS, businessType);
        cv.put(U_CREATED, now());
        return getWritableDatabase().insert(T_USERS, null, cv) != -1; // -1 if email already exists
    }

    public boolean isEmailExists(String email) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT 1 FROM " + T_USERS + " WHERE " + U_EMAIL + "=?",
                new String[]{email.trim().toLowerCase()});
        boolean exists = c.moveToFirst();
        c.close();
        return exists;
    }

    public boolean checkLogin(String email, String password) {
        Cursor c = getReadableDatabase().rawQuery(
                "SELECT " + U_PASSWORD + " FROM " + T_USERS + " WHERE " + U_EMAIL + "=?",
                new String[]{email.trim().toLowerCase()});
        boolean ok = c.moveToFirst() && verifyPassword(password, c.getString(0));
        c.close();
        return ok;
    }

    public Cursor getUserByEmail(String email) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + T_USERS + " WHERE " + U_EMAIL + "=?",
                new String[]{email.trim().toLowerCase()});
    }

    // =====================================================
    //  PRODUCTS
    // =====================================================
    public long addProduct(String name, String category, double price,
                           int stock, int minStock, String unit) {
        ContentValues cv = new ContentValues();
        cv.put(P_NAME, name);
        cv.put(P_CATEGORY, category);
        cv.put(P_PRICE, price);
        cv.put(P_STOCK, stock);
        cv.put(P_MIN_STOCK, minStock);
        cv.put(P_UNIT, unit);
        return getWritableDatabase().insert(T_PRODUCTS, null, cv);
    }

    public Cursor getAllProducts() {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + T_PRODUCTS + " ORDER BY " + P_NAME + " COLLATE NOCASE", null);
    }

    public Cursor getProductById(int id) {
        return getReadableDatabase().rawQuery(
                "SELECT * FROM " + T_PRODUCTS + " WHERE " + P_ID + "=?",
                new String[]{String.valueOf(id)});
    }

    // Search + category filter. category "All" / null = no filter
    public Cursor searchProducts(String keyword, String category) {
        StringBuilder sql = new StringBuilder(
                "SELECT * FROM " + T_PRODUCTS + " WHERE " + P_NAME + " LIKE ?");
        java.util.List<String> args = new java.util.ArrayList<>();
        args.add("%" + (keyword == null ? "" : keyword.trim()) + "%"); // LIKE is already case-insensitive for ASCII
        if (category != null && !"All".equals(category) && !"Semua".equals(category)) {
            sql.append(" AND ").append(P_CATEGORY).append("=?");
            args.add(category);
        }
        sql.append(" ORDER BY ").append(P_NAME).append(" COLLATE NOCASE");
        return getReadableDatabase().rawQuery(sql.toString(), args.toArray(new String[0]));
    }

    public boolean updateProduct(int id, String name, String category, double price,
                                 int minStock, String unit) {
        ContentValues cv = new ContentValues();
        cv.put(P_NAME, name);
        cv.put(P_CATEGORY, category);
        cv.put(P_PRICE, price);
        cv.put(P_MIN_STOCK, minStock);
        cv.put(P_UNIT, unit);
        return getWritableDatabase().update(T_PRODUCTS, cv, P_ID + "=?",
                new String[]{String.valueOf(id)}) > 0;
    }

    public boolean deleteProduct(int id) {
        return getWritableDatabase().delete(T_PRODUCTS, P_ID + "=?",
                new String[]{String.valueOf(id)}) > 0;
    }

    // =====================================================
    //  TRANSACTIONS (stock in/out) - atomic
    // =====================================================
    // return: 1 = success, 0 = invalid qty, -1 = insufficient stock, -2 = product not found
    public int addTransaction(int productId, String type, int qty, String note) {
        if (qty <= 0) return 0;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            Cursor c = db.rawQuery("SELECT " + P_STOCK + " FROM " + T_PRODUCTS
                    + " WHERE " + P_ID + "=?", new String[]{String.valueOf(productId)});
            if (!c.moveToFirst()) { c.close(); return -2; }
            int stock = c.getInt(0);
            c.close();

            int newStock = "IN".equals(type) ? stock + qty : stock - qty;
            if (newStock < 0) return -1;

            ContentValues p = new ContentValues();
            p.put(P_STOCK, newStock);
            db.update(T_PRODUCTS, p, P_ID + "=?", new String[]{String.valueOf(productId)});

            ContentValues t = new ContentValues();
            t.put(T_PRODUCT_ID, productId);
            t.put(T_TYPE, type);
            t.put(T_QTY, qty);
            t.put(T_DATE, now());
            t.put(T_NOTE, note);
            db.insert(T_TRANS, null, t);

            db.setTransactionSuccessful();
            return 1;
        } finally {
            db.endTransaction();
        }
    }

    // Latest history first, joined with product name
    public Cursor getHistory() {
        return getReadableDatabase().rawQuery(
                "SELECT t." + T_ID + ", p." + P_NAME + " AS product_name, t." + T_TYPE
                        + ", t." + T_QTY + ", t." + T_DATE + ", t." + T_NOTE
                        + " FROM " + T_TRANS + " t JOIN " + T_PRODUCTS + " p ON t." + T_PRODUCT_ID
                        + " = p." + P_ID + " ORDER BY t." + T_DATE + " DESC, t." + T_ID + " DESC", null);
    }

    // =====================================================
    //  Helper
    // =====================================================
    private String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date());
    }

    private String hashPassword(String password) {
        try {
            byte[] salt = new byte[16];
            new SecureRandom().nextBytes(salt);
            return Base64.encodeToString(salt, Base64.NO_WRAP) + ":" + sha256(salt, password);
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    private boolean verifyPassword(String password, String stored) {
        try {
            String[] parts = stored.split(":");
            byte[] salt = Base64.decode(parts[0], Base64.NO_WRAP);
            return Objects.equals(sha256(salt, password), parts[1]);
        } catch (Exception e) { return false; }
    }

    private String sha256(byte[] salt, String password) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update(salt);
        return Base64.encodeToString(md.digest(password.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
    }
}