package name.modid;

import name.modid.sponsor.SponsorDataStorage;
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

                boolean hidden = SponsorDataStorage.get(player.getUUID()).prefixHidden;
                PrefixManager.applyRole(player, hidden ? "player" : role);

                LastHope.SPONSOR_MANAGER.onPlayerJoin(player);
            }
        });
    }

    // Числовий пріоритет: менше число = вище в табі (алфавітне сортування "0" < "1" < ...)
    private static String getTeamPriority(String role) {
        return switch (role.toLowerCase()) {
            case "vlasnik"       -> "0";
            case "admin"         -> "1";
            case "scrnarist"     -> "2";
            case "sponsor"       -> "3";
            case "streamer"      -> "4";
            case "status_stream" -> "5";
            case "status_record" -> "6";
            default              -> "9"; // "player" — найнижче
        };
    }

    public static void applyRole(ServerPlayer player, String role) {
        MinecraftServer server = player.level().getServer();
        Scoreboard scoreboard = server.getScoreboard();

        // Назва команди з пріоритетом: "0_role_vlasnik", "9_role_player" тощо
        String teamName = getTeamPriority(role) + "_role_" + role;

        PlayerTeam team = scoreboard.getPlayerTeam(teamName);
        if (team == null) {
            team = scoreboard.addPlayerTeam(teamName);
        }
        setupTeam(team, role);

        scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
    }

    public static void removeRole(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        Scoreboard scoreboard = server.getScoreboard();
        scoreboard.removePlayerFromTeam(player.getScoreboardName());
        applyRole(player, "player");
    }

    private static void setupTeam(PlayerTeam team, String role) {
        team.setNameTagVisibility(Team.Visibility.NEVER);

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
            case "status_stream" -> {
                team.setPlayerPrefix(Component.literal("\u24E3 ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            case "status_record" -> {
                team.setPlayerPrefix(Component.literal("\u24E8 ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
            default -> {
                team.setPlayerPrefix(Component.literal("\u03BF ").withStyle(ChatFormatting.WHITE));
                team.setColor(ChatFormatting.WHITE);
            }
        }
    }
}