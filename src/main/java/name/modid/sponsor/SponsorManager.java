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

    // Максимальний термін спонсорки для адміна (90 днів)
    public static final long MAX_ADMIN_DURATION = 90L * 24 * 60 * 60;
    // За скільки секунд до кінця попереджати
    private static final long WARN_THRESHOLD_1 = 3L * 24 * 60 * 60; // 3 дні
    private static final long WARN_THRESHOLD_2 = 2L * 24 * 60 * 60; // 2 дні

    private Map<String, SponsorEntry> sponsors = new HashMap<>();
    private final Set<String> warnedAt3Days = new HashSet<>();
    private final Set<String> warnedAt2Days = new HashSet<>();

    public SponsorManager() {
        loadData();
    }

    public boolean isSponsor(String playerName) {
        SponsorEntry entry = sponsors.get(playerName.toLowerCase());
        if (entry == null) return false;
        return !entry.isExpired();
    }

    /**
     * @param durationSeconds тривалість в секундах. 0 або від'ємне = постійно (лише для super-admin).
     * @param isOwner якщо true — може давати назавжди, якщо false — обмежено MAX_ADMIN_DURATION
     */
    public String addSponsor(MinecraftServer server, String playerName, long durationSeconds, boolean isOwner) {
        // Обмеження: звичайний адмін не може давати назавжди
        if (!isOwner && durationSeconds <= 0) {
            return "NO_FOREVER";
        }
        // Обмеження: звичайний адмін не може давати більше MAX_ADMIN_DURATION
        if (!isOwner && durationSeconds > MAX_ADMIN_DURATION) {
            durationSeconds = MAX_ADMIN_DURATION;
        }

        sponsors.put(playerName.toLowerCase(), new SponsorEntry(playerName, durationSeconds));
        warnedAt3Days.remove(playerName.toLowerCase());
        warnedAt2Days.remove(playerName.toLowerCase());
        saveData();

        ServerPlayer player = findPlayer(server, playerName);
        if (player != null) {
            PrefixManager.applyRole(player, "sponsor");
            server.getCommands().sendCommands(player);
            String timeInfo = durationSeconds <= 0 ? "назавжди" : formatTime(durationSeconds);
            player.sendSystemMessage(Component.literal(
                    "§6★ §eТебе видано §6[Спонсор]§e! Дякуємо за підтримку! §7(§f" + timeInfo + "§7)"
            ));
        }
        return "OK";
    }

    public boolean removeSponsor(MinecraftServer server, String playerName) {
        SponsorEntry removed = sponsors.remove(playerName.toLowerCase());
        if (removed != null) {
            saveData();
            ServerPlayer player = findPlayer(server, removed.playerName);
            if (player != null) {
                PrefixManager.removeRole(player);
                server.getCommands().sendCommands(player);
                player.sendSystemMessage(Component.literal(
                        "§eТвоє спонсорство було знято адміністратором."
                ));
                // Знімаємо всі спонсорські ефекти
                cleanupSponsorEffects(player);
            }
            warnedAt3Days.remove(playerName.toLowerCase());
            warnedAt2Days.remove(playerName.toLowerCase());
            return true;
        }
        return false;
    }

    public void checkExpiredAndWarn(MinecraftServer server) {
        List<String> toRemove = new ArrayList<>();

        for (Map.Entry<String, SponsorEntry> entry : sponsors.entrySet()) {
            SponsorEntry sp = entry.getValue();

            if (sp.isExpired()) {
                toRemove.add(entry.getKey());
                continue;
            }

            // Перевірка попереджень (лише для обмежених спонсорок)
            if (sp.durationSeconds > 0) {
                long secondsLeft = sp.getSecondsLeft();
                String key = entry.getKey();

                ServerPlayer player = findPlayer(server, sp.playerName);

                if (secondsLeft <= WARN_THRESHOLD_1 && !warnedAt3Days.contains(key)) {
                    warnedAt3Days.add(key);
                    if (player != null) {
                        player.sendSystemMessage(Component.literal(
                                "§6⚠ §eУвага! Твоє спонсорство закінчується через §c3 дні§e!\n" +
                                        "§7Залишилось: §f" + sp.getTimeLeft() + "\n" +
                                        "§7Продовж підтримку, щоб зберегти привілеї §6[Спонсор]§7!"
                        ));
                    }
                }

                if (secondsLeft <= WARN_THRESHOLD_2 && !warnedAt2Days.contains(key)) {
                    warnedAt2Days.add(key);
                    if (player != null) {
                        player.sendSystemMessage(Component.literal(
                                "§c⚠ §cТвоє спонсорство закінчується через §4менш ніж 2 дні§c!\n" +
                                        "§7Залишилось: §f" + sp.getTimeLeft() + "\n" +
                                        "§7Поспіши продовжити підтримку!"
                        ));
                    }
                }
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
                        "§eТвоє спонсорство закінчилось. Дякуємо за підтримку!\n" +
                                "§7Спонсорські привілеї було деактивовано."
                ));
                cleanupSponsorEffects(player);
            }
            warnedAt3Days.remove(name);
            warnedAt2Days.remove(name);
        }

        if (!toRemove.isEmpty()) saveData();
    }

    /**
     * Знімає всі спонсорські ефекти з гравця (виклики у TrailManager, DeathAnimManager і т.д.)
     */
    public static void cleanupSponsorEffects(ServerPlayer player) {
        UUID uuid = player.getUUID();
        TrailManager.clearPlayerData(uuid);
        DeathAnimManager.clearPlayerData(uuid);
        SponsorTrimTrail.disableForPlayer(uuid);
        SponsorPatches.removePatchForPlayer(uuid);
        GrowthCommand.resetScale(player);
    }

    public void onPlayerJoin(ServerPlayer player) {
        String name = player.getName().getString().toLowerCase();
        if (isSponsor(player.getName().getString())) {
            PrefixManager.applyRole(player, "sponsor");

            // Нагадування про закінчення при вході
            SponsorEntry entry = sponsors.get(name);
            if (entry != null && entry.durationSeconds > 0) {
                long secondsLeft = entry.getSecondsLeft();
                if (secondsLeft <= WARN_THRESHOLD_1) {
                    player.sendSystemMessage(Component.literal(
                            "§6⚠ §eНагадування: твоє спонсорство закінчується через §f" + entry.getTimeLeft() + "§e!"
                    ));
                }
            }
        } else {
            // Якщо спонсорство протермінувалось поки гравець був офлайн
            SponsorEntry entry = sponsors.get(name);
            if (entry != null && entry.isExpired()) {
                sponsors.remove(name);
                saveData();
                player.sendSystemMessage(Component.literal(
                        "§eТвоє спонсорство закінчилось поки ти був офлайн. Дякуємо за підтримку!"
                ));
            }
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
                .findFirst().orElse(null);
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
        if (seconds <= 0) return "0 сек";
        long days    = seconds / 86400;
        long hours   = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        long secs    = seconds % 60;
        StringBuilder sb = new StringBuilder();
        if (days    > 0) sb.append(days).append("д ");
        if (hours   > 0) sb.append(hours).append("г ");
        if (minutes > 0) sb.append(minutes).append("хв ");
        if (secs    > 0 && days == 0) sb.append(secs).append("с");
        return sb.toString().trim();
    }

    // -------------------------------------------------------------------------
    // SponsorEntry
    // -------------------------------------------------------------------------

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
            return System.currentTimeMillis() >= (registeredAt + durationSeconds * 1000L);
        }

        public long getSecondsLeft() {
            if (durationSeconds == -1L) return Long.MAX_VALUE;
            long expiresAt = registeredAt + durationSeconds * 1000L;
            return Math.max(0, (expiresAt - System.currentTimeMillis()) / 1000L);
        }

        public String getTimeLeft() {
            if (durationSeconds == -1L) return "∞ (безстроковий)";
            long diff = getSecondsLeft();
            if (diff <= 0) return "Закінчився";
            long days    = diff / 86400;
            long hours   = (diff % 86400) / 3600;
            long minutes = (diff % 3600) / 60;
            return days + "д " + hours + "г " + minutes + "хв";
        }
    }
}