package com.example.library.entity;

public enum Permission {
    VIEW_DASHBOARD("View Dashboard"),
    VIEW_BOOKS("View Books"),
    EDIT_BOOKS("Edit Books"),
    DELETE_BOOKS("Delete Books"),
    VIEW_READERS("View Readers"),
    EDIT_READERS("Edit Readers"),
    DELETE_READERS("Delete Readers"),
    VIEW_BORROWS("View Borrows"),
    EDIT_BORROWS("Edit Borrows"),
    DELETE_BORROWS("Delete Borrows"),
    VIEW_CATEGORIES("View Categories"),
    EDIT_CATEGORIES("Edit Categories"),
    DELETE_CATEGORIES("Delete Categories"),
    VIEW_TICKETS("View Tickets"),
    VIEW_REPORTS("View Reports"),
    CREATE_REPORTS("Create Reports"),
    MANAGE_REPORTS("Manage Reports"),
    VIEW_ANALYTICS("View Analytics"),
    MANAGE_USERS("Manage Users"),
    MANAGE_ROLES("Manage Roles"),
    MANAGE_PERMISSIONS("Manage Permissions"),
    MANAGE_SETTINGS("Manage Settings");

    private final String description;

    Permission(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public String getName() {
        return name();
    }
}
