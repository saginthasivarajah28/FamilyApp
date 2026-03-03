package com.example.family_wallet.utils;

import android.util.Log;
import java.util.HashMap;
import java.util.Map;

public class SimpleJsonUtil {
    private static final String TAG = "SimpleJsonUtil";

    // Convert Map to JSON string
    public static String mapToJson(Map<String, String> map) {
        if (map == null || map.isEmpty()) {
            return "{}";
        }

        StringBuilder sb = new StringBuilder("{");
        boolean first = true;

        for (Map.Entry<String, String> entry : map.entrySet()) {
            if (!first) {
                sb.append(",");
            }
            first = false;

            sb.append("\"")
                    .append(escapeJson(entry.getKey()))
                    .append("\":\"")
                    .append(escapeJson(entry.getValue()))
                    .append("\"");
        }

        sb.append("}");
        return sb.toString();
    }

    // Convert JSON string to Map
    public static Map<String, String> jsonToMap(String json) {
        Map<String, String> map = new HashMap<>();

        if (json == null || json.trim().isEmpty() || json.equals("{}")) {
            return map;
        }

        try {
            // Remove outer braces
            json = json.trim();
            if (json.startsWith("{") && json.endsWith("}")) {
                json = json.substring(1, json.length() - 1).trim();
            }

            if (json.isEmpty()) {
                return map;
            }

            String[] pairs = json.split(",");
            for (String pair : pairs) {
                String[] kv = pair.split(":", 2);
                if (kv.length == 2) {
                    String key = unescapeJson(kv[0].trim().replaceAll("^\"|\"$", ""));
                    String value = unescapeJson(kv[1].trim().replaceAll("^\"|\"$", ""));
                    map.put(key, value);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing JSON: " + e.getMessage());
        }

        return map;
    }

    // Escape special JSON characters
    private static String escapeJson(String str) {
        if (str == null) return "";

        return str.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    // Unescape JSON characters
    private static String unescapeJson(String str) {
        if (str == null) return "";

        return str.replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n")
                .replace("\\r", "\r")
                .replace("\\t", "\t");
    }
}