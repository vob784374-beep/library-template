package com.example.library.config;

import org.springframework.context.annotation.Configuration;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.util.Properties;

@Configuration
public class DotenvConfig {

    static {
        // Load .env file and set as system properties
        try {
            Properties props = new Properties();
            try (BufferedReader reader = new BufferedReader(new FileReader(".env"))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty() && !line.startsWith("#")) {
                        String[] parts = line.split("=", 2);
                        if (parts.length == 2) {
                            props.setProperty(parts[0].trim(), parts[1].trim());
                        }
                    }
                }
            } catch (IOException e) {
                // .env file not found, continue without it
            }
            
            // Set as system properties
            for (String key : props.stringPropertyNames()) {
                System.setProperty(key, props.getProperty(key));
            }
        } catch (Exception e) {
            // Ignore any errors
        }
    }
}
