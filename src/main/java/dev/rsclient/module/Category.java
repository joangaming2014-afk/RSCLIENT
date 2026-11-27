package dev.rsclient.module;

public enum Category {
    MOVEMENT("Movement"), RENDER("Render"), WORLD("World"), MISC("Misc");

    public final String label;
    Category(String label) { this.label = label; }
}
