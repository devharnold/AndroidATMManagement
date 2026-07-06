package com.atm.atmmanagement;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.atm.atmmanagement.model.Account;
import com.atm.atmmanagement.util.SessionManager;

public class LoginActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etCardNumber, etPin;
    private TextView tvError, tvGoRegister;
    private Button btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        db = new DatabaseHelper(this);
        SessionManager.logout();

        etCardNumber = findViewById(R.id.etCardNumber);
        etPin = findViewById(R.id.etPin);
        tvError = findViewById(R.id.tvError);
        tvGoRegister = findViewById(R.id.tvGoRegister);
        btnLogin = findViewById(R.id.btnLogin);

        btnLogin.setOnClickListener(v -> attemptLogin());
        tvGoRegister.setOnClickListener(v ->
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class)));
    }

    private void attemptLogin() {
        String card = etCardNumber.getText().toString().trim();
        String pin = etPin.getText().toString().trim();

        if (card.isEmpty() || pin.isEmpty()) {
            showError("Please enter both card number and PIN.");
            return;
        }
        if (pin.length() != 4) {
            showError("PIN must be exactly 4 digits.");
            return;
        }

        DatabaseHelper.LoginResult result = db.authenticate(card, pin);
        switch (result) {
            case SUCCESS:
                Account account = db.findByCardNumber(card);
                SessionManager.login(account.getId());
                startActivity(new Intent(this, DashboardActivity.class));
                finish();
                break;
            case WRONG_PIN:
                showError("Incorrect PIN. Please try again.");
                break;
            case ACCOUNT_BLOCKED:
                showError("This card is blocked due to too many failed attempts.");
                break;
            case CARD_NOT_FOUND:
                showError("No account found for this card number.");
                break;
        }
    }

    private void showError(String message) {
        tvError.setText(message);
        tvError.setVisibility(TextView.VISIBLE);
    }
}
