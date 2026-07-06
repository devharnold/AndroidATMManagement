package com.atm.atmmanagement;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.atm.atmmanagement.model.Account;
import com.atm.atmmanagement.util.SessionManager;

import java.util.Locale;

public class TransferActivity extends AppCompatActivity {

    private DatabaseHelper db;
    private EditText etRecipientCard, etAmount;
    private TextView tvTransferError, tvBack;
    private Account sender;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transfer);

        db = new DatabaseHelper(this);
        sender = db.findById(SessionManager.getCurrentAccountId());

        etRecipientCard = findViewById(R.id.etRecipientCard);
        etAmount = findViewById(R.id.etAmount);
        tvTransferError = findViewById(R.id.tvTransferError);
        tvBack = findViewById(R.id.tvBack);

        findViewById(R.id.btnConfirmTransfer).setOnClickListener(v -> attemptTransfer());
        tvBack.setOnClickListener(v -> finish());
    }

    private void attemptTransfer() {
        String recipientCard = etRecipientCard.getText().toString().trim();
        String amountStr = etAmount.getText().toString().trim();

        if (recipientCard.isEmpty() || amountStr.isEmpty()) {
            showError("Please fill in both fields.");
            return;
        }
        if (recipientCard.equals(sender.getCardNumber())) {
            showError("You cannot transfer to your own card.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountStr);
        } catch (NumberFormatException e) {
            showError("Enter a valid amount.");
            return;
        }

        DatabaseHelper.TxResult result = db.transfer(sender.getId(), recipientCard, amount);
        switch (result) {
            case SUCCESS:
                Toast.makeText(this,
                    String.format(Locale.getDefault(), "Transferred KES %,.2f to card %s.", amount, recipientCard),
                    Toast.LENGTH_LONG).show();
                finish();
                break;
            case RECIPIENT_NOT_FOUND:
                showError("No account found for that card number.");
                break;
            case INSUFFICIENT_FUNDS:
                showError("Insufficient funds for this transfer.");
                break;
            case OVER_DAILY_LIMIT:
                showError("Amount exceeds your daily transaction limit.");
                break;
            case INVALID_AMOUNT:
                showError("Transfer amount must be greater than zero.");
                break;
        }
    }

    private void showError(String message) {
        tvTransferError.setText(message);
        tvTransferError.setVisibility(TextView.VISIBLE);
    }
}
