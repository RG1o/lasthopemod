package name.modid.sponsor;

import com.google.gson.*;
import net.minecraft.server.MinecraftServer;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public class SponsorDataStorage {

    private static Path dataFile;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    // Структура даних для одного гравця
    public static class PlayerData {
        public String patch    = null;  // CAT, DOG, AXOLOTL, SKULL
        public String trail    = null;  // тип сліду
        public String trimTrail = null; // тип тріму
        public String deathAnim = null; // тип анімації смерті
        public float  growth   = 1.0f; // ріст
        public String hat      = null;
        public boolean prefixHidden = false;// предмет капелюха
    }

    private static final Map<UUID, PlayerData> DATA = new HashMap<>();

    // ── Ініціалізація ────────────────────────────────────────────────────────

    public static void init(MinecraftServer server) {
        dataFile = server.getWorldPath(
                net.minecraft.world.level.storage.LevelResource.ROOT
        ).resolve("sponsor_data.json");
        load();
    }

    // ── Геттери/сеттери ──────────────────────────────────────────────────────

    public static PlayerData get(UUID uuid) {
        return DATA.computeIfAbsent(uuid, k -> new PlayerData());
    }

    public static void setPatch(UUID uuid, String type) {
        get(uuid).patch = type;
        save();
    }

    public static void setTrail(UUID uuid, String type) {
        get(uuid).trail = type;
        save();
    }

    public static void setTrimTrail(UUID uuid, String type) {
        get(uuid).trimTrail = type;
        save();
    }

    public static void setDeathAnim(UUID uuid, String type) {
        get(uuid).deathAnim = type;
        save();
    }

    public static void setGrowth(UUID uuid, float value) {
        get(uuid).growth = value;
        save();
    }

    public static void setHat(UUID uuid, String item) {
        get(uuid).hat = item;
        save();
    }

    // ── Збереження/завантаження ──────────────────────────────────────────────

    public static void save() {
        try {
            // Конвертуємо UUID -> String для JSON
            Map<String, PlayerData> toSave = new HashMap<>();
            DATA.forEach((uuid, data) -> toSave.put(uuid.toString(), data));

            Files.writeString(dataFile, GSON.toJson(toSave));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static void load() {
        if (!Files.exists(dataFile)) return;
        try {
            String json = Files.readString(dataFile);
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();

            for (Map.Entry<String, JsonElement> entry : obj.entrySet()) {
                UUID uuid = UUID.fromString(entry.getKey());
                PlayerData data = GSON.fromJson(entry.getValue(), PlayerData.class);
                DATA.put(uuid, data);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}