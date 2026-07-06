package com.atm.atmmanagement;

import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.atm.atmmanagement.model.Account;
import com.atm.atmmanagement.util.SessionManager;

import java.util.Locale;

public class WithdrawActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etAmount;
    private TextView tvAvailableBalance, tvWithdrawError, tvBack;
    private Account account;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_withdraw);

        db = new DatabaseHelper(this);
        account = db.findById(SessionManager.getCurrentAccountId());

        etAmount = findViewById(R.id.etAmount);
        tvAvailableBalance = findViewById(R.id.tvAvailableBalance);
        tvWithdrawError = findViewById(R.id.tvWithdrawError);
        tvBack = findViewById(R.id.tvBack);

        tvAvailableBalance.setText(String.format(Locale.getDefault(),
            "Available: KES %,.2f", account.getBalance()));

        findViewById(R.id.btnQuick500).setOnClickListener(v -> etAmount.setText("500"));
        findViewById(R.id.btnQuick1000).setOnClickListener(v -> etAmount.setText("1000"));
        findViewById(R.id.btnQuick2000).setOnClickListener(v -> etAmount.setText("2000"));
        findViewById(R.id.btnQuick5000).setOnClickListener(v -> etAmount.setText("5000"));

        findViewById(R.id.btnConfirmWithdraw).setOnClickListener(v -> attemptWithdraw());
        tvBack.setOnClickListener(v -> finish());
    }

    private void attemptWithdraw() {
        String amountStr = etAmount.getText().toString().trim();
        if (amountStr.isEmpty()) {
            showError("Please enter or select an amount.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            showError("Enter a valid amount.");
            return;
        }

        DatabaseHelper.TxResult result = db.withdraw(account.getId(), amount);
        switch (result) {
            case SUCCESS:
                Toast.makeText(this,
                    String.format(Locale.getDefault(), "Withdrew KES %,.2f. Please take your cash.", amount),
                    Toast.LENGTH_LONG).show();
                finish();
                break;
            case INSUFFICIENT_FUNDS:
                showError("Insufficient funds for this withdrawal.");
                break;
            case OVER_DAILY_LIMIT:
                showError(String.format(Locale.getDefault(),
                    "Amount exceeds the daily withdrawal limit of KES %,.2f.", account.getDailyLimit()));
                break;
            case INVALID_AMOUNT:
                showError("Withdrawal amount must be greater than zero.");
                break;
            default:
                showError("Unable to process withdrawal.");
        }
    }

    private void showError(String message) {
        tvWithdrawError.setText(message);
        tvWithdrawError.setVisibility(TextView.VISIBLE);
    }
}
