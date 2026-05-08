package com.example.library.service;

import java.util.List;

public interface GoogleSheetsService {
    SpreadsheetResult createSpreadsheet(String title, String sheetName);
    void share(String id, List<String> emails, String role);
    List<List<Object>> getData(String id, String range);
    boolean isEnabled();

    class SpreadsheetResult {
        private final String id;
        private final String url;
        private final String title;

        public SpreadsheetResult(String id, String url, String title) {
            this.id = id;
            this.url = url;
            this.title = title;
        }

        public String getId() { return id; }
        public String getUrl() { return url; }
        public String getTitle() { return title; }
    }
}
