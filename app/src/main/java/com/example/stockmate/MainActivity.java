package com.example.stockmate;

import android.os.Bundle;
import android.util.Log;
import androidx.appcompat.app.AppCompatActivity;
import com.example.stockmate.database.DatabaseHelper;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // ===== KODE TES SEMENTARA (hapus setelah dites) =====
        DatabaseHelper db = new DatabaseHelper(this);
        Log.d("TEST", "register: " + db.registerUser("Tes", "tes@mail.com", "123456", "Warung"));
        Log.d("TEST", "login benar: " + db.checkLogin("tes@mail.com", "123456"));
        Log.d("TEST", "login salah: " + db.checkLogin("tes@mail.com", "salah"));
        long id = db.addProduct("Indomie", "Makanan", 3500, 10, 5, "pcs");
        Log.d("TEST", "IN: " + db.addTransaction((int) id, "IN", 5, "restock"));
        Log.d("TEST", "OUT kebanyakan: " + db.addTransaction((int) id, "OUT", 999, ""));
    }
}