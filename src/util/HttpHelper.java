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
