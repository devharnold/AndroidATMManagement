package com.atm.atmmanagement;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.atm.atmmanagement.model.Transaction;

import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<TransactionAdapter.ViewHolder> {

    private final List<Transaction> transactions;

    public TransactionAdapter(List<Transaction> transactions) {
        this.transactions = transactions;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
            .inflate(R.layout.item_transaction, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Transaction t = transactions.get(position);

        holder.tvType.setText(readableType(t.getType()));
        holder.tvDescription.setText(t.getDescription());
        holder.tvTimestamp.setText(t.getTimestamp());

        boolean isCredit = t.getType().equals(Transaction.TYPE_DEPOSIT)
            || t.getType().equals(Transaction.TYPE_TRANSFER_IN);

        String sign = isCredit ? "+" : "-";
        holder.tvAmount.setText(String.format(Locale.getDefault(), "%sKES %,.2f", sign, t.getAmount()));
        holder.tvAmount.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
            isCredit ? R.color.green_success : R.color.red_accent));
    }

    private String readableType(String type) {
        switch (type) {
            case Transaction.TYPE_WITHDRAWAL: return "WITHDRAWAL";
            case Transaction.TYPE_DEPOSIT: return "DEPOSIT";
            case Transaction.TYPE_TRANSFER_OUT: return "TRANSFER OUT";
            case Transaction.TYPE_TRANSFER_IN: return "TRANSFER IN";
            default: return type;
        }
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvType, tvDescription, tvTimestamp, tvAmount;

        ViewHolder(View itemView) {
            super(itemView);
            tvType = itemView.findViewById(R.id.tvType);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvTimestamp = itemView.findViewById(R.id.tvTimestamp);
            tvAmount = itemView.findViewById(R.id.tvAmount);
        }
    }
}
