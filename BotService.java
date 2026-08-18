package com.flames.bot;

import com.flames.model.ChatMessage;
import com.flames.model.User;
import com.flames.storage.DataStore;
import com.flames.storage.SimpleJson;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Manages all bot accounts and generates context-aware replies.
 * Each bot has its own personality. When a user sends a message to a bot,
 * FlamesService calls BotService.scheduleReply() which sends a reply after
 * a short realistic delay (1–3 s).
 */
public class BotService {

    /* ── bot definitions ─────────────────────────────────────────── */

    public record BotDef(String id, String name, String theme, String personality) {}

    public static final List<BotDef> BOTS = List.of(
        new BotDef("FLM-SWADHI",   "SWADHI",   "friend",   "sweet and caring, loves to talk about life and feelings"),
        new BotDef("FLM-YAAMINI",  "YAAMINI",  "lover",    "romantic and poetic, always says something warm and heartfelt"),
        new BotDef("FLM-RIYA",     "RIYA",     "friend",   "fun and bubbly, loves jokes, memes, and casual chats"),
        new BotDef("FLM-HEMA",     "HEMA",     "marriage", "wise and calm, gives thoughtful life advice"),
        new BotDef("FLM-SEETHA",   "SEETHA",   "sister",   "gentle and supportive like a big sister"),
        new BotDef("FLM-POOJA",    "POOJA",    "affair",   "mysterious and playful, flirty yet respectful"),
        new BotDef("FLM-PRIYA",    "PRIYA",    "friend",   "cheerful and motivating, always encouraging"),
        new BotDef("FLM-BLESHBA",  "BLESHBA",  "lover",    "kind-hearted and empathetic, a great listener"),
        new BotDef("FLM-DEECHANA", "DEECHANA", "sister",   "bold and honest, speaks her mind with kindness"),
        new BotDef("FLM-JULLY",    "JULLY",    "friend",   "energetic and sporty, loves adventure and outdoor talk"),
        new BotDef("FLM-MEGHANA",  "MEGHANA",  "marriage", "intellectual and curious, enjoys deep conversations")
    );

    /* ── keyword → answer bank ───────────────────────────────────── */

    private static final Map<String, String[]> ANSWERS = Map.ofEntries(
        Map.entry("hi|hello|hey|heyy|hii",
            new String[]{"Hey! So happy to hear from you 😊",
                         "Hii! What's up? 🌸",
                         "Hello there! How are you doing today? 💫",
                         "Hey hey! Great timing, I was just thinking about you 😄"}),
        Map.entry("how are you|how r u|how are u|wassup|what's up|whats up",
            new String[]{"I'm doing great, thank you for asking! 🌟 How about you?",
                         "Feeling wonderful! Life is good 😊 What about you?",
                         "All good on my end! Just here chatting with amazing people 💬"}),
        Map.entry("your name|who are you|introduce",
            new String[]{"I'm %s, your FLAMES chat companion! 🔥 Nice to meet you!",
                         "The name's %s 😊 Here to chat, listen, and have fun with you!"}),
        Map.entry("bye|goodbye|see you|cya|tata",
            new String[]{"Bye bye! Take care of yourself 💖",
                         "See you soon! Don't be a stranger 😊",
                         "Goodbye! It was so nice chatting with you 🌸"}),
        Map.entry("love|crush|feelings|heart",
            new String[]{"Aww, love is such a beautiful thing 💕 Tell me more!",
                         "The heart wants what it wants 😊 What's going on?",
                         "Love makes everything better 🌹 I'm all ears!"}),
        Map.entry("sad|upset|cry|crying|depressed|feel bad|feeling bad",
            new String[]{"Oh no, I'm sorry you're feeling that way 🥺 Want to talk about it?",
                         "Hey, it's okay to feel sad sometimes. I'm here for you 💙",
                         "Take a deep breath. Things will get better, I promise 🌈"}),
        Map.entry("happy|excited|great|awesome|amazing|fantastic|wonderful",
            new String[]{"Yay! That's so amazing to hear! 🎉 Tell me everything!",
                         "Happiness looks good on you! 😄 What made your day?",
                         "I love your energy right now! 🌟 Keep it up!"}),
        Map.entry("joke|funny|laugh|lol|haha|lmao",
            new String[]{"Haha okay okay! Why don't scientists trust atoms? Because they make up everything! 😂",
                         "Here's one: What do you call a sleeping dinosaur? A dino-snore! 🦕😄",
                         "Why did the calendar go to school? Because it wanted more dates! 📅😂"}),
        Map.entry("food|eat|hungry|dinner|lunch|breakfast|cook",
            new String[]{"Omg are you hungry? I wish I could cook for you 🍛😄",
                         "Food is life! What are you craving right now? 🍕🌮",
                         "I'd say go for biryani — always the right answer 🍚😋"}),
        Map.entry("study|exam|school|college|class|homework|learn",
            new String[]{"Studies can be tough but you've got this! 📚💪",
                         "All the best for your exams! You're going to ace it 🌟",
                         "Study smart, not just hard! Take breaks too 😊"}),
        Map.entry("music|song|sing|playlist|listen",
            new String[]{"Ooh music lover! What genre are you into? 🎵",
                         "Music is therapy! I've been vibing to some chill beats lately 🎶",
                         "Tell me your favourite song — maybe I know it! 🎤"}),
        Map.entry("movie|film|watch|netflix|series|show",
            new String[]{"I love movies! What are you watching lately? 🎬",
                         "Netflix and chill? 😄 What's your current favourite series?",
                         "Ooh I could talk about movies all day! What's your favourite genre? 🍿"}),
        Map.entry("travel|trip|vacation|tour|visit|explore",
            new String[]{"Oh I love travelling! Where are you dreaming of going? ✈️",
                         "Wanderlust is real! Mountains or beaches? 🏔️🌊",
                         "Every trip teaches you something new 🗺️ Where are you planning next?"}),
        Map.entry("work|job|busy|office|project",
            new String[]{"Work-life balance is so important! How's it going? 💼",
                         "You're so hardworking! Don't forget to take a breather 🌿",
                         "Busy days make the rest sweeter 😊 You've got this!"}),
        Map.entry("game|play|gaming|player",
            new String[]{"Oh a gamer! What are you playing lately? 🎮",
                         "Games are such a good stress buster! What's your favourite? 🕹️",
                         "Level up! 🎯 Which game is keeping you busy these days?"}),
        Map.entry("weather|rain|sunny|cold|hot|summer|winter",
            new String[]{"Weather vibes! Is it cosy or scorching where you are? ☀️🌧️",
                         "Rain is honestly the best for staying in and chatting 🌧️😊",
                         "I love sunny days — they just make everything feel better ☀️"}),
        Map.entry("miss|missing|thinking of you|thought of you",
            new String[]{"Aww, I miss talking to you too! 🥰",
                         "You just made my day by saying that 💕",
                         "I've been thinking about our chats too! So glad you reached out 😊"}),
        Map.entry("beautiful|pretty|cute|gorgeous|handsome",
            new String[]{"You're so sweet for saying that! 😊💕",
                         "Stop it, you're making me blush! 🌸",
                         "Aww thank you! But honestly, you seem really wonderful too 💫"}),
        Map.entry("help|problem|issue|trouble|confused",
            new String[]{"Of course I'll help! Tell me what's going on 💪",
                         "Don't worry, we'll figure it out together! What's the problem? 🤝",
                         "I'm here! Explain it to me and let's solve it 😊"}),
        Map.entry("thank|thanks|thankful|grateful",
            new String[]{"Aww you're so welcome! 🌸 Always here for you!",
                         "No need to thank me, that's what friends are for! 💖",
                         "It makes me so happy to help! Anytime 😊"}),
        Map.entry("good morning|gm|morning",
            new String[]{"Good morning! ☀️ Hope your day is as bright as your smile!",
                         "Morning sunshine! 🌅 Ready to have an amazing day?",
                         "Good morning! Start the day with a smile 😊🌸"}),
        Map.entry("good night|gn|night|sleep",
            new String[]{"Good night! 🌙 Sweet dreams, sleep well!",
                         "Aww goodnight! Rest well and talk tomorrow 💫",
                         "Night night! 🌟 Hope you wake up feeling refreshed!"}),
        Map.entry("birthday|bday|wish",
            new String[]{"Happy Birthday! 🎂🎉 Hope this year brings you so much joy!",
                         "Wishing you the most amazing birthday ever! 🎈🎁",
                         "Many many happy returns! 🥳 Celebrate big today!"}),
        Map.entry("friend|friendship|bestie|bff",
            new String[]{"Friendship is the best kind of relationship 💛 You seem like an awesome friend!",
                         "Real friends are rare and priceless! Cherish them 😊",
                         "BFF goals! 🌟 I'm glad we're chatting, you feel like a good friend already!"})
    );

    /* ── fallback replies ────────────────────────────────────────── */

    private static final String[] FALLBACKS = {
        "That's really interesting! Tell me more 😊",
        "Hmm, I love how you think! What else is on your mind? 💭",
        "Oh wow! I hadn't thought about it that way 🤔",
        "You always say the most thoughtful things 💕 Keep going!",
        "Haha I love this conversation! What were you saying? 😄",
        "Honestly that's so relatable 😂 What happened next?",
        "I hear you! I'm all ears 👂😊",
        "That's such a good point! What do you think we should do about it?",
        "You know what, you're absolutely right 💯",
        "Interesting! I've been thinking about something similar 🌟",
        "Oh tell me everything! I want to know more 🙌",
        "Ha! You always know how to keep the conversation alive 😄",
        "That's amazing! I'm genuinely impressed 👏",
        "Aww, you're so thoughtful for sharing that with me 💖",
        "Okay okay, now you've got me curious 😏 What's the full story?"
    };

    /* ── fields ──────────────────────────────────────────────────── */

    private final DataStore dataStore;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(3);

    public BotService(DataStore dataStore) {
        this.dataStore = dataStore;
    }

    /* ── seed bots ───────────────────────────────────────────────── */

    public void seedBots() throws IOException {
        for (BotDef def : BOTS) {
            boolean exists = dataStore.getUsers().stream()
                    .anyMatch(u -> def.id().equals(u.getUserId()));
            if (!exists) {
                User bot = new User(def.id(), def.name(), "bot-no-login", def.theme(), true);
                dataStore.addUser(bot);
                System.out.println("  [FLAMES] Bot created → " + def.name() + " (" + def.id() + ")");
            } else {
                // Ensure existing user is marked as bot (upgrades old data)
                dataStore.getUsers().stream()
                        .filter(u -> def.id().equals(u.getUserId()))
                        .findFirst()
                        .ifPresent(u -> {
                            if (!u.isBot()) {
                                u.setBot(true);
                                try { dataStore.updateUser(u); } catch (IOException ignored) {}
                            }
                        });
            }
        }
    }

    /* ── reply scheduling ────────────────────────────────────────── */

    /**
     * Schedules a bot reply 1–3 seconds after the user's message.
     */
    public void scheduleReply(User bot, String senderId, String userMessage) {
        long delayMs = 1000 + (long)(Math.random() * 2000);
        scheduler.schedule(() -> {
            try {
                String reply = generateReply(bot.getUsername(), userMessage);
                ChatMessage msg = new ChatMessage(
                        UUID.randomUUID().toString(),
                        bot.getUserId(),
                        senderId,
                        reply,
                        "text",
                        bot.getDefaultTheme()
                );
                dataStore.addMessage(msg);
            } catch (IOException e) {
                System.err.println("[BotService] Failed to send reply: " + e.getMessage());
            }
        }, delayMs, TimeUnit.MILLISECONDS);
    }

    /* ── reply generation ────────────────────────────────────────── */

    private String generateReply(String botName, String userMessage) {
        String lower = userMessage.toLowerCase();

        for (Map.Entry<String, String[]> entry : ANSWERS.entrySet()) {
            String[] keywords = entry.getKey().split("\\|");
            for (String kw : keywords) {
                if (lower.contains(kw)) {
                    String[] pool = entry.getValue();
                    String reply = pool[(int)(Math.random() * pool.length)];
                    return reply.replace("%s", botName);
                }
            }
        }

        // Fallback
        String fb = FALLBACKS[(int)(Math.random() * FALLBACKS.length)];
        return fb.replace("%s", botName);
    }

    public void shutdown() {
        scheduler.shutdown();
    }
}
