package name.modid;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.scores.Team;

public class PrefixManager {

    public static void registerEvents() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof ServerPlayer player) {
                String uuid = player.getUUID().toString();
                String role = LastHope.CONFIG.playerRoles.getOrDefault(uuid, "player");
                applyRole(player, role);

                // Спонсор при заході
                LastHope.SPONSOR_MANAGER.onPlayerJoin(player);
            }
        });
    }

    public static void applyRole(ServerPlayer player, String role) {
        MinecraftServer server = player.level().getServer();
        Scoreboard scoreboard = server.getScoreboard();
        String teamName = "role_" + role;

        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
        }
        setupTeam(team, role); // ← завжди оновлюємо, не тільки при створенні

        scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
    }

    public static void removeRole(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        Scoreboard scoreboard = server.getScoreboard();
        scoreboard.removePlayerFromTeam(player.getScoreboardName());
        applyRole(player, "player"); // ← ставимо дефолтну
    }

    private static void setupTeam(PlayerTeam team, String role) {
        team.setNameTagVisibility(Team.Visibility.NEVER); // ховаємо нік над головою

        switch (role.toLowerCase()) {
            case "admin" -> {
                team.setPlayerPrefix(Component.literal("\u03A3 ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);

            }
            case "streamer" -> {
                team.setPlayerPrefix(Component.literal("\u00A9 ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            case "sponsor" -> {
                team.setPlayerPrefix(Component.literal("\u06E9 ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            case "vlasnik" -> {
                team.setPlayerPrefix(Component.literal("\u263B ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            case "scrnarist" -> {
                team.setPlayerPrefix(Component.literal("\u06DE ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            // --- ДОДАЄМО НОВІ ТИМЧАСОВІ СТАТУСИ ---
            case "status_stream" -> {
                // Замініть \u25B6 на ваш символ стріму
                team.setPlayerPrefix(Component.literal("\u24E3 ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            case "status_record" -> {
                // Замініть \u23FA на ваш символ запису
                team.setPlayerPrefix(Component.literal("\u24E8 ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            // --------------------------------------
            default -> {
                team.setPlayerPrefix(Component.literal("\u03BF ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
        }
    }
}