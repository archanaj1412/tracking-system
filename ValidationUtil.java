package com.ordertracking.util;

import java.util.regex.Pattern;

public class ValidationUtil {
    
    private static final Pattern EMAIL_PATTERN = 
        Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    
    private static final Pattern PHONE_PATTERN = 
        Pattern.compile("^[0-9]{10}$");
    
    private static final Pattern USERNAME_PATTERN = 
        Pattern.compile("^[a-zA-Z0-9_]{3,20}$");

    /**
     * Validate email format
     */
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * Validate phone number (10 digits)
     */
    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone).matches();
    }

    /**
     * Validate username (3-20 characters, alphanumeric and underscore)
     */
    public static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username).matches();
    }

    /**
     * Validate password strength
     */
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    /**
     * Validate and sanitize input to prevent SQL injection
     */
    public static String sanitizeInput(String input) {
        if (input == null) return null;
        return input.replaceAll("'", "''")
                    .replaceAll("\"", "\"\"")
                    .trim();
    }

    /**
     * Check if string is empty or null
     */
    public static boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    /**
     * Validate order ID (positive integer)
     */
    public static boolean isValidOrderId(String orderId) {
        try {
            int id = Integer.parseInt(orderId);
            return id > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * Validate user ID (positive integer)
     */
    public static boolean isValidUserId(String userId) {
        try {
            int id = Integer.parseInt(userId);
            return id > 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}