package ru.mirea.petgo.android.user;

public record UserDto(String id, String username, String role, String accessLevel,
                      boolean enabled, boolean passwordChangeRequired) {
    public boolean admin() {
        return "ADMIN".equals(accessLevel);
    }

    public boolean canWrite() {
        return admin() || "EDITOR".equals(accessLevel);
    }

    public boolean owner() {
        return "OWNER".equals(role);
    }

    public boolean walker() {
        return "WALKER".equals(role);
    }
}
