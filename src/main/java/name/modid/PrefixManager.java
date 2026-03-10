package name.modid;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.server.MinecraftServer;

public class PrefixManager {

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
        switch (role.toLowerCase()) {
            case "admin" -> {
                team.setPlayerPrefix(Component.literal("\u03A3").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            case "streamer" -> {
                team.setPlayerPrefix(Component.literal("\u00A9").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            default -> {
                team.setPlayerPrefix(Component.literal("\u03BF").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
        }
    }
}