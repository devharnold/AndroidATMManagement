package com.atm.atmmanagement;

import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.atm.atmmanagement.model.Transaction;
import com.atm.atmmanagement.util.SessionManager;

import java.util.List;

public class StatementActivity extends AppCompatActivity {

    private static final int STATEMENT_LIMIT = 10;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statement);

        DatabaseHelper db = new DatabaseHelper(this);
        RecyclerView rvTransactions = findViewById(R.id.rvTransactions);
        TextView tvEmptyStatement = findViewById(R.id.tvEmptyStatement);
        TextView tvBack = findViewById(R.id.tvBack);

        List<Transaction> transactions = db.getRecentTransactions(
            SessionManager.getCurrentAccountId(), STATEMENT_LIMIT);

        if (transactions.isEmpty()) {
            tvEmptyStatement.setVisibility(TextView.VISIBLE);
            rvTransactions.setVisibility(RecyclerView.GONE);
        } else {
            rvTransactions.setLayoutManager(new LinearLayoutManager(this));
            rvTransactions.setAdapter(new TransactionAdapter(transactions));
        }

        tvBack.setOnClickListener(v -> finish());
    }
}
