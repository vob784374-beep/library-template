package com.example.library.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Currency;
import java.util.Locale;

/**
 * Utility class for locale-aware currency formatting and conversion.
 * Handles USD to VND conversion with configurable exchange rate.
 */
public class CurrencyFormatter {
    
    // Exchange rate: 1 USD = 24500 VND (configurable)
    private static final double USD_TO_VND_RATE = 24500.0;
    
    /**
     * Format an amount in the appropriate currency for the given locale.
     * 
     * @param amountUSD The amount in USD
     * @param locale The target locale
     * @return Formatted currency string with appropriate symbol
     */
    public static String formatCurrency(BigDecimal amountUSD, Locale locale) {
        if (amountUSD == null) {
            return formatAmount(BigDecimal.ZERO, locale);
        }
        return formatAmount(amountUSD, locale);
    }
    
    /**
     * Format an amount with locale-aware formatting.
     * 
     * @param amount The amount to format
     * @param locale The target locale
     * @return Formatted amount string
     */
    public static String formatAmount(BigDecimal amount, Locale locale) {
        if (amount == null) {
            amount = BigDecimal.ZERO;
        }
        
        try {
            NumberFormat formatter = NumberFormat.getNumberInstance(locale);
            formatter.setMinimumFractionDigits(0);
            formatter.setMaximumFractionDigits(2);
            return formatter.format(amount.doubleValue());
        } catch (Exception e) {
            return String.format("%,.0f", amount.doubleValue());
        }
    }
    
    /**
     * Get the currency instance for the given locale.
     * 
     * @param locale The target locale
     * @return Currency instance
     */
    public static Currency getCurrency(Locale locale) {
        if (locale.getLanguage().equals("vi")) {
            return Currency.getInstance("VND");
        }
        return Currency.getInstance("USD");
    }
    
    /**
     * Get the currency symbol for the given locale.
     * 
     * @param locale The target locale
     * @return Currency symbol
     */
    public static String getCurrencySymbol(Locale locale) {
        if (locale.getLanguage().equals("vi")) {
            return "₫";
        }
        return "$";
    }
    
    /**
     * Convert USD to VND.
     * 
     * @param amountUSD Amount in USD
     * @return Amount in VND
     */
    public static BigDecimal usdToVnd(BigDecimal amountUSD) {
        if (amountUSD == null) {
            return BigDecimal.ZERO;
        }
        return amountUSD.multiply(BigDecimal.valueOf(USD_TO_VND_RATE))
                .setScale(0, RoundingMode.HALF_UP);
    }
    
    /**
     * Convert VND to USD.
     * 
     * @param amountVND Amount in VND
     * @return Amount in USD
     */
    public static BigDecimal vndToUsd(BigDecimal amountVND) {
        if (amountVND == null) {
            return BigDecimal.ZERO;
        }
        return amountVND.divide(BigDecimal.valueOf(USD_TO_VND_RATE), 4, RoundingMode.HALF_UP);
    }
    
    /**
     * Format currency with proper symbol and conversion based on locale.
     * 
     * @param amountUSD Amount in USD (base currency)
     * @param locale The target locale
     * @return Formatted currency string
     */
    public static String formatWithSymbol(BigDecimal amountUSD, Locale locale) {
        if (amountUSD == null) {
            amountUSD = BigDecimal.ZERO;
        }
        
        String symbol = getCurrencySymbol(locale);
        String formattedAmount = formatAmount(amountUSD, locale);
        
        if (locale.getLanguage().equals("vi")) {
            // For Vietnamese: convert USD to VND and use ₫ symbol
            BigDecimal amountVND = usdToVnd(amountUSD);
            return formatAmount(amountVND, locale) + " " + symbol;
        } else {
            // For English: use USD with $ symbol
            return symbol + formattedAmount;
        }
    }
    
    /**
     * Get exchange rate information.
     * 
     * @return Exchange rate string
     */
    public static String getExchangeRateInfo() {
        return String.format("1 USD = %,.0f VND", USD_TO_VND_RATE);
    }
}
