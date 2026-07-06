package com.atm.atmmanagement;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class RegisterActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etHolderName, etNewPin, etInitialDeposit;
    private TextView tvRegError, tvBackToLogin;
    private Button btnCreateAccount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        db = new DatabaseHelper(this);

        etHolderName = findViewById(R.id.etHolderName);
        etNewPin = findViewById(R.id.etNewPin);
        etInitialDeposit = findViewById(R.id.etInitialDeposit);
        tvRegError = findViewById(R.id.tvRegError);
        tvBackToLogin = findViewById(R.id.tvBackToLogin);
        btnCreateAccount = findViewById(R.id.btnCreateAccount);

        btnCreateAccount.setOnClickListener(v -> createAccount());
        tvBackToLogin.setOnClickListener(v -> finish());
    }

    private void createAccount() {
        String name = etHolderName.getText().toString().trim();
        String pin = etNewPin.getText().toString().trim();
        String depositStr = etInitialDeposit.getText().toString().trim();

        if (name.isEmpty() || pin.isEmpty() || depositStr.isEmpty()) {
            showError("All fields are required.");
            return;
        }
        if (pin.length() != 4) {
            showError("PIN must be exactly 4 digits.");
            return;
        }

        double initialDeposit;
        try {
            initialDeposit = Double.parseDouble(depositStr);
        } catch (NumberFormatException e) {
            showError("Enter a valid deposit amount.");
            return;
        }
        if (initialDeposit < 0) {
            showError("Deposit amount cannot be negative.");
            return;
        }

        String cardNumber = db.createAccount(name, pin, initialDeposit);

        new AlertDialog.Builder(this)
            .setTitle("Account Created")
            .setMessage("Your new card number is:\n\n" + cardNumber +
                "\n\nKeep it safe - you'll need it to log in.")
            .setCancelable(false)
            .setPositiveButton("Go to Login", (dialog, which) -> {
                startActivity(new Intent(RegisterActivity.this, LoginActivity.class));
                finish();
            })
            .show();
    }

    private void showError(String message) {
        tvRegError.setText(message);
        tvRegError.setVisibility(TextView.VISIBLE);
    }
}
