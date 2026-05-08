package com.example.library.service;

import java.util.List;

public interface GoogleDocsService {
    DocumentResult createDocument(String title, String content);
    void share(String id, List<String> emails, String role);
    String getContent(String id);
    boolean isEnabled();

    class DocumentResult {
        private final String id;
        private final String url;
        private final String title;

        public DocumentResult(String id, String url, String title) {
            this.id = id;
            this.url = url;
            this.title = title;
        }

        public String getId() { return id; }
        public String getUrl() { return url; }
        public String getTitle() { return title; }
    }
}
