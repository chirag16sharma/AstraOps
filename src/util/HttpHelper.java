package util;

import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class HttpHelper {
    private HttpHelper() { }
    public static Map<String,String> parseForm(String text) {
        Map<String,String> out = new HashMap<>(); if (text == null || text.isEmpty()) return out;
        for (String pair : text.split("&")) { String[] kv = pair.split("=", 2); out.put(decode(kv[0]), kv.length > 1 ? decode(kv[1]) : ""); }
        return out;
    }
    public static Map<String,String> parseRequest(HttpExchange ex) throws IOException {
        String body = readBody(ex);
        String type = ex.getRequestHeaders().getFirst("Content-Type");
        if (type != null && type.toLowerCase(Locale.ROOT).contains("application/json")) return parseJsonObject(body);
        return parseForm(body);
    }
    private static Map<String,String> parseJsonObject(String body) {
        Map<String,String> values = new HashMap<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("\\\"([^\\\"]+)\\\"\\s*:\\s*(?:\\\"((?:\\\\.|[^\\\"])*)\\\"|([^,}\\s]+))").matcher(body);
        while (matcher.find()) {
            String value = matcher.group(2) != null ? matcher.group(2).replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "`n").replace("\\r", "`r").replace("\\t", "`t") : matcher.group(3);
            values.put(matcher.group(1), value);
        }
        return values;
    }
    private static String decode(String s) { try { return URLDecoder.decode(s, "UTF-8"); } catch (UnsupportedEncodingException e) { return s; } }
    public static Map<String,String> query(String raw) { return parseForm(raw); }
    public static String readBody(HttpExchange ex) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream(); byte[] buf = new byte[4096]; int n;
        while ((n = ex.getRequestBody().read(buf)) != -1) out.write(buf, 0, n);
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
    public static void send(HttpExchange ex, int status, String body, String contentType) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8); ex.getResponseHeaders().set("Content-Type", contentType);
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff"); ex.sendResponseHeaders(status, bytes.length);
        ex.getResponseBody().write(bytes);
    }
    public static void json(HttpExchange ex, int status, String body) throws IOException { send(ex, status, body, "application/json; charset=UTF-8"); }
}

