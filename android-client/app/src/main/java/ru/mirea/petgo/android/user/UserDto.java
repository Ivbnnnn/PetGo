package ru.mirea.petgo.android.user;

import com.google.gson.annotations.SerializedName;
import java.util.Locale;

public record UserDto(String id, String username, String email, String role, String accessLevel,
                      boolean enabled,
                      @SerializedName(value = "passwordChangeRequired", alternate = {"must_change_password"})
                      boolean passwordChangeRequired, String createdAt, long version) {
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

    public boolean canEditPet(String ownerId) {
        return owner() && (admin() || id.equals(ownerId));
    }

    boolean matches(String query, String requiredRole) {
        if (requiredRole != null && (!enabled || !requiredRole.equals(role))) {
            return false;
        }
        String text = query.trim().toLowerCase(Locale.ROOT);
        return username.toLowerCase(Locale.ROOT).contains(text)
                || email.toLowerCase(Locale.ROOT).contains(text);
    }
}
