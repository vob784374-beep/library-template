package com.example.library.controller;

import com.example.library.entity.Settings;
import com.example.library.entity.User;
import com.example.library.service.SettingsService;
import com.example.library.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import org.springframework.web.servlet.i18n.SessionLocaleResolver;
import java.util.Locale;
import java.util.Set;

@Controller
public class SettingsController {

    private final SettingsService settingsService;
    private final UserService userService;
    private final MessageSource messageSource;

    @Autowired
    public SettingsController(SettingsService settingsService, UserService userService, MessageSource messageSource) {
        this.settingsService = settingsService;
        this.userService = userService;
        this.messageSource = messageSource;
    }

    // Add settings to model for all controller methods - enables server-side theme rendering
    @ModelAttribute
    public void addSettingsToModel(Model model, Authentication authentication) {
        if (authentication != null) {
            String username = authentication.getName();
            User user = userService.findByUsername(username);
            if (user != null) {
                Settings settings = settingsService.getSettingsForUser(user);
                model.addAttribute("settings", settings);
            }
        }
    }

    @GetMapping("/admin/settings")
    public String settings(Model model, Authentication authentication, HttpSession session) {
        if (authentication == null) {
            return "redirect:/admin/auth/login";
        }
        
        String username = authentication.getName();
        User user = userService.findByUsername(username);
        
        if (user != null) {
            Settings settings = settingsService.getSettingsForUser(user);
            model.addAttribute("settings", settings);
            
            // Get permissions from session
            @SuppressWarnings("unchecked")
            Set<String> permissions = (Set<String>) session.getAttribute("permissions");
            if (permissions != null) {
                model.addAttribute("permissions", permissions);
            }
            
            // Add current locale to model
            Locale currentLocale = LocaleContextHolder.getLocale();
            model.addAttribute("currentLocale", currentLocale.getLanguage());
        }
        
        return "admin/settings";
    }

    @GetMapping("/admin/settings/save")
    public String saveSettingsGet(
            @RequestParam(required = false) String lang,
            @RequestParam(required = false) String theme,
            @RequestParam(required = false) Boolean emailNotifications,
            Authentication authentication,
            HttpServletRequest request,
            HttpSession session) {
        
        String username = authentication.getName();
        User user = userService.findByUsername(username);
        
        if (user != null) {
            Settings settings = settingsService.getSettingsForUser(user);
            
            // Always update theme if provided
            if (theme != null) {
                settings.setTheme(theme);
            }
            
            // Always update emailNotifications if provided
            if (emailNotifications != null) {
                settings.setEmailNotifications(emailNotifications);
            }
            
            // Only update language if explicitly provided (not from hidden field)
            if (lang != null && !lang.equals("${#locale.language}")) {
                settings.setLanguage(lang);
                // Update session locale
                Locale locale = "vi".equals(lang) ? new Locale("vi") : Locale.ENGLISH;
                session.setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, locale);
                LocaleContextHolder.setLocale(locale);
            }
            
            settingsService.saveSettings(settings);
        }
        
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isEmpty() && !referer.contains("/settings/save")) {
            return "redirect:" + referer;
        }
        return "redirect:/admin/settings";
    }

    @GetMapping("/admin/settings/language")
    public String changeLanguageGet(
            @RequestParam String lang,
            HttpSession session,
            HttpServletRequest request) {
        
        // Update session locale
        Locale locale = "vi".equals(lang) ? new Locale("vi") : Locale.ENGLISH;
        session.setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, locale);
        LocaleContextHolder.setLocale(locale);
        
        // Redirect back to referring page, or to dashboard if not available
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isEmpty() && !referer.contains("/settings/language")) {
            // Remove any language parameter from referer to avoid loop
            referer = referer.replaceAll("[?&]lang=[a-z]+", "");
            return "redirect:" + referer;
        }
        return "redirect:/admin/dashboard";
    }
    
    @PostMapping("/admin/settings/language")
    public String changeLanguage(
            @RequestParam String language,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request,
            HttpSession session) {
        
        String username = authentication.getName();
        User user = userService.findByUsername(username);
        
        if (user != null) {
            settingsService.updateLanguage(user, language);
            
            // Update session locale
            Locale locale = "vi".equals(language) ? new Locale("vi") : Locale.ENGLISH;
            session.setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, locale);
            
            LocaleContextHolder.setLocale(locale);
            
            String message = messageSource.getMessage("settings.saved", null, locale);
            redirectAttributes.addFlashAttribute("successMessage", message);
        }
        
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isEmpty()) {
            return "redirect:" + referer;
        }
        return "redirect:/admin/settings";
    }

    @PostMapping("/admin/settings")
    public String saveSettings(
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String theme,
            @RequestParam(required = false) Boolean emailNotifications,
            Authentication authentication,
            RedirectAttributes redirectAttributes,
            HttpSession session) {
        
        String username = authentication.getName();
        User user = userService.findByUsername(username);
        
        if (user != null) {
            Settings settings = settingsService.getSettingsForUser(user);
            
            if (language != null) {
                settings.setLanguage(language);
                // Update session locale
                Locale locale = "vi".equals(language) ? new Locale("vi") : Locale.ENGLISH;
                session.setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, locale);
                LocaleContextHolder.setLocale(locale);
            }
            
            if (theme != null) {
                settings.setTheme(theme);
            }
            
            if (emailNotifications != null) {
                settings.setEmailNotifications(emailNotifications);
            }
            
            settingsService.saveSettings(settings);
            
            Locale currentLocale = LocaleContextHolder.getLocale();
            String message = messageSource.getMessage("settings.saved", null, currentLocale);
            redirectAttributes.addFlashAttribute("successMessage", message);
        }
        
        return "redirect:/admin/settings";
    }

    @GetMapping("/admin/settings/reset")
    public String resetSettings(Authentication authentication, RedirectAttributes redirectAttributes, HttpSession session) {
        String username = authentication.getName();
        User user = userService.findByUsername(username);
        
        if (user != null) {
            settingsService.resetToDefault(user);
            
            // Reset session locale to English
            session.setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, Locale.ENGLISH);
            LocaleContextHolder.setLocale(Locale.ENGLISH);
            
            Locale currentLocale = Locale.ENGLISH;
            String message = messageSource.getMessage("settings.reset.success", null, currentLocale);
            redirectAttributes.addFlashAttribute("successMessage", message);
        }
        
        return "redirect:/admin/settings";
    }
}
