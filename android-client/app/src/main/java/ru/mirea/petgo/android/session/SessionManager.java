package ru.mirea.petgo.android.session;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

public final class SessionManager {

    private static final SessionManager INSTANCE =
            new SessionManager();

    private static final String KEY_ALIAS =
            "petgo_refresh_token_key";

    private static final String PREFS_NAME =
            "petgo_secure_session";

    private static final String PREF_REFRESH =
            "encrypted_refresh_token";

    private static final String ANDROID_KEYSTORE =
            "AndroidKeyStore";

    private static final String TRANSFORMATION =
            "AES/GCM/NoPadding";

    private static final int GCM_TAG_LENGTH = 128;
    private static final int GCM_IV_LENGTH = 12;

    // Access Token хранится только в оперативной памяти.
    private volatile String accessToken;

    private SharedPreferences preferences;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    // Вызывается при запуске приложения.
    public synchronized void initialize(Context context) {
        if (preferences == null) {
            preferences = context
                    .getApplicationContext()
                    .getSharedPreferences(
                            PREFS_NAME,
                            Context.MODE_PRIVATE
                    );
        }
    }

    private SharedPreferences requirePreferences() {
        if (preferences == null) {
            throw new IllegalStateException(
                    "SessionManager не инициализирован"
            );
        }
        return preferences;
    }

    // ACCESS TOKEN

    public void setAccessToken(String token) {
        accessToken = token;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public boolean hasAccessToken() {
        return accessToken != null
                && !accessToken.trim().isEmpty();
    }

    // REFRESH TOKEN

    public synchronized void setRefreshToken(String token) {

        SharedPreferences prefs = requirePreferences();

        if (token == null || token.trim().isEmpty()) {
            if (!prefs.edit().remove(PREF_REFRESH).commit()) {
                throw new IllegalStateException(
                        "Не удалось удалить refresh-токен"
                );
            }
            return;
        }

        try {
            SecretKey key = getOrCreateSecretKey();

            Cipher cipher =
                    Cipher.getInstance(TRANSFORMATION);

            cipher.init(Cipher.ENCRYPT_MODE, key);

            byte[] encrypted = cipher.doFinal(
                    token.getBytes(StandardCharsets.UTF_8)
            );

            byte[] iv = cipher.getIV();

            // Сохраняем IV вместе с зашифрованными данными.
            ByteBuffer buffer = ByteBuffer.allocate(
                    1 + iv.length + encrypted.length
            );

            buffer.put((byte) iv.length);
            buffer.put(iv);
            buffer.put(encrypted);

            String encoded = Base64.encodeToString(
                    buffer.array(),
                    Base64.NO_WRAP
            );

            if (!prefs.edit()
                    .putString(PREF_REFRESH, encoded)
                    .commit()) {
                throw new IllegalStateException(
                        "Не удалось сохранить refresh-токен"
                );
            }

        } catch (Exception error) {
            throw new IllegalStateException(
                    "Ошибка шифрования refresh-токена",
                    error
            );
        }
    }

    public synchronized String getRefreshToken() {

        SharedPreferences prefs = requirePreferences();

        String encoded = prefs.getString(
                PREF_REFRESH,
                null
        );

        if (encoded == null || encoded.trim().isEmpty()) {
            return null;
        }

        try {
            byte[] data = Base64.decode(
                    encoded,
                    Base64.NO_WRAP
            );

            ByteBuffer buffer = ByteBuffer.wrap(data);

            int ivLength = Byte.toUnsignedInt(
                    buffer.get()
            );

            if (ivLength != GCM_IV_LENGTH ||
                    buffer.remaining() <
                    ivLength + GCM_TAG_LENGTH / 8) {

                throw new IllegalStateException(
                        "Некорректный формат токена"
                );
            }

            byte[] iv = new byte[ivLength];
            buffer.get(iv);

            byte[] encrypted =
                    new byte[buffer.remaining()];

            buffer.get(encrypted);

            Cipher cipher =
                    Cipher.getInstance(TRANSFORMATION);

            SecretKey key = getOrCreateSecretKey();

            cipher.init(
                    Cipher.DECRYPT_MODE,
                    key,
                    new GCMParameterSpec(
                            GCM_TAG_LENGTH,
                            iv
                    )
            );

            byte[] decrypted =
                    cipher.doFinal(encrypted);

            return new String(
                    decrypted,
                    StandardCharsets.UTF_8
            );

        } catch (Exception error) {
            // Повреждённый или недоступный токен
            // нельзя использовать.
            prefs.edit().remove(PREF_REFRESH).commit();
            return null;
        }
    }

    // ANDROID KEYSTORE

    private SecretKey getOrCreateSecretKey()
            throws Exception {

        KeyStore keyStore =
                KeyStore.getInstance(ANDROID_KEYSTORE);

        keyStore.load(null);

        KeyStore.Entry entry = keyStore.getEntry(
                KEY_ALIAS,
                null
        );

        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry)
                    .getSecretKey();
        }

        KeyGenerator generator =
                KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES,
                        ANDROID_KEYSTORE
                );

        KeyGenParameterSpec specification =
                new KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT |
                        KeyProperties.PURPOSE_DECRYPT
                )
                .setBlockModes(
                        KeyProperties.BLOCK_MODE_GCM
                )
                .setEncryptionPaddings(
                        KeyProperties.ENCRYPTION_PADDING_NONE
                )
                .setKeySize(256)
                .build();

        generator.init(specification);

        return generator.generateKey();
    }

    // LOGOUT

    public synchronized void clearSession() {

        accessToken = null;

        SharedPreferences prefs = requirePreferences();

        if (!prefs.edit()
                .remove(PREF_REFRESH)
                .commit()) {
            throw new IllegalStateException(
                    "Не удалось очистить сессию"
            );
        }
    }
}
