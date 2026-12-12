package ru.mirea.petgo.android.user;

import com.google.gson.Gson;
import org.junit.Test;

import ru.mirea.petgo.android.network.AuthApi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UserContractTest {
    private final Gson gson = new Gson();

    @Test
    public void profileSupportsBothWalkPermissionsAndAdminUpdates() {
        UserDto user = gson.fromJson("""
                {"id":"u1","username":"Иван","email":"a@example.org","role":"OWNER",
                 "accessLevel":"EDITOR","enabled":true,"passwordChangeRequired":true,"version":7}
                """, UserDto.class);

        assertTrue(user.owner());
        assertTrue(user.canWrite());
        assertFalse(user.admin());
        assertTrue(user.passwordChangeRequired());
        assertTrue(user.canEditPet("u1"));
        assertFalse(user.canEditPet("u2"));
        assertTrue(user.matches("ИВАН", "OWNER"));
        assertFalse(user.matches("", "WALKER"));

        var update = new UserDirectoryApi.Update("Иван", user.email(), "OWNER", "VIEWER", user);
        var body = gson.toJsonTree(update).getAsJsonObject();
        assertEquals(7, body.get("version").getAsLong());
        assertTrue(body.get("enabled").getAsBoolean());
        assertFalse(body.has("temporaryPassword"));
    }

    @Test
    public void blockedAccountRemainsSearchableButCannotBePicked() {
        UserDto user = gson.fromJson("""
                {"username":"Оля","email":"walker@example.org","role":"WALKER",
                 "accessLevel":"VIEWER","enabled":false}
                """, UserDto.class);
        assertTrue(user.matches("WALKER@", null));
        assertFalse(user.matches("", "WALKER"));
        assertTrue(user.walker());
        assertFalse(user.canWrite());
    }

    @Test
    public void nativeLoginSendsClientTypeAndRedactsPassword() {
        var login = new AuthApi.Login("a@example.org", "test-password", "NATIVE");
        assertEquals("NATIVE", gson.toJsonTree(login).getAsJsonObject().get("clientType").getAsString());
        assertFalse(login.toString().contains(login.password()));
    }
}
