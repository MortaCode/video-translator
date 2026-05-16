package com.translate.translate;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Random;

/**
 * Baidu Translate API client.
 * When not configured, returns "[译]原作" as a fallback.
 */
@Service
public class BaiduTranslator {

    private static final Logger log = LoggerFactory.getLogger(BaiduTranslator.class);
    private static final String API_URL = "https://fanyi-api.baidu.com/api/trans/vip/translate";
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final String appId;
    private final String secretKey;
    private final TranslationCache cache = new TranslationCache(1000);
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final boolean enabled;

    public BaiduTranslator(
            @Value("${baidu.translate.app-id:}") String appId,
            @Value("${baidu.translate.secret-key:}") String secretKey) {
        this.appId = appId;
        this.secretKey = secretKey;
        this.enabled = appId != null && !appId.isBlank() && secretKey != null && !secretKey.isBlank();
        if (!enabled) {
            log.warn("Baidu Translate not configured. Will display [译]前缀. "
                    + "Set BAIDU_APP_ID and BAIDU_SECRET_KEY to enable translation.");
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * Translate text to Chinese. Falls back to "[译]原文" if API is not configured.
     */
    public String translate(String text, String fromLang) {
        if (text == null || text.isBlank()) {
            return text;
        }

        if (cache.contains(text)) {
            return cache.get(text);
        }

        if (!enabled) {
            String fallback = "[译]" + text;
            cache.put(text, fallback);
            return fallback;
        }

        try {
            String result = callBaiduApi(text, fromLang);
            cache.put(text, result);
            return result;
        } catch (Exception e) {
            log.error("Translation failed for: {}", text, e);
            String fallback = "[译]" + text;
            cache.put(text, fallback);
            return fallback;
        }
    }

    private String callBaiduApi(String text, String fromLang) throws Exception {
        String salt = String.valueOf(new Random().nextInt(100000));
        String sign = md5(appId + text + salt + secretKey);

        String body = "q=" + URLEncoder.encode(text, StandardCharsets.UTF_8)
                + "&from=" + fromLang
                + "&to=zh"
                + "&appid=" + appId
                + "&salt=" + salt
                + "&sign=" + sign;

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            log.error("Baidu API returned status {}: {}", response.statusCode(), response.body());
            throw new RuntimeException("Baidu API error: " + response.statusCode());
        }

        JsonNode root = MAPPER.readTree(response.body());
        String errorCode = root.has("error_code") ? root.get("error_code").asText() : null;
        if (errorCode != null && !"0".equals(errorCode) && !"52000".equals(errorCode)) {
            log.error("Baidu API error code {}: {}", errorCode, root.path("error_msg").asText(""));
            throw new RuntimeException("Baidu API error: " + errorCode);
        }

        StringBuilder result = new StringBuilder();
        for (JsonNode item : root.path("trans_result")) {
            if (result.length() > 0) result.append(" ");
            result.append(item.path("dst").asText());
        }
        return result.toString();
    }

    private static String md5(String input) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : digest) {
            sb.append(String.format("%02x", b & 0xff));
        }
        return sb.toString();
    }
}
