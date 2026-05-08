package com.example.library.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Date;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Utility class for date and time operations.
 * Provides common date/time formatting, parsing, and manipulation methods.
 */
public class DateTimeUtils {

    private static final Logger logger = LoggerFactory.getLogger(DateTimeUtils.class);

    // Common date formats
    public static final String DATE_FORMAT = "yyyy-MM-dd";
    public static final String DATE_TIME_FORMAT = "yyyy-MM-dd HH:mm:ss";
    public static final String MONTH_YEAR_FORMAT = "yyyy-MM";
    public static final String DISPLAY_DATE_FORMAT = "dd/MM/yyyy";

    // Formatters
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern(DATE_FORMAT);
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern(DATE_TIME_FORMAT);
    private static final DateTimeFormatter MONTH_YEAR_FORMATTER = DateTimeFormatter.ofPattern(MONTH_YEAR_FORMAT);
    private static final DateTimeFormatter DISPLAY_DATE_FORMATTER = DateTimeFormatter.ofPattern(DISPLAY_DATE_FORMAT);

    /**
     * Gets the current date.
     * @return Current LocalDate
     */
    public static LocalDate getCurrentDate() {
        return LocalDate.now();
    }

    /**
     * Gets the current date and time.
     * @return Current LocalDateTime
     */
    public static LocalDateTime getCurrentDateTime() {
        return LocalDateTime.now();
    }

    /**
     * Formats a LocalDate to string using the default format (yyyy-MM-dd).
     * @param date The date to format
     * @return Formatted date string
     */
    public static String formatDate(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.format(DATE_FORMATTER);
    }

    /**
     * Formats a LocalDate to string using display format (dd/MM/yyyy).
     * @param date The date to format
     * @return Formatted date string for display
     */
    public static String formatDateForDisplay(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.format(DISPLAY_DATE_FORMATTER);
    }

    /**
     * Formats a LocalDate to month-year format (yyyy-MM).
     * @param date The date to format
     * @return Formatted month-year string
     */
    public static String formatMonthYear(LocalDate date) {
        if (date == null) {
            return null;
        }
        return date.format(MONTH_YEAR_FORMATTER);
    }

    /**
     * Parses a date string to LocalDate using the default format (yyyy-MM-dd).
     * @param dateString The date string to parse
     * @return Parsed LocalDate, or null if parsing fails
     */
    public static LocalDate parseDate(String dateString) {
        if (dateString == null || dateString.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(dateString, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            logger.warn("Failed to parse date: {}", dateString, e);
            return null;
        }
    }

    /**
     * Parses a display date string to LocalDate (dd/MM/yyyy).
     * @param dateString The date string to parse
     * @return Parsed LocalDate, or null if parsing fails
     */
    public static LocalDate parseDisplayDate(String dateString) {
        if (dateString == null || dateString.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(dateString, DISPLAY_DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            logger.warn("Failed to parse display date: {}", dateString, e);
            return null;
        }
    }

    /**
     * Formats a LocalDateTime to string.
     * @param dateTime The date-time to format
     * @return Formatted date-time string
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            return null;
        }
        return dateTime.format(DATE_TIME_FORMATTER);
    }

    /**
     * Checks if a date is in the past (before today).
     * @param date The date to check
     * @return true if the date is before today
     */
    public static boolean isDateInPast(LocalDate date) {
        if (date == null) {
            return false;
        }
        return date.isBefore(getCurrentDate());
    }

    /**
     * Checks if a date is overdue (before today).
     * @param date The date to check
     * @return true if the date is overdue
     */
    public static boolean isOverdue(LocalDate date) {
        return isDateInPast(date);
    }

    /**
     * Calculates the number of days between two dates.
     * @param startDate The start date
     * @param endDate The end date
     * @return Number of days between dates, or null if either date is null
     */
    public static Long daysBetween(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return null;
        }
        return java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate);
    }

    /**
     * Adds days to a date.
     * @param date The base date
     * @param days Number of days to add (can be negative)
     * @return New date with days added, or null if date is null
     */
    public static LocalDate addDays(LocalDate date, long days) {
        if (date == null) {
            return null;
        }
        return date.plusDays(days);
    }

    /**
     * Converts java.util.Date to LocalDate.
     * @param date The Date to convert
     * @return Converted LocalDate, or null if date is null
     */
    public static LocalDate toLocalDate(Date date) {
        if (date == null) {
            return null;
        }
        return new java.sql.Date(date.getTime()).toLocalDate();
    }

    /**
     * Gets a timestamp string for file naming (current timestamp in milliseconds).
     * @return Timestamp string
     */
    public static String getTimestampForFilename() {
        return String.valueOf(System.currentTimeMillis());
    }
}
