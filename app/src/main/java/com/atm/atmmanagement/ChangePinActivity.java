package com.atm.atmmanagement;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.atm.atmmanagement.util.SessionManager;

public class ChangePinActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etOldPin, etNewPin, etConfirmPin;
    private TextView tvPinError, tvBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_change_pin);

        db = new DatabaseHelper(this);

        etOldPin = findViewById(R.id.etOldPin);
        etNewPin = findViewById(R.id.etNewPin);
        etConfirmPin = findViewById(R.id.etConfirmPin);
        tvPinError = findViewById(R.id.tvPinError);
        tvBack = findViewById(R.id.tvBack);

        findViewById(R.id.btnConfirmPinChange).setOnClickListener(v -> attemptChangePin());
        tvBack.setOnClickListener(v -> finish());
    }

    private void attemptChangePin() {
        String oldPin = etOldPin.getText().toString().trim();
        String newPin = etNewPin.getText().toString().trim();
        String confirmPin = etConfirmPin.getText().toString().trim();

        if (oldPin.isEmpty() || newPin.isEmpty() || confirmPin.isEmpty()) {
            showError("All fields are required.");
            return;
        }
        if (newPin.length() != 4 || !newPin.chars().allMatch(Character::isDigit)) {
            showError("New PIN must be exactly 4 digits.");
            return;
        }
        if (!newPin.equals(confirmPin)) {
            showError("New PIN and confirmation do not match.");
            return;
        }
        if (newPin.equals(oldPin)) {
            showError("New PIN must be different from the current PIN.");
            return;
        }

        boolean success = db.changePin(SessionManager.getCurrentAccountId(), oldPin, newPin);
        if (success) {
            Toast.makeText(this, "PIN updated successfully.", Toast.LENGTH_LONG).show();
            finish();
        } else {
            showError("Current PIN is incorrect.");
        }
    }

    private void showError(String message) {
        tvPinError.setText(message);
        tvPinError.setVisibility(TextView.VISIBLE);
    }
}
