package org.example.models.enums;

/**
 * Bejelentkezési fiókok szerepkörei. A Spring Security authority neve "ROLE_" + name().
 */
public enum UserRoleEnum {
    ADMIN,
    OPERATOR,
    CLIENT;

    public String authority() {
        return "ROLE_" + name();
    }
}
