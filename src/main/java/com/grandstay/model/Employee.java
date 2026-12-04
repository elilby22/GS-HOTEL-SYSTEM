package com.grandstay.model;

public record Employee(String email, String nameEn, String nameAr, Role role, String passwordHash) {

    public String displayName(boolean arabic) { return arabic && nameAr != null && !nameAr.isBlank() ? nameAr : nameEn; }

    public String firstName(boolean arabic) {
        return displayName(arabic).split("\\s+")[0];
    }

    public String initials() {
        String[] p = nameEn.split("\\s+");
        return (p[0].substring(0, 1) + (p.length > 1 ? p[1].substring(0, 1) : "")).toUpperCase();
    }
}
