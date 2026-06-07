package name.modid.sponsor;

import name.modid.LastHope;
import name.modid.PrefixManager;
import name.modid.sponsor.SponsorDataStorage;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class PrefixToggleCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("prefix")
                        .requires(source -> source.hasPermission(0))
                        .then(Commands.literal("toggle")
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayer();
                                    if (player == null) return 0;
                                    return toggle(player);
                                })
                        )
                )
        );
    }

    private static int toggle(ServerPlayer player) {
        String role = LastHope.CONFIG.playerRoles
                .getOrDefault(player.getUUID().toString(), "player");

        boolean nowHidden = !SponsorDataStorage.get(player.getUUID()).prefixHidden;
        SponsorDataStorage.get(player.getUUID()).prefixHidden = nowHidden;
        SponsorDataStorage.save();

        if (nowHidden) {
            PrefixManager.applyRole(player, "player");
            player.sendSystemMessage(Component.literal(
                    "§7Префікс вимкнено §7(роль збережена: §f" + role + "§7)"
            ));
        } else {
            PrefixManager.applyRole(player, role);
            player.sendSystemMessage(Component.literal(
                    "§aПрефікс увімкнено §7(роль: §f" + role + "§7)"
            ));
        }
        return 1;
    }
}