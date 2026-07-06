package com.atm.atmmanagement;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.atm.atmmanagement.model.Account;
import com.atm.atmmanagement.util.SessionManager;

import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private TextView tvWelcome, tvBalance, tvToggleBalance, tvCardNumber, tvLogout;
    private boolean balanceVisible = false;
    private Account account;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        db = new DatabaseHelper(this);

        if (!SessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        tvWelcome = findViewById(R.id.tvWelcome);
        tvBalance = findViewById(R.id.tvBalance);
        tvToggleBalance = findViewById(R.id.tvToggleBalance);
        tvCardNumber = findViewById(R.id.tvCardNumber);
        tvLogout = findViewById(R.id.tvLogout);

        Button btnWithdraw = findViewById(R.id.btnWithdraw);
        Button btnDeposit = findViewById(R.id.btnDeposit);
        Button btnTransfer = findViewById(R.id.btnTransfer);
        Button btnStatement = findViewById(R.id.btnStatement);
        Button btnChangePin = findViewById(R.id.btnChangePin);

        tvToggleBalance.setOnClickListener(v -> toggleBalance());
        tvLogout.setOnClickListener(v -> {
            SessionManager.logout();
            goToLogin();
        });

        btnWithdraw.setOnClickListener(v -> startActivity(new Intent(this, WithdrawActivity.class)));
        btnDeposit.setOnClickListener(v -> startActivity(new Intent(this, DepositActivity.class)));
        btnTransfer.setOnClickListener(v -> startActivity(new Intent(this, TransferActivity.class)));
        btnStatement.setOnClickListener(v -> startActivity(new Intent(this, StatementActivity.class)));
        btnChangePin.setOnClickListener(v -> startActivity(new Intent(this, ChangePinActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (SessionManager.isLoggedIn()) {
            refreshAccount();
        }
    }

    private void refreshAccount() {
        account = db.findById(SessionManager.getCurrentAccountId());
        if (account == null) {
            goToLogin();
            return;
        }
        tvWelcome.setText("Welcome, " + firstName(account.getHolderName()));
        tvCardNumber.setText("Card: **** **** " + last4(account.getCardNumber()));
        updateBalanceDisplay();
    }

    private void toggleBalance() {
        balanceVisible = !balanceVisible;
        updateBalanceDisplay();
    }

    private void updateBalanceDisplay() {
        if (balanceVisible) {
            tvBalance.setText(String.format(Locale.getDefault(), "KES %,.2f", account.getBalance()));
            tvToggleBalance.setText("Hide balance");
        } else {
            tvBalance.setText("KES ••••••");
            tvToggleBalance.setText("Show balance");
        }
    }

    private String firstName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) return "User";
        return fullName.trim().split(" ")[0];
    }

    private String last4(String cardNumber) {
        if (cardNumber == null || cardNumber.length() < 4) return cardNumber;
        return cardNumber.substring(cardNumber.length() - 4);
    }

    private void goToLogin() {
        startActivity(new Intent(this, LoginActivity.class));
        finish();
    }
}
