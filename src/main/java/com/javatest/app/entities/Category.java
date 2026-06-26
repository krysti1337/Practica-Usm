package com.javatest.app.entities;

/**
 * Question topic. Stored as STRING in DB so values stay readable and reorderable.
 */
public enum Category {
    JAVA_CORE("Java Core"),
    SPRING("Spring"),
    DATABASES("Databases");

    private final String displayName;

    Category(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
