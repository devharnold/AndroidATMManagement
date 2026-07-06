package com.atm.atmmanagement;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.atm.atmmanagement.model.Account;
import com.atm.atmmanagement.model.Transaction;
import com.atm.atmmanagement.util.SecurityUtil;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;


public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "atm_system.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_ACCOUNTS = "accounts";
    public static final String TABLE_TRANSACTIONS = "transactions";

    private static final double DEFAULT_DAILY_LIMIT = 500000; // KES
    private static final int MAX_FAILED_ATTEMPTS = 3;

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(
            "CREATE TABLE " + TABLE_ACCOUNTS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "card_number TEXT UNIQUE NOT NULL, " +
                "pin_hash TEXT NOT NULL, " +
                "holder_name TEXT NOT NULL, " +
                "balance REAL NOT NULL DEFAULT 0, " +
                "daily_limit REAL NOT NULL DEFAULT " + DEFAULT_DAILY_LIMIT + ", " +
                "failed_attempts INTEGER NOT NULL DEFAULT 0, " +
                "is_blocked INTEGER NOT NULL DEFAULT 0, " +
                "created_at TEXT NOT NULL" +
            ")"
        );

        db.execSQL(
            "CREATE TABLE " + TABLE_TRANSACTIONS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "account_id INTEGER NOT NULL, " +
                "type TEXT NOT NULL, " +
                "amount REAL NOT NULL, " +
                "balance_after REAL NOT NULL, " +
                "description TEXT, " +
                "timestamp TEXT NOT NULL, " +
                "FOREIGN KEY(account_id) REFERENCES " + TABLE_ACCOUNTS + "(id)" +
            ")"
        );

        seedDemoAccount(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_TRANSACTIONS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ACCOUNTS);
        onCreate(db);
    }

    /** One ready-made demo card so the app can be tested immediately: 1000000001 / PIN 1234 */
    private void seedDemoAccount(SQLiteDatabase db) {
        ContentValues values = new ContentValues();
        values.put("card_number", "1000000001");
        values.put("pin_hash", SecurityUtil.hashPin("1234"));
        values.put("holder_name", "Henry Arnold");
        values.put("balance", 25000.0);
        values.put("daily_limit", DEFAULT_DAILY_LIMIT);
        values.put("failed_attempts", 0);
        values.put("is_blocked", 0);
        values.put("created_at", now());
        db.insert(TABLE_ACCOUNTS, null, values);
    }

    private String now() {
        return new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(new Date());
    }

    /** Generates the next sequential card number, e.g. 1000000002. */
    public String generateNextCardNumber() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
            "SELECT card_number FROM " + TABLE_ACCOUNTS + " ORDER BY id DESC LIMIT 1", null);
        long next = 1000000001L;
        if (cursor.moveToFirst()) {
            try {
                long last = Long.parseLong(cursor.getString(0));
                next = last + 1;
            } catch (NumberFormatException ignored) {
                // fall back to default start value
            }
        }
        cursor.close();
        return String.valueOf(next);
    }

    /** Creates a new account and returns the generated card number. */
    public String createAccount(String holderName, String pin, double initialDeposit) {
        SQLiteDatabase db = getWritableDatabase();
        String cardNumber = generateNextCardNumber();

        db.beginTransaction();
        try {
            ContentValues values = new ContentValues();
            values.put("card_number", cardNumber);
            values.put("pin_hash", SecurityUtil.hashPin(pin));
            values.put("holder_name", holderName);
            values.put("balance", initialDeposit);
            values.put("daily_limit", DEFAULT_DAILY_LIMIT);
            values.put("failed_attempts", 0);
            values.put("is_blocked", 0);
            values.put("created_at", now());
            long accountId = db.insert(TABLE_ACCOUNTS, null, values);

            if (initialDeposit > 0) {
                insertLedgerEntry(db, accountId, Transaction.TYPE_DEPOSIT,
                    initialDeposit, initialDeposit, "Initial deposit on account opening");
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return cardNumber;
    }

    public Account findByCardNumber(String cardNumber) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
            "SELECT id, card_number, pin_hash, holder_name, balance, daily_limit, " +
                "failed_attempts, is_blocked, created_at FROM " + TABLE_ACCOUNTS +
                " WHERE card_number = ?",
            new String[]{cardNumber}
        );
        Account account = null;
        if (cursor.moveToFirst()) {
            account = mapAccount(cursor);
        }
        cursor.close();
        return account;
    }

    public Account findById(long accountId) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
            "SELECT id, card_number, pin_hash, holder_name, balance, daily_limit, " +
                "failed_attempts, is_blocked, created_at FROM " + TABLE_ACCOUNTS +
                " WHERE id = ?",
            new String[]{String.valueOf(accountId)}
        );
        Account account = null;
        if (cursor.moveToFirst()) {
            account = mapAccount(cursor);
        }
        cursor.close();
        return account;
    }

    private Account mapAccount(Cursor cursor) {
        Account account = new Account();
        account.setId(cursor.getLong(0));
        account.setCardNumber(cursor.getString(1));
        account.setPinHash(cursor.getString(2));
        account.setHolderName(cursor.getString(3));
        account.setBalance(cursor.getDouble(4));
        account.setDailyLimit(cursor.getDouble(5));
        account.setFailedAttempts(cursor.getInt(6));
        account.setBlocked(cursor.getInt(7) == 1);
        account.setCreatedAt(cursor.getString(8));
        return account;
    }

    /**
     * Result codes returned by {@link #authenticate}.
     */
    public enum LoginResult { SUCCESS, WRONG_PIN, ACCOUNT_BLOCKED, CARD_NOT_FOUND }

    public LoginResult authenticate(String cardNumber, String pin) {
        Account account = findByCardNumber(cardNumber);
        if (account == null) {
            return LoginResult.CARD_NOT_FOUND;
        }
        if (account.isBlocked()) {
            return LoginResult.ACCOUNT_BLOCKED;
        }

        SQLiteDatabase db = getWritableDatabase();
        if (account.getPinHash().equals(SecurityUtil.hashPin(pin))) {
            db.execSQL(
                "UPDATE " + TABLE_ACCOUNTS + " SET failed_attempts = 0 WHERE id = ?",
                new Object[]{account.getId()}
            );
            return LoginResult.SUCCESS;
        }

        int attempts = account.getFailedAttempts() + 1;
        boolean block = attempts >= MAX_FAILED_ATTEMPTS;
        db.execSQL(
            "UPDATE " + TABLE_ACCOUNTS + " SET failed_attempts = ?, is_blocked = ? WHERE id = ?",
            new Object[]{attempts, block ? 1 : 0, account.getId()}
        );
        return block ? LoginResult.ACCOUNT_BLOCKED : LoginResult.WRONG_PIN;
    }

    public boolean changePin(long accountId, String oldPin, String newPin) {
        Account account = findById(accountId);
        if (account == null || !account.getPinHash().equals(SecurityUtil.hashPin(oldPin))) {
            return false;
        }
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL(
            "UPDATE " + TABLE_ACCOUNTS + " SET pin_hash = ? WHERE id = ?",
            new Object[]{SecurityUtil.hashPin(newPin), accountId}
        );
        return true;
    }

    public enum TxResult { SUCCESS, INSUFFICIENT_FUNDS, OVER_DAILY_LIMIT, RECIPIENT_NOT_FOUND, INVALID_AMOUNT }

    public TxResult withdraw(long accountId, double amount) {
        if (amount <= 0) return TxResult.INVALID_AMOUNT;

        Account account = findById(accountId);
        if (account == null) return TxResult.INVALID_AMOUNT;
        if (amount > account.getDailyLimit()) return TxResult.OVER_DAILY_LIMIT;
        if (amount > account.getBalance()) return TxResult.INSUFFICIENT_FUNDS;

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            double newBalance = account.getBalance() - amount;
            db.execSQL(
                "UPDATE " + TABLE_ACCOUNTS + " SET balance = ? WHERE id = ?",
                new Object[]{newBalance, accountId}
            );
            insertLedgerEntry(db, accountId, Transaction.TYPE_WITHDRAWAL, amount, newBalance,
                "Cash withdrawal");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return TxResult.SUCCESS;
    }

    public TxResult deposit(long accountId, double amount) {
        if (amount <= 0) return TxResult.INVALID_AMOUNT;

        Account account = findById(accountId);
        if (account == null) return TxResult.INVALID_AMOUNT;

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            double newBalance = account.getBalance() + amount;
            db.execSQL(
                "UPDATE " + TABLE_ACCOUNTS + " SET balance = ? WHERE id = ?",
                new Object[]{newBalance, accountId}
            );
            insertLedgerEntry(db, accountId, Transaction.TYPE_DEPOSIT, amount, newBalance,
                "Cash deposit");
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return TxResult.SUCCESS;
    }

    public TxResult transfer(long fromAccountId, String recipientCardNumber, double amount) {
        if (amount <= 0) return TxResult.INVALID_AMOUNT;

        Account sender = findById(fromAccountId);
        Account recipient = findByCardNumber(recipientCardNumber);
        if (sender == null) return TxResult.INVALID_AMOUNT;
        if (recipient == null) return TxResult.RECIPIENT_NOT_FOUND;
        if (amount > sender.getDailyLimit()) return TxResult.OVER_DAILY_LIMIT;
        if (amount > sender.getBalance()) return TxResult.INSUFFICIENT_FUNDS;

        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            double senderNewBalance = sender.getBalance() - amount;
            double recipientNewBalance = recipient.getBalance() + amount;

            db.execSQL(
                "UPDATE " + TABLE_ACCOUNTS + " SET balance = ? WHERE id = ?",
                new Object[]{senderNewBalance, sender.getId()}
            );
            db.execSQL(
                "UPDATE " + TABLE_ACCOUNTS + " SET balance = ? WHERE id = ?",
                new Object[]{recipientNewBalance, recipient.getId()}
            );

            insertLedgerEntry(db, sender.getId(), Transaction.TYPE_TRANSFER_OUT, amount,
                senderNewBalance, "Transfer to card " + recipient.getCardNumber());
            insertLedgerEntry(db, recipient.getId(), Transaction.TYPE_TRANSFER_IN, amount,
                recipientNewBalance, "Transfer from card " + sender.getCardNumber());

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
        return TxResult.SUCCESS;
    }

    private void insertLedgerEntry(SQLiteDatabase db, long accountId, String type,
                                    double amount, double balanceAfter, String description) {
        ContentValues values = new ContentValues();
        values.put("account_id", accountId);
        values.put("type", type);
        values.put("amount", amount);
        values.put("balance_after", balanceAfter);
        values.put("description", description);
        values.put("timestamp", now());
        db.insert(TABLE_TRANSACTIONS, null, values);
    }

    public List<Transaction> getRecentTransactions(long accountId, int limit) {
        List<Transaction> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery(
            "SELECT id, account_id, type, amount, balance_after, description, timestamp " +
                "FROM " + TABLE_TRANSACTIONS + " WHERE account_id = ? " +
                "ORDER BY id DESC LIMIT ?",
            new String[]{String.valueOf(accountId), String.valueOf(limit)}
        );
        while (cursor.moveToNext()) {
            Transaction t = new Transaction();
            t.setId(cursor.getLong(0));
            t.setAccountId(cursor.getLong(1));
            t.setType(cursor.getString(2));
            t.setAmount(cursor.getDouble(3));
            t.setBalanceAfter(cursor.getDouble(4));
            t.setDescription(cursor.getString(5));
            t.setTimestamp(cursor.getString(6));
            list.add(t);
        }
        cursor.close();
        return list;
    }
}
