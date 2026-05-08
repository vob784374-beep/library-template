package com.example.library.service.impl;

import com.example.library.service.GoogleDocsService;
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.jackson2.JacksonFactory;
import com.google.api.services.docs.v1.Docs;
import com.google.api.services.docs.v1.model.Document;
import com.google.auth.http.HttpCredentialsAdapter;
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
public class GoogleDocsServiceImpl implements GoogleDocsService {

    private static final Logger log = LoggerFactory.getLogger(GoogleDocsServiceImpl.class);
    private static final JsonFactory JSON_FACTORY = JacksonFactory.getDefaultInstance();
    private static final String SCOPE = "https://www.googleapis.com/auth/documents";

    @Value("${GOOGLE_DOCS_API_ENABLED:false}")
    private boolean apiEnabled;

    @Value("${GOOGLE_CREDENTIALS_FILE:studiotemplate.json}")
    private String credentialsFile;

    private final HttpSession httpSession;
    private Docs serviceAccountDocs;
    private boolean initialized = false;

    public GoogleDocsServiceImpl(HttpSession httpSession) {
        this.httpSession = httpSession;
    }

    @PostConstruct
    void init() {
        log.info("Initializing Google Docs API: enabled={}", apiEnabled);
        
        if (!apiEnabled) {
            return;
        }
        
        try {
            serviceAccountDocs = createDocsService();
            initialized = true;
            log.info("Google Docs API initialized (service account mode)");
        } catch (Exception e) {
            log.error("Failed to initialize Google Docs API: {}", e.getMessage());
        }
    }

    private Docs createDocsService() throws Exception {
        try (InputStream is = new ClassPathResource(credentialsFile).getInputStream()) {
            GoogleCredentials creds = GoogleCredentials.fromStream(is)
                    .createScoped(Collections.singleton(SCOPE));
            return new Docs.Builder(GoogleNetHttpTransport.newTrustedTransport(),
                    JSON_FACTORY, new HttpCredentialsAdapter(creds))
                    .setApplicationName("Library").build();
        }
    }

    private Docs getDocsService() {
        // Check for OAuth2 token first
        String accessToken = (String) httpSession.getAttribute("accessToken");
        Long expiry = (Long) httpSession.getAttribute("tokenExpiry");
        
        if (accessToken != null && (expiry == null || System.currentTimeMillis() < expiry)) {
            try {
                GoogleCredentials creds = new GoogleCredentials(new com.google.auth.oauth2.AccessToken(accessToken, null))
                        .createScoped(Collections.singleton(SCOPE));
                return new Docs.Builder(GoogleNetHttpTransport.newTrustedTransport(),
                        JSON_FACTORY, new HttpCredentialsAdapter(creds))
                        .setApplicationName("Library").build();
            } catch (Exception e) {
                log.warn("OAuth2 token invalid, falling back to service account");
            }
        }
        
        // Fall back to service account
        return serviceAccountDocs;
    }

    @Override
    public DocumentResult createDocument(String title, String content) {
        if (!initialized && !isOAuth2Connected()) {
            throw new RuntimeException("Google Docs API not initialized");
        }

        try {
            log.info("Creating document: {}", title);
            Docs docs = getDocsService();
            if (docs == null) {
                throw new RuntimeException("Google Docs API not available");
            }
            
            Document doc = docs.documents().create(new Document().setTitle(title)).execute();
            String url = "https://docs.google.com/document/d/" + doc.getDocumentId() + "/edit";
            log.info("Created: {}", url);
            return new DocumentResult(doc.getDocumentId(), url, title);
        } catch (Exception e) {
            log.error("Create failed: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to create document: " + e.getMessage(), e);
        }
    }

    @Override
    public void share(String id, List<String> emails, String role) {
        throw new UnsupportedOperationException("Sharing requires Drive API");
    }

    @Override
    public String getContent(String id) {
        if (!initialized && !isOAuth2Connected()) {
            throw new RuntimeException("Google Docs API not initialized");
        }
        try {
            Docs docs = getDocsService();
            Document doc = docs.documents().get(id).execute();
            return doc.getTitle();
        } catch (Exception e) {
            throw new RuntimeException("Failed to get document: " + e.getMessage(), e);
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
