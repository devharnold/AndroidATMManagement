package com.atm.atmmanagement.util;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Small helper for one-way hashing of PINs before they are stored or
 * compared. PINs are never stored or logged in plain text.
 */
public final class SecurityUtil {

    private SecurityUtil() {
        // utility class - no instances
    }

    public static String hashPin(String rawPin) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(rawPin.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException | java.io.UnsupportedEncodingException e) {
            // SHA-256 and UTF-8 are guaranteed to exist on every Android device,
            // so this branch should never actually execute.
            throw new RuntimeException("Unable to hash PIN", e);
        }
    }
}
