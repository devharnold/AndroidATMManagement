package com.atm.atmmanagement.util;

/**
 * Very small in-memory session holder. Since this is a single-user-at-a-time
 * ATM simulation, we simply keep the id of the account that is currently
 * logged in as a static field, cleared again on logout.
 */
public final class SessionManager {

    private static long currentAccountId = -1;

    private SessionManager() {
    }

    public static void login(long accountId) {
        currentAccountId = accountId;
    }

    public static long getCurrentAccountId() {
        return currentAccountId;
    }

    public static boolean isLoggedIn() {
        return currentAccountId != -1;
    }

    public static void logout() {
        currentAccountId = -1;
    }
}
