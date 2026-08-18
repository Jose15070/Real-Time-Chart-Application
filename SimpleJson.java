package com.flames.storage;

import com.flames.model.ChatMessage;
import com.flames.model.User;

import java.util.ArrayList;
import java.util.List;

public final class SimpleJson {
    private SimpleJson() {
    }

    public static String users(List<User> users) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < users.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(userObject(users.get(i), true));
        }
        return json.append(']').toString();
    }

    public static String messages(List<ChatMessage> messages) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < messages.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(messageObject(messages.get(i)));
        }
        return json.append(']').toString();
    }

    public static String userPublic(User user) {
        return userObject(user, false);
    }

    public static String userObject(User user, boolean includeSensitive) {
        StringBuilder json = new StringBuilder("{");
        json.append("\"userId\":").append(quote(user.getUserId())).append(',');
        json.append("\"username\":").append(quote(user.getUsername())).append(',');
        json.append("\"profilePicture\":").append(quote(user.getProfilePicture())).append(',');
        json.append("\"defaultTheme\":").append(quote(user.getDefaultTheme())).append(',');
        json.append("\"isBot\":").append(user.isBot()).append(',');
        json.append("\"createdAt\":").append(user.getCreatedAt());
        if (includeSensitive) {
            json.append(",\"passwordHash\":").append(quote(user.getPasswordHash()));
        }
        return json.append('}').toString();
    }

    public static String messageObject(ChatMessage message) {
        return "{"
                + "\"id\":" + quote(message.getId()) + ","
                + "\"senderId\":" + quote(message.getSenderId()) + ","
                + "\"receiverId\":" + quote(message.getReceiverId()) + ","
                + "\"content\":" + quote(message.getContent()) + ","
                + "\"type\":" + quote(message.getType()) + ","
                + "\"theme\":" + quote(message.getTheme()) + ","
                + "\"timestamp\":" + message.getTimestamp()
                + "}";
    }

    public static List<User> parseUsers(String json) {
        List<User> users = new ArrayList<>();
        if (json == null || json.isBlank() || "[]".equals(json.trim())) {
            return users;
        }

        for (String object : splitObjects(json)) {
            User user = new User();
            user.setUserId(extract(object, "userId"));
            user.setUsername(extract(object, "username"));
            user.setPasswordHash(extract(object, "passwordHash"));
            user.setProfilePicture(extract(object, "profilePicture"));
            user.setDefaultTheme(extract(object, "defaultTheme"));
            user.setCreatedAt(parseLong(extract(object, "createdAt")));
            user.setBot("true".equals(extract(object, "isBot")));
            users.add(user);
        }

        return users;
    }

    public static List<ChatMessage> parseMessages(String json) {
        List<ChatMessage> messages = new ArrayList<>();
        if (json == null || json.isBlank() || "[]".equals(json.trim())) {
            return messages;
        }

        for (String object : splitObjects(json)) {
            ChatMessage message = new ChatMessage();
            message.setId(extract(object, "id"));
            message.setSenderId(extract(object, "senderId"));
            message.setReceiverId(extract(object, "receiverId"));
            message.setContent(extract(object, "content"));
            message.setType(extract(object, "type"));
            message.setTheme(extract(object, "theme"));
            message.setTimestamp(parseLong(extract(object, "timestamp")));
            messages.add(message);
        }

        return messages;
    }

    public static String quote(String value) {
        if (value == null) {
            return "\"\"";
        }

        return "\"" + value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t")
                + "\"";
    }

    private static List<String> splitObjects(String json) {
        List<String> objects = new ArrayList<>();
        int depth = 0;
        int start = -1;

        for (int i = 0; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (ch == '{') {
                if (depth == 0) {
                    start = i;
                }
                depth++;
            } else if (ch == '}') {
                depth--;
                if (depth == 0 && start >= 0) {
                    objects.add(json.substring(start, i + 1));
                    start = -1;
                }
            }
        }

        return objects;
    }

    private static String extract(String object, String key) {
        String marker = "\"" + key + "\":";
        int index = object.indexOf(marker);
        if (index < 0) {
            return "";
        }

        index += marker.length();
        if (index >= object.length()) {
            return "";
        }

        char first = object.charAt(index);
        if (first == '"') {
            StringBuilder value = new StringBuilder();
            index++;
            while (index < object.length()) {
                char ch = object.charAt(index);
                if (ch == '\\' && index + 1 < object.length()) {
                    char next = object.charAt(index + 1);
                    if (next == 'n') {
                        value.append('\n');
                    } else if (next == 'r') {
                        value.append('\r');
                    } else if (next == 't') {
                        value.append('\t');
                    } else {
                        value.append(next);
                    }
                    index += 2;
                    continue;
                }
                if (ch == '"') {
                    break;
                }
                value.append(ch);
                index++;
            }
            return value.toString();
        }

        int end = index;
        while (end < object.length() && object.charAt(end) != ',' && object.charAt(end) != '}') {
            end++;
        }
        return object.substring(index, end).trim();
    }

    private static long parseLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return 0L;
        }
    }
}
