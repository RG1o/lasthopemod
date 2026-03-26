package name.modid.sponsor;

import name.modid.PrefixManager;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

public class SponsorManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("sponsormod");
    private static final Path DATA_FILE = Paths.get("config", "sponsormod", "sponsors.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Map<String, SponsorEntry> sponsors = new HashMap<>();

    public SponsorManager() {
        loadData();
    }

    public boolean isSponsor(String playerName) {
        SponsorEntry entry = sponsors.get(playerName.toLowerCase());
        if (entry == null) return false;
        return !entry.isExpired();
    }

    public void addSponsor(MinecraftServer server, String playerName, long durationSeconds) {
        sponsors.put(playerName.toLowerCase(), new SponsorEntry(playerName, durationSeconds));
        saveData();

        ServerPlayer player = findPlayer(server, playerName);
        if (player != null) {
            PrefixManager.applyRole(player, "sponsor");
            String timeInfo = durationSeconds <= 0 ? "назавжди" : formatTime(durationSeconds);
            player.sendSystemMessage(Component.literal(
                    "§6★ §eТебе видано §6[Спонсор]§e! Дякуємо за підтримку! §7(§f" + timeInfo + "§7)"
            ));
        }
    }

    public boolean removeSponsor(MinecraftServer server, String playerName) {
        SponsorEntry removed = sponsors.remove(playerName.toLowerCase());
        if (removed != null) {
            saveData();
            ServerPlayer player = findPlayer(server, removed.playerName);
            if (player != null) {
                PrefixManager.removeRole(player);
                player.sendSystemMessage(Component.literal(
                        "§eТвоє спонсорство було знято адміністратором."
                ));
            }
            return true;
        }
        return false;
    }

    public void checkExpired(MinecraftServer server) {
        List<String> toRemove = new ArrayList<>();

        for (Map.Entry<String, SponsorEntry> entry : sponsors.entrySet()) {
            if (entry.getValue().isExpired()) {
                toRemove.add(entry.getKey());
            }
        }

        for (String name : toRemove) {
            SponsorEntry sp = sponsors.remove(name);
            if (sp == null) continue;
            LOGGER.info("Спонсорство {} закінчилось.", sp.playerName);
            ServerPlayer player = findPlayer(server, sp.playerName);
            if (player != null) {
                PrefixManager.removeRole(player);
                player.sendSystemMessage(Component.literal(
                        "§eТвоє спонсорство закінчилось. Дякуємо за підтримку!"
                ));
            }
        }

        if (!toRemove.isEmpty()) saveData();
    }

    public void onPlayerJoin(ServerPlayer player) {
        if (isSponsor(player.getName().getString())) {
            PrefixManager.applyRole(player, "sponsor");
        }
    }

    public Optional<SponsorEntry> getEntry(String playerName) {
        return Optional.ofNullable(sponsors.get(playerName.toLowerCase()));
    }

    public Map<String, SponsorEntry> getAllSponsors() {
        return Collections.unmodifiableMap(sponsors);
    }

    private ServerPlayer findPlayer(MinecraftServer server, String playerName) {
        return server.getPlayerList().getPlayers().stream()
                .filter(p -> p.getName().getString().equalsIgnoreCase(playerName))
                .findFirst()
                .orElse(null);
    }

    private void loadData() {
        if (!Files.exists(DATA_FILE)) return;
        try (Reader reader = new FileReader(DATA_FILE.toFile())) {
            Type type = new TypeToken<Map<String, SponsorEntry>>() {}.getType();
            Map<String, SponsorEntry> loaded = GSON.fromJson(reader, type);
            if (loaded != null) sponsors = loaded;
            LOGGER.info("Завантажено {} спонсорів.", sponsors.size());
        } catch (IOException e) {
            LOGGER.error("Помилка читання sponsors.json: {}", e.getMessage());
        }
    }

    private void saveData() {
        try {
            Files.createDirectories(DATA_FILE.getParent());
            try (Writer writer = new FileWriter(DATA_FILE.toFile())) {
                GSON.toJson(sponsors, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Помилка збереження sponsors.json: {}", e.getMessage());
        }
    }

    public static String formatTime(long seconds) {
        if (seconds < 60) return seconds + " сек";
        if (seconds < 3600) return (seconds / 60) + " хв";
        if (seconds < 86400) return (seconds / 3600) + " год";
        return (seconds / 86400) + " дн";
    }

    public static class SponsorEntry {
        public String playerName;
        public long registeredAt;
        public long durationSeconds;

        public SponsorEntry() {}

        public SponsorEntry(String playerName, long durationSeconds) {
            this.playerName = playerName;
            this.registeredAt = System.currentTimeMillis();
            this.durationSeconds = durationSeconds <= 0 ? -1L : durationSeconds;
        }

        public boolean isExpired() {
            if (durationSeconds == -1L) return false;
            long expiresAt = registeredAt + (durationSeconds * 1000L);
            return System.currentTimeMillis() >= expiresAt;
        }

        public String getTimeLeft() {
            if (durationSeconds == -1L) return "∞ (безстроковий)";
            long expiresAt = registeredAt + (durationSeconds * 1000L);
            long diff = expiresAt - System.currentTimeMillis();
            if (diff <= 0) return "Закінчився";
            long days = diff / 86400000L;
            long hours = (diff % 86400000L) / 3600000L;
            long minutes = (diff % 3600000L) / 60000L;
            return days + "д " + hours + "г " + minutes + "хв";
        }
    }
}