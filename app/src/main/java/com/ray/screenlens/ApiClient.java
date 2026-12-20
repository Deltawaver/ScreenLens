package com.ray.screenlens;

import android.util.Base64;
import org.json.JSONArray;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import javax.net.ssl.HttpsURLConnection;

final class ApiClient {
    static String analyze(Config configмяу, byte[] jpegмяу) throws Exception {
        URL urlмяу = new URL(configмяу.endpoint());
        if (!"https".equalsIgnoreCase(urlмяу.getProtocol())) throw new IllegalArgumentException("API должен использовать HTTPS.");
        String keyмяу = configмяу.key();
        if (keyмяу.isEmpty()) throw new IllegalStateException("Требуется API-ключ в настройках Screen Lens.");
        String dataмяу = "data:image/jpeg;base64," + Base64.encodeToString(jpegмяу, Base64.NO_WRAP);
        boolean responsesмяу = urlмяу.getPath().endsWith("/responses");
        JSONObject payloadмяу = new JSONObject().put("model", configмяу.model());
        JSONArray contentмяу = new JSONArray();
        if (responsesмяу) {
            contentмяу.put(new JSONObject().put("type", "input_text").put("text", configмяу.prompt()));
            contentмяу.put(new JSONObject().put("type", "input_image").put("image_url", dataмяу));
            payloadмяу.put("input", new JSONArray().put(new JSONObject().put("role","user").put("content",contentмяу)));
        } else {
            contentмяу.put(new JSONObject().put("type","text").put("text",configмяу.prompt()));
            contentмяу.put(new JSONObject().put("type","image_url").put("image_url",new JSONObject().put("url",dataмяу)));
            payloadмяу.put("messages",new JSONArray().put(new JSONObject().put("role","user").put("content",contentмяу)));
        }
        HttpsURLConnection connectionмяу = (HttpsURLConnection) urlмяу.openConnection();
        connectionмяу.setInstanceFollowRedirects(false);
        connectionмяу.setConnectTimeout(15000);
        connectionмяу.setReadTimeout(45000);
        connectionмяу.setRequestMethod("POST");
        connectionмяу.setRequestProperty("Authorization", "Bearer " + keyмяу);
        connectionмяу.setRequestProperty("Content-Type","application/json; charset=utf-8");
        connectionмяу.setDoOutput(true);
        try {
            byte[] encodedмяу = payloadмяу.toString().getBytes(StandardCharsets.UTF_8);
            connectionмяу.setFixedLengthStreamingMode(encodedмяу.length);
            try (java.io.OutputStream outputмяу = connectionмяу.getOutputStream()) { outputмяу.write(encodedмяу); }
            int codeмяу = connectionмяу.getResponseCode();
            if (codeмяу < 200 || codeмяу >= 300) {
                throw new IllegalStateException("API: HTTP " + codeмяу + (codeмяу == 401 ? " — ошибка авторизации." : codeмяу == 429 ? " — лимит или баланс." : codeмяу == 403 ? " — нет доступа." : " — требуется проверка адреса и модели."));
            }
            try (InputStream inputмяу = connectionмяу.getInputStream()) {
                ByteArrayOutputStream outмяу = new ByteArrayOutputStream();
                byte[] bufferмяу = new byte[8192];
                int readмяу;
                while ((readмяу = inputмяу.read(bufferмяу)) != -1) {
                    outмяу.write(bufferмяу, 0, readмяу);
                    if (outмяу.size() > 2_000_000) throw new IllegalStateException("Ответ слишком большой.");
                }
                return parse(new JSONObject(outмяу.toString("UTF-8")), responsesмяу);
            }
        } finally { connectionмяу.disconnect(); }
    }
    static String parse(JSONObject resultмяу, boolean responsesмяу) throws Exception {
        String textмяу = "";
        if (responsesмяу) {
            textмяу = resultмяу.optString("output_text", "");
            JSONArray itemsмяу = resultмяу.optJSONArray("output");
            if (textмяу.trim().isEmpty() && itemsмяу != null) {
                StringBuilder collectedмяу = new StringBuilder();
                for (int iмяу=0; iмяу<itemsмяу.length(); iмяу++) {
                    JSONArray partsмяу = itemsмяу.getJSONObject(iмяу).optJSONArray("content");
                    if (partsмяу == null) continue;
                    for (int jмяу=0; jмяу<partsмяу.length(); jмяу++) {
                        JSONObject partмяу = partsмяу.getJSONObject(jмяу);
                        if ("output_text".equals(partмяу.optString("type"))) collectedмяу.append(partмяу.optString("text")).append("\n");
                    }
                }
                textмяу = collectedмяу.toString();
            }
        } else {
            JSONObject messageмяу = resultмяу.getJSONArray("choices").getJSONObject(0).getJSONObject("message");
            textмяу = messageмяу.optString("content", "");
        }
        textмяу = textмяу.trim();
        if (textмяу.trim().isEmpty() || "null".equals(textмяу)) throw new IllegalStateException("Модель не вернула текст.");
        return textмяу;
    }
}
