package com.cscodetech.freshfastfooddeliveryboy.utils;

import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Android Keystore AES-256-GCM storage for session tokens with automatic
 * one-way migration from legacy plaintext SharedPreferences.
 */
public final class SecureTokenStore {

    private static final String KEYSTORE_PROVIDER = "AndroidKeyStore";
    private static final String KEY_ALIAS = "chasqui_rider_session_aes_key";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String KEY_ENCRYPTED_TOKEN = "session_token_enc_v1";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_LENGTH = 12;

    private SecureTokenStore() {
    }

    public static void saveToken(SharedPreferences prefs, String legacyKey, String token) {
        if (prefs == null) {
            return;
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.remove(legacyKey);
        if (token == null || token.trim().isEmpty()) {
            editor.remove(KEY_ENCRYPTED_TOKEN);
            editor.apply();
            return;
        }
        String encrypted = encrypt(token.trim());
        if (encrypted != null) {
            editor.putString(KEY_ENCRYPTED_TOKEN, encrypted);
        }
        editor.apply();
    }

    public static String readToken(SharedPreferences prefs, String legacyKey) {
        if (prefs == null) {
            return "";
        }
        String encrypted = prefs.getString(KEY_ENCRYPTED_TOKEN, "");
        if (encrypted != null && !encrypted.isEmpty()) {
            String decrypted = decrypt(encrypted);
            if (decrypted != null) {
                return decrypted;
            }
        }
        // Transparent migration from legacy plaintext key if present
        String legacy = prefs.getString(legacyKey, "");
        if (legacy != null && !legacy.trim().isEmpty()) {
            saveToken(prefs, legacyKey, legacy.trim());
            return legacy.trim();
        }
        return "";
    }

    public static void clearToken(SharedPreferences prefs, String legacyKey) {
        if (prefs == null) {
            return;
        }
        prefs.edit().remove(KEY_ENCRYPTED_TOKEN).remove(legacyKey).apply();
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore ks = KeyStore.getInstance(KEYSTORE_PROVIDER);
        ks.load(null);
        if (ks.containsAlias(KEY_ALIAS)) {
            KeyStore.SecretKeyEntry entry = (KeyStore.SecretKeyEntry) ks.getEntry(KEY_ALIAS, null);
            if (entry != null && entry.getSecretKey() != null) {
                return entry.getSecretKey();
            }
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER);
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT
        )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build();
        generator.init(spec);
        return generator.generateKey();
    }

    private static String encrypt(String plaintext) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
            byte[] iv = cipher.getIV();
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            byte[] combined = new byte[iv.length + ciphertext.length];
            System.arraycopy(iv, 0, combined, 0, iv.length);
            System.arraycopy(ciphertext, 0, combined, iv.length, ciphertext.length);
            return Base64.encodeToString(combined, Base64.NO_WRAP);
        } catch (Exception e) {
            return null;
        }
    }

    private static String decrypt(String encoded) {
        try {
            byte[] combined = Base64.decode(encoded, Base64.NO_WRAP);
            if (combined.length <= IV_LENGTH) {
                return null;
            }
            byte[] iv = new byte[IV_LENGTH];
            byte[] ciphertext = new byte[combined.length - IV_LENGTH];
            System.arraycopy(combined, 0, iv, 0, IV_LENGTH);
            System.arraycopy(combined, IV_LENGTH, ciphertext, 0, ciphertext.length);
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(GCM_TAG_BITS, iv));
            return new String(cipher.doFinal(ciphertext), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return null;
        }
    }
}
