package com.example.library.controller;

import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.auth.oauth2.GoogleTokenResponse;
import com.google.api.client.http.HttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.jackson2.JacksonFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.servlet.http.HttpSession;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;

@Slf4j
@Controller
public class OAuth2CallbackController {

    private static final JsonFactory JSON_FACTORY = JacksonFactory.getDefaultInstance();
    private static final HttpTransport HTTP_TRANSPORT = new NetHttpTransport();

    @Value("${GOOGLE_OAUTH2_CLIENT_ID:}")
    private String clientId;

    @Value("${GOOGLE_OAUTH2_CLIENT_SECRET:}")
    private String clientSecret;

    @Value("${GOOGLE_OAUTH2_REDIRECT_URI:http://localhost:8081/oauth2/callback}")
    private String redirectUri;

    @Value("${GOOGLE_OAUTH2_CREDENTIALS_FILE:client_secret.json}")
    private String credentialsFile;

    @GetMapping("/oauth2/authorize")
    public String authorize(HttpSession session, RedirectAttributes redirect) {
        try {
            String authUrl = getAuthorizationUrl();
            return "redirect:" + authUrl;
        } catch (Exception e) {
            log.error("Failed to get authorization URL", e);
            redirect.addFlashAttribute("error", "Failed to connect to Google: " + e.getMessage());
            return "redirect:/admin/report-management";
        }
    }

    @GetMapping("/oauth2/callback")
    public String callback(@RequestParam("code") String code, HttpSession session, RedirectAttributes redirect) {
        try {
            log.info("Received OAuth2 callback");
            
            GoogleClientSecrets clientSecrets = loadClientSecrets();
            
            GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                    HTTP_TRANSPORT, JSON_FACTORY, clientSecrets,
                    Arrays.asList(
                            "https://www.googleapis.com/auth/documents",
                            "https://www.googleapis.com/auth/spreadsheets",
                            "https://www.googleapis.com/auth/drive.file"
                    )
            ).build();

            GoogleTokenResponse response = flow.newTokenRequest(code).setRedirectUri(redirectUri).execute();
            
            // Store tokens in session
            session.setAttribute("accessToken", response.getAccessToken());
            session.setAttribute("refreshToken", response.getRefreshToken());
            session.setAttribute("tokenExpiry", System.currentTimeMillis() + (response.getExpiresInSeconds() * 1000));

            log.info("OAuth2 authorization successful");
            redirect.addFlashAttribute("success", "Connected to Google successfully!");
            return "redirect:/admin/report-management";
        } catch (Exception e) {
            log.error("OAuth2 callback failed", e);
            redirect.addFlashAttribute("error", "Failed to connect to Google: " + e.getMessage());
            return "redirect:/admin/report-management";
        }
    }

    @GetMapping("/oauth2/disconnect")
    public String disconnect(HttpSession session, RedirectAttributes redirect) {
        session.removeAttribute("accessToken");
        session.removeAttribute("refreshToken");
        session.removeAttribute("tokenExpiry");
        redirect.addFlashAttribute("success", "Disconnected from Google");
        return "redirect:/admin/report-management";
    }

    private String getAuthorizationUrl() throws Exception {
        GoogleClientSecrets clientSecrets = loadClientSecrets();
        
        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                HTTP_TRANSPORT, JSON_FACTORY, clientSecrets,
                Arrays.asList(
                        "https://www.googleapis.com/auth/documents",
                        "https://www.googleapis.com/auth/spreadsheets"
                )
        ).build();

        return flow.newAuthorizationUrl().setRedirectUri(redirectUri).build();
    }

    private GoogleClientSecrets loadClientSecrets() throws Exception {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream(credentialsFile);
             InputStreamReader reader = new InputStreamReader(is, StandardCharsets.UTF_8)) {
            return GoogleClientSecrets.load(JSON_FACTORY, reader);
        } catch (Exception e) {
            GoogleClientSecrets.Details details = new GoogleClientSecrets.Details();
            details.setClientId(clientId);
            details.setClientSecret(clientSecret);
            GoogleClientSecrets secrets = new GoogleClientSecrets();
            secrets.setWeb(details);
            return secrets;
        }
    }
}
