package com.example.stockmate.auth;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.stockmate.R;
import com.example.stockmate.database.DatabaseHelper;
import com.google.android.material.textfield.TextInputEditText;

public class RegisterActivity extends AppCompatActivity {

    private TextInputEditText etName, etEmail, etPassword, etConfirmPassword;
    private Spinner spnBusinessType;
    private CheckBox cbAgree;
    private Button btnRegister;
    private TextView tvGoLogin;
    private DatabaseHelper db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = new DatabaseHelper(this);

        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etConfirmPassword = findViewById(R.id.etConfirmPassword);
        spnBusinessType = findViewById(R.id.spnBusinessType);
        cbAgree = findViewById(R.id.cbAgree);
        btnRegister = findViewById(R.id.btnRegister);
        tvGoLogin = findViewById(R.id.tvGoLogin);

        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, R.array.business_types, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spnBusinessType.setAdapter(adapter);

        btnRegister.setOnClickListener(v -> doRegister());
        tvGoLogin.setOnClickListener(v -> {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
        });
    }

    private void doRegister() {
        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String pass = etPassword.getText().toString();
        String confirm = etConfirmPassword.getText().toString();

        if (name.isEmpty()) { etName.setError("Nama wajib diisi"); etName.requestFocus(); return; }
        if (email.isEmpty()) { etEmail.setError("Email wajib diisi"); etEmail.requestFocus(); return; }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError("Format email tidak valid"); etEmail.requestFocus(); return;
        }
        if (pass.length() < 6) { etPassword.setError("Password minimal 6 karakter"); etPassword.requestFocus(); return; }
        if (!pass.equals(confirm)) { etConfirmPassword.setError("Konfirmasi password tidak sama"); etConfirmPassword.requestFocus(); return; }
        if (spnBusinessType.getSelectedItemPosition() == 0) {
            Toast.makeText(this, "Pilih jenis usaha", Toast.LENGTH_SHORT).show(); return;
        }
        if (!cbAgree.isChecked()) {
            Toast.makeText(this, "Anda harus menyetujui syarat dan ketentuan", Toast.LENGTH_SHORT).show(); return;
        }
        if (db.isEmailExists(email)) {
            etEmail.setError("Email sudah terdaftar"); etEmail.requestFocus(); return;
        }

        String business = spnBusinessType.getSelectedItem().toString();
        if (db.registerUser(name, email, pass, business)) {
            Toast.makeText(this, "Registrasi berhasil, silakan login", Toast.LENGTH_SHORT).show();
            Intent i = new Intent(this, LoginActivity.class);
            i.putExtra("email", email);
            startActivity(i);
            finish();
        } else {
            Toast.makeText(this, "Registrasi gagal, coba lagi", Toast.LENGTH_SHORT).show();
        }
    }
}