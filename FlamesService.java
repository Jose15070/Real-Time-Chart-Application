package com.flames.service;

import com.flames.bot.BotService;
import com.flames.model.ChatMessage;
import com.flames.model.User;
import com.flames.storage.DataStore;
import com.flames.storage.SimpleJson;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

public class FlamesService {
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9]{3,20}$");
    private static final Pattern PASSWORD_PATTERN = Pattern.compile("^[A-Za-z0-9]{4,30}$");
    private static final List<String> THEMES = List.of(
            "friend", "lover", "affair", "marriage", "enemy", "sister"
    );

    private final DataStore dataStore;
    private final BotService botService;
    private final Map<String, String> sessions = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();

    public FlamesService(DataStore dataStore, BotService botService) {
        this.dataStore = dataStore;
        this.botService = botService;
    }

    public String register(String username, String password) throws IOException {
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            return error("Username must be 3-20 letters or numbers.");
        }
        if (!PASSWORD_PATTERN.matcher(password).matches()) {
            return error("Password must use only letters and numbers (4-30 chars).");
        }
        if (findByUsername(username).isPresent()) {
            return error("Username already taken.");
        }

        User user = new User(generateUserId(), username, hashPassword(password), "friend");
        dataStore.addUser(user);
        return loginSuccess(user);
    }

    public String login(String username, String password) {
        Optional<User> user = findByUsername(username);
        if (user.isEmpty() || !user.get().getPasswordHash().equals(hashPassword(password))) {
            return error("Invalid username or password.");
        }
        return loginSuccess(user.get());
    }

    public Optional<User> userFromToken(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        String userId = sessions.get(token);
        if (userId == null) {
            return Optional.empty();
        }
        return findById(userId);
    }

    public String updateProfile(User current, String username, String password, String theme, String profilePicture)
            throws IOException {
        if (username != null && !username.isBlank() && !username.equals(current.getUsername())) {
            if (!USERNAME_PATTERN.matcher(username).matches()) {
                return error("Username must be 3-20 letters or numbers.");
            }
            if (findByUsername(username).filter(user -> !user.getUserId().equals(current.getUserId())).isPresent()) {
                return error("Username already taken.");
            }
            current.setUsername(username);
        }

        if (password != null && !password.isBlank()) {
            if (!PASSWORD_PATTERN.matcher(password).matches()) {
                return error("Password must use only letters and numbers.");
            }
            current.setPasswordHash(hashPassword(password));
        }

        if (theme != null && !theme.isBlank()) {
            if (!THEMES.contains(theme)) {
                return error("Invalid theme.");
            }
            current.setDefaultTheme(theme);
        }

        if (profilePicture != null) {
            current.setProfilePicture(profilePicture);
        }

        dataStore.updateUser(current);
        return ok("Profile updated.", current);
    }

    public Optional<User> findUserById(String userId) {
        return findById(userId);
    }

    public String allUsers(User current) {
        StringBuilder json = new StringBuilder("[");
        boolean first = true;
        for (User u : dataStore.getUsers()) {
            if (u.getUserId().equals(current.getUserId())) continue;
            if (!first) json.append(',');
            first = false;
            json.append(SimpleJson.userPublic(u));
        }
        return json.append(']').toString();
    }

    public String conversations(User current) {
        Map<String, ConversationSummary> summaries = new LinkedHashMap<>();

        for (ChatMessage message : dataStore.getMessages()) {
            if (!message.getSenderId().equals(current.getUserId())
                    && !message.getReceiverId().equals(current.getUserId())) {
                continue;
            }

            String otherId = message.getSenderId().equals(current.getUserId())
                    ? message.getReceiverId()
                    : message.getSenderId();

            ConversationSummary summary = summaries.computeIfAbsent(otherId, ConversationSummary::new);
            if (message.getTimestamp() >= summary.lastTimestamp) {
                summary.lastTimestamp = message.getTimestamp();
                summary.lastMessage = message.getType().equals("text")
                        ? message.getContent()
                        : message.getType().toUpperCase();
            }
        }

        List<ConversationSummary> sorted = new ArrayList<>(summaries.values());
        sorted.sort(Comparator.comparingLong(summary -> -summary.lastTimestamp));

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < sorted.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            ConversationSummary summary = sorted.get(i);
            Optional<User> other = findById(summary.otherUserId);
            json.append("{")
                    .append("\"userId\":").append(SimpleJson.quote(summary.otherUserId)).append(',')
                    .append("\"username\":").append(SimpleJson.quote(other.map(User::getUsername).orElse("Unknown"))).append(',')
                    .append("\"profilePicture\":").append(SimpleJson.quote(other.map(User::getProfilePicture).orElse(""))).append(',')
                    .append("\"lastMessage\":").append(SimpleJson.quote(summary.lastMessage)).append(',')
                    .append("\"lastTimestamp\":").append(summary.lastTimestamp)
                    .append('}');
        }
        return json.append(']').toString();
    }

    public String messagesBetween(User current, String otherUserId) {
        if (findById(otherUserId).isEmpty()) {
            return error("User not found.");
        }

        List<ChatMessage> filtered = dataStore.getMessages().stream()
                .filter(message -> isConversation(message, current.getUserId(), otherUserId))
                .sorted(Comparator.comparingLong(ChatMessage::getTimestamp))
                .toList();

        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < filtered.size(); i++) {
            if (i > 0) {
                json.append(',');
            }
            json.append(SimpleJson.messageObject(filtered.get(i)));
        }
        return json.append(']').toString();
    }

    public String sendMessage(User current, String receiverId, String content, String type, String theme)
            throws IOException {
        if (findById(receiverId).isEmpty()) {
            return error("Receiver not found.");
        }
        if (current.getUserId().equals(receiverId)) {
            return error("You cannot chat with yourself.");
        }
        if (content == null || content.isBlank()) {
            return error("Message cannot be empty.");
        }
        if (!List.of("text", "image", "gif", "sticker").contains(type)) {
            return error("Invalid message type.");
        }
        if (theme == null || theme.isBlank()) {
            theme = current.getDefaultTheme();
        }
        if (!THEMES.contains(theme)) {
            return error("Invalid theme.");
        }

        ChatMessage message = new ChatMessage(
                UUID.randomUUID().toString(),
                current.getUserId(),
                receiverId,
                content.trim(),
                type,
                theme
        );
        dataStore.addMessage(message);

        // If the receiver is a bot, trigger an async reply
        findById(receiverId).ifPresent(receiver -> {
            if (receiver.isBot()) {
                botService.scheduleReply(receiver, current.getUserId(), content.trim());
            }
        });

        return "{\"success\":true,\"message\":" + SimpleJson.messageObject(message) + "}";
    }

    public String mediaCatalog() {
        return "{"
                + "\"gifs\":["
                + gif("Happy", "https://media.giphy.com/media/ICOgHjp6s8c1G/giphy.gif")
                + "," + gif("Love", "https://media.giphy.com/media/l0MYt5jPR6QX5pnqM/giphy.gif")
                + "," + gif("Laugh", "https://media.giphy.com/media/3o7aCTPPm4OHfRLSH6/giphy.gif")
                + "," + gif("Cool", "https://media.giphy.com/media/13CoXDiaCcCoyk/giphy.gif")
                + "],"
                + "\"stickers\":["
                + sticker("🔥", "fire")
                + "," + sticker("💜", "heart")
                + "," + sticker("😂", "laugh")
                + "," + sticker("😍", "love")
                + "," + sticker("👋", "wave")
                + "," + sticker("🎉", "party")
                + "," + sticker("😎", "cool")
                + "," + sticker("🥰", "cute")
                + "]"
                + "}";
    }

    private static String gif(String label, String url) {
        return "{\"label\":" + SimpleJson.quote(label) + ",\"url\":" + SimpleJson.quote(url) + "}";
    }

    private static String sticker(String emoji, String name) {
        return "{\"emoji\":" + SimpleJson.quote(emoji) + ",\"name\":" + SimpleJson.quote(name) + "}";
    }

    private boolean isConversation(ChatMessage message, String userA, String userB) {
        return (message.getSenderId().equals(userA) && message.getReceiverId().equals(userB))
                || (message.getSenderId().equals(userB) && message.getReceiverId().equals(userA));
    }

    private Optional<User> findByUsername(String username) {
        return dataStore.getUsers().stream()
                .filter(user -> user.getUsername().equalsIgnoreCase(username))
                .findFirst();
    }

    private Optional<User> findById(String userId) {
        return dataStore.getUsers().stream()
                .filter(user -> user.getUserId().equalsIgnoreCase(userId))
                .findFirst();
    }

    private String generateUserId() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder id = new StringBuilder("FLM-");
        for (int i = 0; i < 6; i++) {
            id.append(chars.charAt(random.nextInt(chars.length())));
        }
        if (findById(id.toString()).isPresent()) {
            return generateUserId();
        }
        return id.toString();
    }

    private String loginSuccess(User user) {
        String token = UUID.randomUUID().toString();
        sessions.put(token, user.getUserId());
        return "{\"success\":true,\"token\":" + SimpleJson.quote(token) + ",\"user\":" + SimpleJson.userPublic(user) + "}";
    }

    private String ok(String message, User user) {
        return "{\"success\":true,\"message\":" + SimpleJson.quote(message) + ",\"user\":" + SimpleJson.userPublic(user) + "}";
    }

    private String error(String message) {
        return "{\"success\":false,\"message\":" + SimpleJson.quote(message) + "}";
    }

    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static class ConversationSummary {
        private final String otherUserId;
        private long lastTimestamp;
        private String lastMessage = "";

        ConversationSummary(String otherUserId) {
            this.otherUserId = otherUserId;
        }
    }
}
