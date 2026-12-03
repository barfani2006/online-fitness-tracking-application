package com.fitness.util;

import com.fitness.exception.ValidationException;
import jakarta.servlet.http.HttpServletRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Centralized server-side validation, sanitization, redirect safety, and log masking utilities.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9_+&*-]+(?:\\.[a-zA-Z0-9_+&*-]+)*@(?:[a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,63}$"
    );

    // Minimum 8 characters, at least one digit and one letter
    private static final Pattern PASSWORD_PATTERN = Pattern.compile(
            "^(?=.*[0-9])(?=.*[a-zA-Z]).{8,64}$"
    );

    private ValidationUtil() {
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPassword(String password) {
        return password != null && PASSWORD_PATTERN.matcher(password).matches();
    }

    public static void validateRegistration(String fullName, String email, String password, String confirmPassword) {
        List<String> errors = new ArrayList<>();
        if (fullName == null || fullName.trim().length() < 2 || fullName.trim().length() > 100) {
            errors.add("Full name must be between 2 and 100 characters.");
        }
        if (!isValidEmail(email)) {
            errors.add("Please provide a valid email address.");
        }
        if (!isValidPassword(password)) {
            errors.add("Password must be at least 8 characters long and contain both letters and numbers.");
        }
        if (confirmPassword == null || !confirmPassword.equals(password)) {
            errors.add("Passwords do not match.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public static void validateProfileUpdate(String fullName, String age, String gender,
                                             String fitnessLevel, String weightKg, String heightCm) {
        List<String> errors = new ArrayList<>();
        if (fullName == null || fullName.trim().length() < 2 || fullName.trim().length() > 100) {
            errors.add("Full name must be between 2 and 100 characters.");
        }
        collectOptionalProfileErrors(age, gender, fitnessLevel, weightKg, heightCm, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public static void validateWorkout(String activityName, Integer durationMinutes, Integer caloriesBurned, LocalDate workoutDate) {
        validateWorkout(activityName, durationMinutes, caloriesBurned, workoutDate, 720);
    }

    public static void validateWorkout(String activityName, Integer durationMinutes, Integer caloriesBurned,
                                       LocalDate workoutDate, int maxDurationMinutes) {
        int effectiveMax = Math.max(15, Math.min(1440, maxDurationMinutes));
        List<String> errors = new ArrayList<>();
        if (activityName == null || activityName.trim().isEmpty() || activityName.trim().length() > 100) {
            errors.add("Activity name is required and cannot exceed 100 characters.");
        }
        if (durationMinutes == null || durationMinutes < 1 || durationMinutes > effectiveMax) {
            errors.add("Workout duration must be between 1 and " + effectiveMax + " minutes.");
        }
        if (caloriesBurned == null || caloriesBurned < 0 || caloriesBurned > 10000) {
            errors.add("Calories burned must be between 0 and 10,000 kcal.");
        }
        if (workoutDate == null) {
            errors.add("Workout date is required.");
        } else if (workoutDate.isAfter(LocalDate.now())) {
            errors.add("Workout date cannot be in the future.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public static void validateGoal(String title, BigDecimal targetValue, LocalDate targetDate) {
        List<String> errors = new ArrayList<>();
        if (title == null || title.trim().isEmpty() || title.trim().length() > 150) {
            errors.add("Goal title is required and must not exceed 150 characters.");
        }
        if (targetValue == null || targetValue.compareTo(BigDecimal.ZERO) <= 0 || targetValue.compareTo(new BigDecimal("999999")) > 0) {
            errors.add("Target value must be a positive number.");
        }
        if (targetDate == null) {
            errors.add("Target completion date is required.");
        } else if (targetDate.isBefore(LocalDate.now())) {
            errors.add("Target completion date must be today or in the future.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public static void validateGoalProgress(BigDecimal currentValue) {
        if (currentValue == null || currentValue.compareTo(BigDecimal.ZERO) < 0
                || currentValue.compareTo(new BigDecimal("999999")) > 0) {
            throw new ValidationException("Progress value must be 0 or greater.");
        }
    }

    public static void validateChallenge(String title, String description, Integer targetGoal,
                                         String badgeName, LocalDate startDate, LocalDate endDate) {
        List<String> errors = new ArrayList<>();
        if (title == null || title.trim().length() < 3 || title.trim().length() > 150) {
            errors.add("Challenge title must be between 3 and 150 characters.");
        }
        if (description == null || description.trim().length() < 10 || description.trim().length() > 2000) {
            errors.add("Challenge description must be between 10 and 2000 characters.");
        }
        if (targetGoal == null || targetGoal <= 0 || targetGoal > 1_000_000) {
            errors.add("Challenge target goal must be a positive whole number.");
        }
        if (badgeName == null || badgeName.trim().length() < 2 || badgeName.trim().length() > 100) {
            errors.add("Badge name must be between 2 and 100 characters.");
        }
        if (startDate == null || endDate == null) {
            errors.add("Start date and end date are required.");
        } else if (endDate.isBefore(startDate)) {
            errors.add("End date must be on or after the start date.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    public static void validateContent(String title, String body) {
        List<String> errors = new ArrayList<>();
        if (title == null || title.trim().length() < 4 || title.trim().length() > 200) {
            errors.add("Article title must be between 4 and 200 characters.");
        }
        if (body == null || body.trim().length() < 20 || body.trim().length() > 10000) {
            errors.add("Article body must be between 20 and 10,000 characters.");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    /**
     * Validates optional registration profile fields before parsing or persisting them.
     * Empty values are allowed; supplied values must be within realistic application bounds.
     */
    public static void validateOptionalProfileFields(String age, String gender,
                                                      String fitnessLevel, String weightKg,
                                                      String heightCm) {
        List<String> errors = new ArrayList<>();
        collectOptionalProfileErrors(age, gender, fitnessLevel, weightKg, heightCm, errors);
        if (!errors.isEmpty()) {
            throw new ValidationException(errors);
        }
    }

    private static void collectOptionalProfileErrors(String age, String gender,
                                                     String fitnessLevel, String weightKg,
                                                     String heightCm, List<String> errors) {
        if (age != null && !age.trim().isEmpty()) {
            try {
                int value = Integer.parseInt(age.trim());
                if (value < 10 || value > 120) {
                    errors.add("Age must be between 10 and 120 years.");
                }
            } catch (NumberFormatException ex) {
                errors.add("Age must be a whole number.");
            }
        }

        if (gender != null && !gender.trim().isEmpty()
                && !Set.of("MALE", "FEMALE", "OTHER", "PREFER_NOT_TO_SAY")
                    .contains(gender.trim().toUpperCase())) {
            errors.add("Please select a valid gender option.");
        }

        if (fitnessLevel != null && !fitnessLevel.trim().isEmpty()
                && !Set.of("BEGINNER", "INTERMEDIATE", "ADVANCED")
                    .contains(fitnessLevel.trim().toUpperCase())) {
            errors.add("Please select a valid fitness level.");
        }

        validateDecimalRange(weightKg, new BigDecimal("20"), new BigDecimal("500"),
                "Weight must be between 20 and 500 kg.", "Weight must be a valid number.", errors);
        validateDecimalRange(heightCm, new BigDecimal("80"), new BigDecimal("250"),
                "Height must be between 80 and 250 cm.", "Height must be a valid number.", errors);
    }

    private static void validateDecimalRange(String rawValue, BigDecimal minimum,
                                             BigDecimal maximum, String rangeMessage,
                                             String formatMessage, List<String> errors) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            return;
        }
        try {
            BigDecimal value = new BigDecimal(rawValue.trim());
            if (value.compareTo(minimum) < 0 || value.compareTo(maximum) > 0) {
                errors.add(rangeMessage);
            }
        } catch (NumberFormatException ex) {
            errors.add(formatMessage);
        }
    }

    public static LocalDate parseDateOrNull(String dateStr) {
        if (dateStr == null || dateStr.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(dateStr.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public static Integer parsePositiveIntOrNull(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return val > 0 ? val : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Validates a post-login redirect URI to prevent open redirects.
     */
    public static boolean isSafeRelativeRedirect(HttpServletRequest req, String targetUrl) {
        if (targetUrl == null || targetUrl.trim().isEmpty()) {
            return false;
        }
        String trimmed = targetUrl.trim();
        if (trimmed.contains("\r") || trimmed.contains("\n") || trimmed.startsWith("//") || trimmed.contains("://")) {
            return false;
        }
        String ctx = req.getContextPath();
        if (!ctx.isEmpty()) {
            return trimmed.startsWith(ctx + "/");
        }
        return trimmed.startsWith("/") && !trimmed.startsWith("/login") && !trimmed.startsWith("/logout");
    }

    /**
     * Masks an email address so logs retain troubleshooting utility without exposing raw PII.
     */
    public static String maskEmailForLog(String email) {
        if (email == null || !email.contains("@")) {
            return "[redacted]";
        }
        int at = email.indexOf('@');
        if (at <= 1) {
            return "***" + email.substring(at);
        }
        return email.charAt(0) + "***" + email.substring(at);
    }

    /**
     * Escapes critical HTML characters to defend against Cross-Site Scripting (XSS).
     */
    public static String escapeHtml(String input) {
        if (input == null) return null;
        return input.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }
}
