package com.example.library.service;

import com.example.library.entity.Settings;
import com.example.library.entity.User;
import com.example.library.repository.SettingsRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class SettingsService {

    private final SettingsRepository settingsRepository;

    @Autowired
    public SettingsService(SettingsRepository settingsRepository) {
        this.settingsRepository = settingsRepository;
    }

    public Settings getSettingsForUser(User user) {
        Optional<Settings> settings = settingsRepository.findByUser(user);
        if (settings.isPresent()) {
            return settings.get();
        }
        // Create new settings if not exists
        Settings newSettings = new Settings(user);
        return settingsRepository.save(newSettings);
    }

    public Settings getSettingsForUserId(Long userId) {
        Optional<Settings> settings = settingsRepository.findByUserId(userId);
        if (settings.isPresent()) {
            return settings.get();
        }
        return null;
    }

    @Transactional
    public Settings updateLanguage(User user, String language) {
        Settings settings = getSettingsForUser(user);
        settings.setLanguage(language);
        return settingsRepository.save(settings);
    }

    @Transactional
    public Settings updateTheme(User user, String theme) {
        Settings settings = getSettingsForUser(user);
        settings.setTheme(theme);
        return settingsRepository.save(settings);
    }

    @Transactional
    public Settings updateNotifications(User user, Boolean emailNotifications) {
        Settings settings = getSettingsForUser(user);
        settings.setEmailNotifications(emailNotifications);
        return settingsRepository.save(settings);
    }

    @Transactional
    public Settings saveSettings(Settings settings) {
        return settingsRepository.save(settings);
    }

    @Transactional
    public Settings resetToDefault(User user) {
        Settings settings = getSettingsForUser(user);
        settings.setLanguage("en");
        settings.setTheme("light");
        settings.setEmailNotifications(true);
        return settingsRepository.save(settings);
    }
}
