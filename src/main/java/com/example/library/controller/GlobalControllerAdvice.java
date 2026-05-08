package com.example.library.controller;

import com.example.library.entity.Permission;
import com.example.library.entity.Role;
import com.example.library.entity.Settings;
import com.example.library.entity.User;
import com.example.library.service.SettingsService;
import com.example.library.service.UserService;
import com.example.library.utils.CurrencyFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@ControllerAdvice
public class GlobalControllerAdvice {

    // Locale constants
    private static final String LOCALE_VI = "vi";
    private static final String LOCALE_EN = "en";
    
    // Currency constants
    private static final String CURRENCY_SYMBOL_VND = "₫";
    private static final String CURRENCY_CODE_VND = "VND";
    private static final String CURRENCY_SYMBOL_USD = "$";
    private static final String CURRENCY_CODE_USD = "USD";
    
    // Locale-specific format patterns
    private static final Map<String, FormatSettings> FORMAT_SETTINGS = new HashMap<>();
    
    static {
        FORMAT_SETTINGS.put(LOCALE_VI, new FormatSettings(
            "dd/MM/yyyy", "dd/MM/yyyy HH:mm", "dd/MM",
            CURRENCY_SYMBOL_VND, CURRENCY_CODE_VND
        ));
        FORMAT_SETTINGS.put(LOCALE_EN, new FormatSettings(
            "MM/dd/yyyy", "MM/dd/yyyy h:mm a", "MM/dd",
            CURRENCY_SYMBOL_USD, CURRENCY_CODE_USD
        ));
    }
    
    // Inner class for format settings
    private static class FormatSettings {
        private final String datePattern;
        private final String dateTimePattern;
        private final String shortDatePattern;
        private final String currencySymbol;
        private final String currencyCode;
        
        FormatSettings(String datePattern, String dateTimePattern, String shortDatePattern,
                       String currencySymbol, String currencyCode) {
            this.datePattern = datePattern;
            this.dateTimePattern = dateTimePattern;
            this.shortDatePattern = shortDatePattern;
            this.currencySymbol = currencySymbol;
            this.currencyCode = currencyCode;
        }
    }

    private final SettingsService settingsService;
    private final UserService userService;

    @Autowired
    public GlobalControllerAdvice(SettingsService settingsService, UserService userService) {
        this.settingsService = settingsService;
        this.userService = userService;
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public String handleMaxUploadSizeExceededException(MaxUploadSizeExceededException ex, RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("error", "File size exceeds the maximum allowed limit (100MB). Please upload a smaller file.");
        return "redirect:/admin/files/upload";
    }

    @ModelAttribute
    public void addRoleAttributes(Model model, Authentication authentication) {
        String username = "anonymous";
        String userRole = "anonymous";
        Set<String> permissions = new HashSet<>();

        if (authentication != null && authentication.isAuthenticated()) {
            username = authentication.getName();
            
            User user = userService.findByUsername(username);
            if (user != null && user.getRoles() != null) {
                for (Role role : user.getRoles()) {
                    userRole = role.getName().toUpperCase();
                    if (role.getPermissions() != null) {
                        for (Permission perm : role.getPermissions()) {
                            permissions.add(perm.name());
                        }
                    }
                }
            }
        }

        // Legacy flags for backward compatibility
        model.addAttribute("isAdmin", "ADMIN".equals(userRole));
        model.addAttribute("isUser", "USER".equals(userRole));

        // New flexible attributes
        model.addAttribute("userRole", userRole.toLowerCase());
        model.addAttribute("permissions", permissions);
        model.addAttribute("currentUsername", username);

        // Add settings and user to model for server-side rendering
        if (authentication != null && authentication.isAuthenticated()) {
            User user = userService.findByUsernameWithAvatar(username);
            if (user != null) {
                Settings settings = settingsService.getSettingsForUser(user);
                model.addAttribute("settings", settings);
                model.addAttribute("currentUser", user);
            }
        }
    }

    @ModelAttribute
    public void addLocaleAttributes(Model model, Locale locale) {
        // Add locale to model for formatting
        model.addAttribute("currentLocale", locale);
        
        // Get format settings based on locale (default to English if not found)
        String lang = locale.getLanguage();
        FormatSettings settings = FORMAT_SETTINGS.getOrDefault(lang, FORMAT_SETTINGS.get(LOCALE_EN));
        
        model.addAttribute("dateFormat", settings.datePattern);
        model.addAttribute("dateTimeFormat", settings.dateTimePattern);
        model.addAttribute("shortDateFormat", settings.shortDatePattern);
        model.addAttribute("currencySymbol", settings.currencySymbol);
        model.addAttribute("currencyCode", settings.currencyCode);
        
        // Add exchange rate info
        model.addAttribute("exchangeRateInfo", CurrencyFormatter.getExchangeRateInfo());
    }
    
    // Helper method to format currency based on locale with conversion
    public static String formatCurrency(BigDecimal amountUSD, Locale locale) {
        if (amountUSD == null) {
            amountUSD = BigDecimal.ZERO;
        }
        return CurrencyFormatter.formatWithSymbol(amountUSD, locale);
    }

    // Helper method to format date based on locale
    public static String formatDate(LocalDate date, Locale locale) {
        if (date == null) return "-";
        String lang = locale.getLanguage();
        FormatSettings settings = FORMAT_SETTINGS.getOrDefault(lang, FORMAT_SETTINGS.get(LOCALE_EN));
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(settings.datePattern);
            return date.format(formatter);
        } catch (Exception e) {
            return date.toString();
        }
    }

    // Helper method to format date-time based on locale
    public static String formatDateTime(LocalDateTime dateTime, Locale locale) {
        if (dateTime == null) return "-";
        String lang = locale.getLanguage();
        FormatSettings settings = FORMAT_SETTINGS.getOrDefault(lang, FORMAT_SETTINGS.get(LOCALE_EN));
        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(settings.dateTimePattern);
            return dateTime.format(formatter);
        } catch (Exception e) {
            return dateTime.toString();
        }
    }
}
