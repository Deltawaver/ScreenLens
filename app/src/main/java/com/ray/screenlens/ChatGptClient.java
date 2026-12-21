package com.ray.screenlens;

import android.content.Intent;
import android.net.Uri;
import android.util.Base64;
import java.io.*;
import java.math.BigInteger;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.RSAPublicKeySpec;
import java.util.*;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class ChatGptClient {
    private static final String AUTH = "https://auth.openai.com";
    private static final String API = "https://api.openai.com/v1";
    private static final String TOKEN = AUTH + "/api/accounts/oauth/token";
    private static final String SCOPE = "openid profile email offline_access resource.invoke chatgpt.tokens.use.direct";
    private static final String GRANT = "chatgpt.tokens.use.direct";
    private static final Object LOCK = new Object();
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int URL64 = Base64.URL_SAFE | Base64.NO_WRAP | Base64.NO_PADDING;

    static volatile String signInStatus = "";
    static volatile boolean signingIn;
    static final SignInNetwork signInNetwork = new SignInNetwork();
    private final Config config;

    ChatGptClient(Config config) { this.config = config; }

    private JSONObject records() throws Exception {
        String value = config.readSecret("chatgpt_accounts", "chatgpt_accounts_iv");
        return value.isEmpty() ? new JSONObject() : new JSONObject(value);
    }

    private void saveRecords(JSONObject records) throws Exception {
        config.saveSecret("chatgpt_accounts", "chatgpt_accounts_iv", records.toString());
    }

    private String activeId() { return config.prefsмяу.getString("chatgpt_account", ""); }

    private JSONObject active() throws Exception {
        return records().optJSONObject(activeId());
    }

    String accountLabel() {
        try {
            synchronized (LOCK) {
                JSONObject account = active();
                if (account == null) return "Аккаунт не подключён";
                return account.optString("email", "ChatGPT") +
                    (account.optString("access_token").isEmpty() ? " · требуется вход" : " · ChatGPT plan");
            }
        } catch (Exception e) { return "Не удалось прочитать данные входа"; }
    }

    String[] accountIds() throws Exception {
        synchronized (LOCK) {
            JSONObject all = records();
            ArrayList<String> ids = new ArrayList<>();
            all.keys().forEachRemaining(ids::add);
            return ids.toArray(new String[0]);
        }
    }

    String accountLabel(String id) throws Exception {
        synchronized (LOCK) {
            JSONObject account = records().getJSONObject(id);
            return account.optString("email", "ChatGPT") + " · " + id.substring(Math.max(0, id.length() - 6));
        }
    }

    void selectAccount(String id) {
        synchronized (LOCK) {
            config.prefsмяу.edit().putString("chatgpt_account", id).remove("chatgpt_model").remove("chatgpt_effort_catalog").apply();
        }
    }

    String currentAccountId() { return activeId(); }

    private static String random() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.encodeToString(bytes, URL64);
    }

    private String hostId() {
        synchronized (LOCK) {
            String value = config.prefsмяу.getString("chatgpt_host", "");
            if (value.isEmpty()) {
                value = "urn:uuid:" + UUID.randomUUID();
                config.prefsмяу.edit().putString("chatgpt_host", value).commit();
            }
            return value;
        }
    }

    void signIn(android.app.Activity activity, String accountId) {
        synchronized (LOCK) {
            if (signingIn) return;
            signingIn = true;
            signInStatus = "Подготовка входа…";
        }
        new Thread(() -> {
            try {
                signInBlocking(activity, accountId);
                signInStatus = "Вход выполнен. Можно проверить захват.";
            } catch (Exception e) {
                signInStatus = e instanceof IllegalStateException ? e.getMessage() :
                    "Ошибка входа: " + e.getClass().getSimpleName();
            } finally { signingIn = false; }
        }, "chatgpt-sign-in").start();
    }

    private void signInBlocking(android.app.Activity activity, String accountId) throws Exception {
        JSONObject previous;
        synchronized (LOCK) { previous = records().optJSONObject(accountId); }
        String client = previous == null ? "dynamic_agent_client" : accountId;
        String state = random(), nonce = random(), verifier = random();
        String challenge = Base64.encodeToString(MessageDigest.getInstance("SHA-256")
            .digest(verifier.getBytes(StandardCharsets.US_ASCII)), URL64);
        try (ServerSocket listener = new ServerSocket()) {
            listener.bind(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0));
            listener.setSoTimeout(600000);
            String redirect = "http://127.0.0.1:" + listener.getLocalPort() + "/auth/callback";
            Uri.Builder uri = Uri.parse(AUTH + "/api/accounts/authorize").buildUpon()
                .appendQueryParameter("client_id", client)
                .appendQueryParameter("ext_agent_host_id", hostId())
                .appendQueryParameter("response_type", "code")
                .appendQueryParameter("redirect_uri", redirect)
                .appendQueryParameter("scope", SCOPE)
                .appendQueryParameter("resource", API)
                .appendQueryParameter("state", state)
                .appendQueryParameter("nonce", nonce)
                .appendQueryParameter("code_challenge_method", "S256")
                .appendQueryParameter("code_challenge", challenge);
            if (previous == null) uri.appendQueryParameter("agent_name_hint", "Screen Lens");
            else if (!previous.optString("email").isEmpty()) uri.appendQueryParameter("login_hint", previous.optString("email"));
            Intent browser = new Intent(Intent.ACTION_VIEW, uri.build());
            signInStatus = "Ожидается подтверждение входа в браузере.";
            activity.runOnUiThread(() -> activity.startActivity(browser));

            long deadline = System.currentTimeMillis() + 600000;
            while (System.currentTimeMillis() < deadline) {
                listener.setSoTimeout((int)Math.max(1, deadline - System.currentTimeMillis()));
                try (Socket socket = listener.accept()) {
                    socket.setSoTimeout(5000);
                    BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.US_ASCII));
                    String line = reader.readLine();
                    if (line == null || !line.startsWith("GET ")) continue;
                    String[] parts = line.split(" ", 3);
                    if (parts.length != 3) continue;
                    Uri callback = Uri.parse(parts[1]);
                    if (!"/auth/callback".equals(callback.getPath()) || !state.equals(callback.getQueryParameter("state"))) {
                        reply(socket, "400 Bad Request", "Invalid callback.");
                        continue;
                    }
                    if (callback.getQueryParameter("error") != null) {
                        reply(socket, "200 OK", "Sign-in cancelled. Return to Screen Lens.");
                        throw new IllegalStateException("Вход отменён.");
                    }
                    String code = callback.getQueryParameter("code");
                    String issued = callback.getQueryParameter("client_id");
                    if (issued == null && previous != null) issued = client;
                    if (code == null || issued == null || !issued.startsWith("oaiapp_") ||
                        (previous != null && !client.equals(issued))) {
                        reply(socket, "400 Bad Request", "Incomplete registration.");
                        throw new IllegalStateException("OpenAI не вернул регистрацию приложения.");
                    }
                    reply(socket, "200 OK", "Код получен. Вернитесь в Screen Lens сейчас, чтобы завершить вход.");
                    socket.close();
                    listener.close();
                    final String clientId = issued;
                    String request = form("grant_type", "authorization_code", "client_id", clientId,
                        "code", code, "code_verifier", verifier, "redirect_uri", redirect, "resource", API);
                    JSONObject tokens = signInNetwork.run("Подключение к OpenAI",
                        () -> token(request), message -> signInStatus = message);
                    JSONObject identity = signInNetwork.run("Проверка аккаунта",
                        () -> verifyIdToken(tokens.getString("id_token"), clientId, nonce),
                        message -> signInStatus = message);
                    if (previous != null && !previous.getString("subject").equals(identity.getString("sub")))
                        throw new IllegalStateException("Для другого аккаунта требуется отдельное подключение.");
                    JSONObject record = saveTokenFields(new JSONObject(), tokens)
                        .put("client_id", issued).put("issuer", AUTH)
                        .put("subject", identity.getString("sub")).put("email", identity.optString("email", "ChatGPT"));
                    synchronized (LOCK) {
                        JSONObject all = records();
                        all.put(issued, record);
                        saveRecords(all);
                        selectAccount(issued);
                    }
                    if (!hasPlan(record)) throw new IllegalStateException("Вход выполнен, но доступ к плану ChatGPT не разрешён.");
                    return;
                }
            }
            throw new IllegalStateException("Время входа истекло.");
        }
    }

    private static void reply(Socket socket, String status, String message) throws IOException {
        byte[] body = ("<!doctype html><meta charset=utf-8><meta name=viewport content='width=device-width,initial-scale=1'><title>Screen Lens</title><h2>Screen Lens</h2><p>" +
            message + "</p>").getBytes(StandardCharsets.UTF_8);
        OutputStream out = socket.getOutputStream();
        out.write(("HTTP/1.1 " + status + "\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: " +
            body.length + "\r\nCache-Control: no-store\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    private static String form(String... entries) throws Exception {
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < entries.length; i += 2) {
            if (i > 0) result.append('&');
            result.append(URLEncoder.encode(entries[i], "UTF-8")).append('=')
                .append(URLEncoder.encode(entries[i + 1], "UTF-8"));
        }
        return result.toString();
    }

    private static HttpsURLConnection connect(String url) throws Exception {
        HttpsURLConnection connection = (HttpsURLConnection)new URL(url).openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(90000);
        return connection;
    }

    private static void body(HttpsURLConnection connection, String contentType, String value) throws Exception {
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", contentType);
        connection.setDoOutput(true);
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        connection.setFixedLengthStreamingMode(bytes.length);
        try (OutputStream output = connection.getOutputStream()) { output.write(bytes); }
    }

    private static JSONObject readJson(HttpsURLConnection connection) throws Exception {
        try (InputStream in = connection.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) != -1) {
                out.write(buffer, 0, count);
                if (out.size() > 2_000_000) throw new IOException("Oversized response");
            }
            return new JSONObject(out.toString("UTF-8"));
        }
    }

    private static JSONObject token(String encoded) throws Exception {
        HttpsURLConnection c = connect(TOKEN);
        try {
            body(c, "application/x-www-form-urlencoded", encoded);
            int status = c.getResponseCode();
            if (status != 200) throw new IllegalStateException("Вход ChatGPT: HTTP " + status + ". Требуется повторная авторизация.");
            return readJson(c);
        } finally { c.disconnect(); }
    }

    private static JSONObject verifyIdToken(String jwt, String client, String nonce) throws Exception {
        String[] parts = jwt.split("\\.");
        if (parts.length != 3) throw new IllegalStateException("Некорректный ID-токен.");
        JSONObject header = new JSONObject(new String(Base64.decode(parts[0], URL64), StandardCharsets.UTF_8));
        if (!"RS256".equals(header.optString("alg"))) throw new IllegalStateException("Неподдерживаемая подпись ID-токена.");
        HttpsURLConnection c = connect(AUTH + "/.well-known/jwks.json");
        JSONObject jwks;
        try { jwks = readJson(c); } finally { c.disconnect(); }
        JSONArray keys = jwks.getJSONArray("keys");
        boolean verified = false;
        for (int i = 0; i < keys.length(); i++) {
            JSONObject key = keys.getJSONObject(i);
            if (!header.getString("kid").equals(key.optString("kid")) || !"RSA".equals(key.optString("kty"))) continue;
            BigInteger modulus = new BigInteger(1, Base64.decode(key.getString("n"), URL64));
            BigInteger exponent = new BigInteger(1, Base64.decode(key.getString("e"), URL64));
            Signature signature = Signature.getInstance("SHA256withRSA");
            signature.initVerify(KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent)));
            signature.update((parts[0] + "." + parts[1]).getBytes(StandardCharsets.US_ASCII));
            verified = signature.verify(Base64.decode(parts[2], URL64));
            break;
        }
        JSONObject claims = new JSONObject(new String(Base64.decode(parts[1], URL64), StandardCharsets.UTF_8));
        boolean audience = client.equals(claims.optString("aud"));
        JSONArray audiences = claims.optJSONArray("aud");
        if (audiences != null) {
            for (int i = 0; i < audiences.length(); i++) audience |= client.equals(audiences.optString(i));
            if (audiences.length() > 1) audience &= client.equals(claims.optString("azp"));
        }
        if (!verified || !AUTH.equals(claims.optString("iss")) || !audience ||
            claims.optLong("exp") <= System.currentTimeMillis() / 1000 || !nonce.equals(claims.optString("nonce")) ||
            claims.optString("sub").isEmpty()) throw new IllegalStateException("Не удалось проверить ID-токен OpenAI.");
        return claims;
    }

    private static boolean hasPlan(JSONObject record) {
        return Arrays.asList(record.optString("scope").split("\\s+")).contains(GRANT);
    }

    private static JSONObject saveTokenFields(JSONObject record, JSONObject tokens) throws Exception {
        record.put("access_token", tokens.getString("access_token"));
        record.put("refresh_token", tokens.getString("refresh_token"));
        record.put("expires_at", System.currentTimeMillis() + tokens.getLong("expires_in") * 1000);
        if (tokens.has("scope")) record.put("scope", tokens.getString("scope"));
        if (tokens.has("id_token")) record.put("id_token", tokens.getString("id_token"));
        return record;
    }

    private String accessToken() throws Exception {
        synchronized (LOCK) {
            String id = activeId();
            JSONObject all = records();
            JSONObject account = all.optJSONObject(id);
            if (account == null || account.optString("access_token").isEmpty() || !hasPlan(account))
                throw new IllegalStateException("Требуется подключение плана ChatGPT в настройках.");
            if (account.getLong("expires_at") < System.currentTimeMillis() + 60000) {
                JSONObject tokens = token(form("grant_type", "refresh_token", "client_id", id,
                    "refresh_token", account.getString("refresh_token"), "resource", API));
                saveTokenFields(account, tokens);
                all.put(id, account);
                saveRecords(all);
                if (!hasPlan(account)) throw new IllegalStateException("Требуется повторное разрешение доступа к плану ChatGPT.");
            }
            return account.getString("access_token");
        }
    }

    String signOut() {
        synchronized (LOCK) {
            try {
                String id = activeId();
                JSONObject all = records();
                JSONObject account = all.optJSONObject(id);
                if (account == null) return "Аккаунт не подключён.";
                boolean revoked = account.optString("refresh_token").isEmpty();
                if (!revoked) {
                    try {
                        HttpsURLConnection discovery = connect(AUTH + "/.well-known/openid-configuration");
                        String endpoint;
                        try { endpoint = readJson(discovery).getString("revocation_endpoint"); }
                        finally { discovery.disconnect(); }
                        if (!endpoint.startsWith(AUTH + "/")) throw new IOException("Invalid revocation endpoint");
                        HttpsURLConnection revoke = connect(endpoint);
                        try {
                            body(revoke, "application/x-www-form-urlencoded", form("token", account.getString("refresh_token"),
                                "token_type_hint", "refresh_token", "client_id", id));
                            revoked = revoke.getResponseCode() == 200;
                        } finally { revoke.disconnect(); }
                    } catch (Exception ignored) {}
                }
                account.remove("access_token"); account.remove("refresh_token"); account.remove("id_token");
                account.remove("scope"); account.remove("expires_at");
                all.put(id, account);
                saveRecords(all);
                signInStatus = "";
                return revoked ? "Выход выполнен." : "Локальный выход выполнен. Отзыв доступа можно проверить в настройках ChatGPT.";
            } catch (Exception e) { return "Не удалось выполнить выход."; }
        }
    }
    String[][] models() throws Exception {
        HttpsURLConnection c = connect(API + "/models");
        try {
            c.setRequestProperty("Authorization", "Bearer " + accessToken());
            int status = c.getResponseCode();
            if (status != 200) throw new IllegalStateException("Список моделей: HTTP " + status);
            JSONArray models = readJson(c).getJSONArray("models");
            ArrayList<String[]> results = new ArrayList<>();
            JSONObject effortCatalog = new JSONObject();
            for (int i = 0; i < models.length(); i++) {
                JSONObject model = models.getJSONObject(i);
                if ("list".equals(model.optString("visibility"))) {
                    String slug = model.getString("slug");
                    results.add(new String[]{slug, model.optString("display_name", slug)});
                    JSONArray levels = model.optJSONArray("supported_reasoning_levels");
                    if (levels == null) levels = model.optJSONArray("supported_reasoning_efforts");
                    if (levels != null) {
                        JSONArray valid = new JSONArray();
                        for (int j = 0; j < levels.length(); j++) {
                            JSONObject level = levels.optJSONObject(j);
                            String value = level == null ? levels.optString(j) : level.optString("effort");
                            if (KNOWN_EFFORTS.contains(value)) valid.put(value);
                        }
                        effortCatalog.put(slug, valid);
                    }
                }
            }
            if (results.isEmpty()) throw new IllegalStateException("Нет доступных моделей ChatGPT.");
            config.prefsмяу.edit().putString("chatgpt_effort_catalog", effortCatalog.toString()).apply();
            return results.toArray(new String[0][]);
        } finally { c.disconnect(); }
    }

    private static final List<String> KNOWN_EFFORTS =
        Arrays.asList("none", "minimal", "low", "medium", "high", "xhigh", "max");

    List<String> availableEfforts(String model) {
        // Prefer the authenticated account's model catalogue when it reports supported levels.
        try {
            JSONArray catalog = new JSONObject(config.prefsмяу.getString("chatgpt_effort_catalog", "{}")).optJSONArray(model);
            if (catalog != null) {
                List<String> levels = new ArrayList<>();
                for (String value : KNOWN_EFFORTS) {
                    for (int i = 0; i < catalog.length(); i++) {
                        if (value.equals(catalog.optString(i))) { levels.add(value); break; }
                    }
                }
                return levels;
            }
        } catch (JSONException ignored) {}
        // Documented Responses API support for the models available in Screen Lens.
        switch (model) {
            case "gpt-6.3-astra":
            case "gpt-6.2-astra":
            case "gpt-6.2-sol":
            case "gpt-6.1-sol":
            case "gpt-6-astra":
                return Arrays.asList("low", "medium", "high", "xhigh", "max");
            case "gpt-6.1-terra":
            case "gpt-6-sol":
            case "gpt-6-luna":
            case "gpt-5.6-luna":
            case "gpt-5.6-terra":
                return Arrays.asList("none", "low", "medium", "high", "xhigh", "max");
            default:
                return Collections.emptyList();
        }
    }

    String effort(String model) {
        String value = config.prefsмяу.getString("chatgpt_effort:" + model, "");
        return availableEfforts(model).contains(value) ? value : "";
    }

    void setEffort(String model, String effort) {
        if (effort.isEmpty() || availableEfforts(model).contains(effort))
            config.prefsмяу.edit().putString("chatgpt_effort:" + model, effort).apply();
    }

    static String effortLabel(String value) {
        switch (value) {
            case "none": return "Без рассуждений · none";
            case "minimal": return "Минимальная · minimal";
            case "low": return "Низкая · low";
            case "medium": return "Средняя · medium";
            case "high": return "Высокая · high";
            case "xhigh": return "Очень высокая · xhigh";
            case "max": return "Максимальная · max";
            default: return "Автоматически";
        }
    }

    private void recordReasoning(JSONObject event, String requestedModel, String requestedEffort) {
        JSONObject response = event.optJSONObject("response");
        JSONObject reasoning = response == null ? null : response.optJSONObject("reasoning");
        String observed = reasoning == null ? "" : reasoning.optString("effort", "");
        String mode = reasoning == null ? "" : reasoning.optString("mode", "");
        if ("null".equals(observed)) observed = "";
        if ("null".equals(mode)) mode = "";
        String label = observed.isEmpty()
            ? (requestedEffort.isEmpty() ? "авто, сервер не указал уровень" : requestedEffort + " (отправлено)")
            : observed + (mode.isEmpty() ? "" : " · " + mode);
        config.prefsмяу.edit().putString("chatgpt_last_reasoning",
            requestedModel + " · " + label).apply();
    }
    String analyze(byte[] jpeg) throws Exception {
        String model = config.prefsмяу.getString("chatgpt_model", "");
        if (model.isEmpty()) {
            model = models()[0][0];
            config.prefsмяу.edit().putString("chatgpt_model", model).apply();
        }
        String token = accessToken();
        JSONArray content = new JSONArray()
            .put(new JSONObject().put("type", "input_text").put("text", config.prompt()))
            .put(new JSONObject().put("type", "input_image").put("image_url",
                "data:image/jpeg;base64," + Base64.encodeToString(jpeg, Base64.NO_WRAP)));
        JSONObject payload = new JSONObject().put("model", model).put("store", false).put("stream", true)
            .put("input", new JSONArray().put(new JSONObject().put("role", "user").put("content", content)));
        String requestedEffort = effort(model);
        if (!requestedEffort.isEmpty()) payload.put("reasoning", new JSONObject().put("effort", requestedEffort));
        HttpsURLConnection c = connect(API + "/responses");
        try {
            c.setRequestProperty("Authorization", "Bearer " + token);
            c.setRequestProperty("Accept", "text/event-stream");
            body(c, "application/json; charset=utf-8", payload.toString());
            int status = c.getResponseCode();
            if (status != 200) throw new IllegalStateException("ChatGPT: HTTP " + status +
                (status == 429 ? " — достигнут лимит." : status == 401 ? " — требуется повторный вход." : " — требуется проверка модели и доступа."));
            StringBuilder result = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) continue;
                    String data = line.substring(5).trim();
                    if (data.isEmpty() || "[DONE]".equals(data)) continue;
                    JSONObject event = new JSONObject(data);
                    switch (event.optString("type")) {
                        case "response.output_text.delta": result.append(event.optString("delta")); break;
                        case "response.completed":
                            if (result.toString().trim().isEmpty()) throw new IllegalStateException("ChatGPT не вернул текст.");
                            recordReasoning(event, model, requestedEffort);
                            return result.toString().trim();
                        case "response.failed":
                        case "response.incomplete":
                        case "error": throw new IllegalStateException("ChatGPT не завершил ответ.");
                    }
                    if (result.length() > 100000) throw new IllegalStateException("Ответ слишком большой.");
                }
            }
            throw new IllegalStateException("Соединение с ChatGPT прервано.");
        } finally { c.disconnect(); }
    }
}
