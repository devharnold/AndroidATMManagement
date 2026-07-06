package com.atm.atmmanagement;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.atm.atmmanagement.util.SessionManager;

import java.util.Locale;

public class DepositActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etAmount;
    private TextView tvDepositError, tvBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_deposit);

        db = new DatabaseHelper(this);

        etAmount = findViewById(R.id.etAmount);
        tvDepositError = findViewById(R.id.tvDepositError);
        tvBack = findViewById(R.id.tvBack);

        findViewById(R.id.btnConfirmDeposit).setOnClickListener(v -> attemptDeposit());
        tvBack.setOnClickListener(v -> finish());
    }

    private void attemptDeposit() {
        String amountStr = etAmount.getText().toString().trim();
        if (amountStr.isEmpty()) {
            showError("Please enter an amount.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            showError("Enter a valid amount.");
            return;
        }

        DatabaseHelper.TxResult result = db.deposit(SessionManager.getCurrentAccountId(), amount);
        if (result == DatabaseHelper.TxResult.SUCCESS) {
            Toast.makeText(this,
                String.format(Locale.getDefault(), "Deposited KES %,.2f successfully.", amount),
                Toast.LENGTH_LONG).show();
            finish();
        } else {
            showError("Deposit amount must be greater than zero.");
        }
    }

    private void showError(String message) {
        tvDepositError.setText(message);
        tvDepositError.setVisibility(TextView.VISIBLE);
    }
}
