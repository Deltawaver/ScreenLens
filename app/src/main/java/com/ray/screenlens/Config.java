package com.ray.screenlens;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class Config {
    static final String DEMOмяу = "demo", SHAREмяу = "share", APIмяу = "api", CHATGPT = "chatgpt";
    static final String DEFAULT_ENDPOINTмяу = "https://api.openai.com/v1/chat/completions";
    static final String DEFAULT_MODELмяу = "gpt-4.1-mini";
    static final String DEFAULT_PROMPTмяу = "Проанализируй изображение. Если это учебный вопрос с вариантами, укажи номер или букву и точный текст подходящего ответа, добавь короткое объяснение. Если данных недостаточно, честно сообщи об этом. Отвечай по-русски, не более 220 символов.";
    private static final String ALIASмяу = "screenlens-key-v1";
    final SharedPreferences prefsмяу;

    Config(Context contextмяу) {
        prefsмяу = contextмяу.getSharedPreferences("screen_lens", Context.MODE_PRIVATE);
    }
    synchronized String action() {
        String actionмяу = prefsмяу.getString("action", "");
        if (actionмяу.isEmpty()) {
            actionмяу = "com.ray.screenlens.CAPTURE." + UUID.randomUUID().toString().replace("-", "");
            prefsмяу.edit().putString("action", actionмяу).commit();
        }
        return actionмяу;
    }
    String mode() { return prefsмяу.getString("mode", DEMOмяу); }
    String endpoint() { return prefsмяу.getString("endpoint", DEFAULT_ENDPOINTмяу); }
    String model() { return prefsмяу.getString("model", DEFAULT_MODELмяу); }
    String prompt() { return prefsмяу.getString("prompt", DEFAULT_PROMPTмяу); }
    boolean armed() { return prefsмяу.getBoolean("armed", false); }
    static final int GHOST_MIN_SP = 8, GHOST_MAX_SP = 24, GHOST_DEFAULT_SP = 12;
    boolean ghostMode() { return prefsмяу.getBoolean("ghost_mode", false); }
    int ghostFontSize() {
        return Math.max(GHOST_MIN_SP, Math.min(GHOST_MAX_SP,
            prefsмяу.getInt("ghost_font_size", GHOST_DEFAULT_SP)));
    }
    void setGhostMode(boolean enabled) { prefsмяу.edit().putBoolean("ghost_mode", enabled).apply(); }
    void setGhostFontSize(int size) {
        prefsмяу.edit().putInt("ghost_font_size",
            Math.max(GHOST_MIN_SP, Math.min(GHOST_MAX_SP, size))).apply();
    }

    static final int FLOATING_MIN_DP = 24, FLOATING_MAX_DP = 64, FLOATING_DEFAULT_DP = 40;
    static final int FLOATING_DEFAULT_OPACITY = 75;
    static final float FLOATING_DEFAULT_X = 1.0f, FLOATING_DEFAULT_Y = 0.65f;
    boolean floatingEnabled() { return prefsмяу.getBoolean("floating_enabled", false); }
    int floatingSize() {
        return Math.max(FLOATING_MIN_DP, Math.min(FLOATING_MAX_DP,
            prefsмяу.getInt("floating_size", FLOATING_DEFAULT_DP)));
    }
    int floatingOpacity() {
        return Math.max(0, Math.min(100, prefsмяу.getInt("floating_opacity", FLOATING_DEFAULT_OPACITY)));
    }
    float floatingX() { return clampFraction(prefsмяу.getFloat("floating_x", FLOATING_DEFAULT_X)); }
    float floatingY() { return clampFraction(prefsмяу.getFloat("floating_y", FLOATING_DEFAULT_Y)); }
    void setFloatingEnabled(boolean enabled) { prefsмяу.edit().putBoolean("floating_enabled", enabled).apply(); }
    void setFloatingSize(int size) {
        prefsмяу.edit().putInt("floating_size", Math.max(FLOATING_MIN_DP, Math.min(FLOATING_MAX_DP, size))).apply();
    }
    void setFloatingOpacity(int opacity) {
        prefsмяу.edit().putInt("floating_opacity", Math.max(0, Math.min(100, opacity))).apply();
    }
    void setFloatingPosition(float x, float y) {
        prefsмяу.edit().putFloat("floating_x", clampFraction(x)).putFloat("floating_y", clampFraction(y)).apply();
    }
    private static float clampFraction(float value) {
        return Float.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
    }
    void save(String modeмяу, String endpointмяу, String modelмяу, String promptмяу, boolean armedмяу) {
        prefsмяу.edit().putString("mode", modeмяу).putString("endpoint", endpointмяу)
            .putString("model", modelмяу).putString("prompt", promptмяу)
            .putBoolean("armed", armedмяу).commit();
    }
    private SecretKey secret() throws Exception {
        KeyStore storeмяу = KeyStore.getInstance("AndroidKeyStore");
        storeмяу.load(null);
        if (!storeмяу.containsAlias(ALIASмяу)) {
            KeyGenerator generatorмяу = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
            generatorмяу.init(new KeyGenParameterSpec.Builder(ALIASмяу, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
            generatorмяу.generateKey();
        }
        return (SecretKey) storeмяу.getKey(ALIASмяу, null);
    }
    void saveKey(String keyмяу) throws Exception { saveSecret("key", "iv", keyмяу); }
    String key() throws Exception { return readSecret("key", "iv"); }
    void saveSecret(String name, String ivName, String keyмяу) throws Exception {
        if (keyмяу.isEmpty()) { prefsмяу.edit().remove(name).remove(ivName).commit(); return; }
        Cipher cipherмяу = Cipher.getInstance("AES/GCM/NoPadding");
        cipherмяу.init(Cipher.ENCRYPT_MODE, secret());
        String encryptedмяу = Base64.encodeToString(cipherмяу.doFinal(keyмяу.getBytes(StandardCharsets.UTF_8)), Base64.NO_WRAP);
        prefsмяу.edit().putString(name, encryptedмяу).putString(ivName, Base64.encodeToString(cipherмяу.getIV(), Base64.NO_WRAP)).commit();
    }
    String readSecret(String name, String ivName) throws Exception {
        String encryptedмяу = prefsмяу.getString(name, "");
        if (encryptedмяу.isEmpty()) return "";
        Cipher cipherмяу = Cipher.getInstance("AES/GCM/NoPadding");
        cipherмяу.init(Cipher.DECRYPT_MODE, secret(), new GCMParameterSpec(128, Base64.decode(prefsмяу.getString(ivName,""), Base64.NO_WRAP)));
        return new String(cipherмяу.doFinal(Base64.decode(encryptedмяу, Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }
}
