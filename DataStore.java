package com.flames.storage;

import com.flames.model.ChatMessage;
import com.flames.model.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class DataStore {
    private static final Path DATA_DIR = Path.of("data");
    private static final Path USERS_FILE = DATA_DIR.resolve("users.json");
    private static final Path MESSAGES_FILE = DATA_DIR.resolve("messages.json");

    // Fixed admin user ID so it is stable across restarts
    static final String ADMIN_USER_ID = "FLM-ADMIN";
    static final String ADMIN_USERNAME = "FLAMES";

    private final List<User> users = new CopyOnWriteArrayList<>();
    private final List<ChatMessage> messages = new CopyOnWriteArrayList<>();

    public DataStore() throws IOException {
        Files.createDirectories(DATA_DIR);
        loadUsers();
        loadMessages();
        seedAdminUser();
    }

    /** Ensures the FLAMES admin account always exists. */
    private void seedAdminUser() throws IOException {
        boolean exists = users.stream()
                .anyMatch(u -> ADMIN_USER_ID.equals(u.getUserId()));
        if (!exists) {
            User admin = new User(
                    ADMIN_USER_ID,
                    ADMIN_USERNAME,
                    hashPassword("flames2024"),
                    "friend"
            );
            // Give admin the FLAMES purple gradient as a data-URI avatar placeholder
            admin.setProfilePicture("");
            users.add(admin);
            saveUsers();
            System.out.println("  [FLAMES] Admin account created → ID: " + ADMIN_USER_ID);
        }
    }

    private static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public List<User> getUsers() {
        return users;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public void addUser(User user) throws IOException {
        users.add(user);
        saveUsers();
    }

    public void updateUser(User user) throws IOException {
        saveUsers();
    }

    public void addMessage(ChatMessage message) throws IOException {
        messages.add(message);
        saveMessages();
    }

    private void loadUsers() throws IOException {
        if (!Files.exists(USERS_FILE)) {
            Files.writeString(USERS_FILE, "[]", StandardCharsets.UTF_8);
            return;
        }

        String json = Files.readString(USERS_FILE, StandardCharsets.UTF_8);
        users.clear();
        users.addAll(SimpleJson.parseUsers(json));
    }

    private void loadMessages() throws IOException {
        if (!Files.exists(MESSAGES_FILE)) {
            Files.writeString(MESSAGES_FILE, "[]", StandardCharsets.UTF_8);
            return;
        }

        String json = Files.readString(MESSAGES_FILE, StandardCharsets.UTF_8);
        messages.clear();
        messages.addAll(SimpleJson.parseMessages(json));
    }

    private void saveUsers() throws IOException {
        Files.writeString(USERS_FILE, SimpleJson.users(users), StandardCharsets.UTF_8);
    }

    private void saveMessages() throws IOException {
        Files.writeString(MESSAGES_FILE, SimpleJson.messages(messages), StandardCharsets.UTF_8);
    }
}
