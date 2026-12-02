package com.example.stockmate.auth;

import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stockmate.R;
import com.example.stockmate.database.DatabaseHelper;
import com.example.stockmate.main.DashboardActivity;
import com.google.android.material.textfield.TextInputEditText;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText etEmail, etPassword;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db = new DatabaseHelper(this);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        Button btnLogin = findViewById(R.id.btnLogin);
        TextView tvGoRegister = findViewById(R.id.tvGoToRegister);

        String prefill = getIntent().getStringExtra("email");
        if (prefill != null) etEmail.setText(prefill);

        btnLogin.setOnClickListener(v -> doLogin());
        tvGoRegister.setOnClickListener(v ->
                startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void doLogin() {
        String email = etEmail.getText() != null ? etEmail.getText().toString().trim() : "";
        String pass = etPassword.getText() != null ? etPassword.getText().toString() : "";

        if (email.isEmpty()) { etEmail.setError("Email is required"); etEmail.requestFocus(); return; }
        if (pass.isEmpty()) { etPassword.setError("Password is required"); etPassword.requestFocus(); return; }

        if (!db.checkLogin(email, pass)) {
            // Intentionally do not specify whether the email or password is wrong
            Toast.makeText(this, "Invalid email or password", Toast.LENGTH_SHORT).show();
            return;
        }

        // Save simple session data for Dashboard/Profile
        Cursor c = db.getUserByEmail(email);
        if (c.moveToFirst()) {
            SharedPreferences.Editor ed = getSharedPreferences("stockmate_prefs", MODE_PRIVATE).edit();
            ed.putString("user_name", c.getString(c.getColumnIndexOrThrow(DatabaseHelper.U_NAME)));
            ed.putString("user_email", email.toLowerCase());
            ed.apply();
        }
        c.close();

        Intent i = new Intent(this, DashboardActivity.class);
        i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i); // Prevent Back button from Dashboard returning to Login
    }
}