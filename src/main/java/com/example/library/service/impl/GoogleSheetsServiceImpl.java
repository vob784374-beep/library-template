package com.example.library.service.impl;

import com.example.library.service.GoogleSheetsService;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.Spreadsheet;
import com.google.api.services.sheets.v4.model.SpreadsheetProperties;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import javax.servlet.http.HttpSession;
import java.io.InputStream;
import java.util.Collections;
import java.util.List;

@Service
public class GoogleSheetsServiceImpl implements GoogleSheetsService {

    private static final Logger log = LoggerFactory.getLogger(GoogleSheetsServiceImpl.class);
    private static final JsonFactory JSON_FACTORY = JacksonFactory.getDefaultInstance();
    private static final String SCOPE = "https://www.googleapis.com/auth/spreadsheets";

    @Value("${GOOGLE_SHEETS_API_ENABLED:false}")
    private boolean apiEnabled;

    @Value("${GOOGLE_CREDENTIALS_FILE:studiotemplate.json}")
    private String credentialsFile;

    private final HttpSession httpSession;
    private Sheets serviceAccountSheets;
    private boolean initialized = false;

    public GoogleSheetsServiceImpl(HttpSession httpSession) {
        this.httpSession = httpSession;
    }

    @PostConstruct
    void init() {
        log.info("Initializing Google Sheets API: enabled={}", apiEnabled);
        
        if (!apiEnabled) {
            return;
        }
        
        try {
            serviceAccountSheets = createSheetsService();
            initialized = true;
            log.info("Google Sheets API initialized (service account mode)");
        } catch (Exception e) {
            log.error("Failed to initialize Google Sheets API: {}", e.getMessage());
        }
    }

    private Sheets createSheetsService() throws Exception {
        try (InputStream is = new ClassPathResource(credentialsFile).getInputStream()) {
            GoogleCredentials creds = GoogleCredentials.fromStream(is)
                    .createScoped(Collections.singleton(SCOPE));
            return new Sheets.Builder(GoogleNetHttpTransport.newTrustedTransport(),
                    JSON_FACTORY, new HttpCredentialsAdapter(creds))
                    .setApplicationName("Library").build();
        }
    }

    private Sheets getSheetsService() {
        // Check for OAuth2 token first
        String accessToken = (String) httpSession.getAttribute("accessToken");
        Long expiry = (Long) httpSession.getAttribute("tokenExpiry");
        
        if (accessToken != null && (expiry == null || System.currentTimeMillis() < expiry)) {
            try {
                GoogleCredentials creds = new GoogleCredentials(new AccessToken(accessToken, null))
                        .createScoped(Collections.singleton(SCOPE));
                return new Sheets.Builder(GoogleNetHttpTransport.newTrustedTransport(),
                        JSON_FACTORY, new HttpCredentialsAdapter(creds))
                        .setApplicationName("Library").build();
            } catch (Exception e) {
                log.warn("OAuth2 token invalid, falling back to service account");
            }
        }
        
        return serviceAccountSheets;
    }

    @Override
    public SpreadsheetResult createSpreadsheet(String title, String sheetName) {
        if (!initialized && !isOAuth2Connected()) {
            throw new RuntimeException("Google Sheets API not initialized");
        }

        try {
            log.info("Creating spreadsheet: {}", title);
            Sheets sheets = getSheetsService();
            if (sheets == null) {
                throw new RuntimeException("Google Sheets API not available");
            }
            
            Spreadsheet spreadsheet = new Spreadsheet()
                    .setProperties(new SpreadsheetProperties().setTitle(title));
            spreadsheet = sheets.spreadsheets().create(spreadsheet).execute();
            
            String url = "https://docs.google.com/spreadsheets/d/" + spreadsheet.getSpreadsheetId() + "/edit";
            log.info("Created: {}", url);
            return new SpreadsheetResult(spreadsheet.getSpreadsheetId(), url, title);
        } catch (Exception e) {
            log.error("Create failed: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to create spreadsheet: " + e.getMessage(), e);
        }
    }

    @Override
    public void share(String id, List<String> emails, String role) {
        throw new UnsupportedOperationException("Sharing requires Drive API");
    }

    @Override
    public List<List<Object>> getData(String id, String range) {
        if (!initialized && !isOAuth2Connected()) {
            throw new RuntimeException("Google Sheets API not initialized");
        }
        try {
            Sheets sheets = getSheetsService();
            return sheets.spreadsheets().values().get(id, range).execute().getValues();
        } catch (Exception e) {
            throw new RuntimeException("Failed to get data: " + e.getMessage(), e);
        }
    }

    @Override
    public boolean isEnabled() {
        return initialized || isOAuth2Connected();
    }

    private boolean isOAuth2Connected() {
        String accessToken = (String) httpSession.getAttribute("accessToken");
        Long expiry = (Long) httpSession.getAttribute("tokenExpiry");
        return accessToken != null && (expiry == null || System.currentTimeMillis() < expiry);
    }
}
