package name.modid;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Set;

public class RoleCommandHandler {

    private static final Set<String> VALID_ROLES = Set.of("admin", "streamer", "sponsor", "vlasnik", "scrnarist", "player");

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("role")
                    .requires(source -> source.hasPermission(3))
                    .then(Commands.literal("add")
                            .then(Commands.argument("player", EntityArgument.player())
                                    .then(Commands.argument("role", StringArgumentType.word())
                                            .suggests((context, builder) -> {
                                                VALID_ROLES.forEach(builder::suggest);
                                                return builder.buildFuture();
                                            })
                                            .executes(context -> {
                                                ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                                String role = StringArgumentType.getString(context, "role");
                                                return addRole(context.getSource(), target, role);
                                            })
                                    )
                            )
                    )
                    .then(Commands.literal("remove")
                            .then(Commands.argument("player", EntityArgument.player())
                                    .executes(context -> {
                                        ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                        return removeRole(context.getSource(), target);
                                    })
                            )
                    )
                    .then(Commands.literal("list")
                            .executes(context -> listRoles(context.getSource()))
                    )
            );
        });
    }

    private static int addRole(CommandSourceStack source, ServerPlayer player, String role) {
        String normalized = role.toLowerCase();
        if (!VALID_ROLES.contains(normalized)) {
            source.sendFailure(Component.literal("§cНевідома роль! Доступні: " + String.join(", ", VALID_ROLES)));
            return 0;
        }

        LastHope.CONFIG.playerRoles.put(player.getUUID().toString(), normalized);
        LastHope.CONFIG.save();

        PrefixManager.applyRole(player, normalized);

        source.sendSuccess(() -> Component.literal("§a" + player.getName().getString() + " отримав роль: " + normalized), true);
        player.displayClientMessage(Component.literal("§eВам видана роль: §l" + normalized), false);
        return 1;
    }

    private static int removeRole(CommandSourceStack source, ServerPlayer player) {
        String uuid = player.getUUID().toString();
        if (LastHope.CONFIG.playerRoles.remove(uuid) != null) {
            LastHope.CONFIG.save();

            PrefixManager.removeRole(player);

            source.sendSuccess(() -> Component.literal("§aРоль видалена з " + player.getName().getString()), true);
            player.displayClientMessage(Component.literal("§eВашу роль видалено"), false);
            return 1;
        }

        source.sendFailure(Component.literal("§cГравець не має ролі"));
        return 0;
    }

    private static int listRoles(CommandSourceStack source) {
        if (LastHope.CONFIG.playerRoles.isEmpty()) {
            source.sendSuccess(() -> Component.literal("§eЖодних ролей не назначено"), false);
            return 1;
        }

        source.sendSuccess(() -> Component.literal("§6=== Ролі гравців ==="), false);
        LastHope.CONFIG.playerRoles.forEach((uuid, role) -> {
            String name = source.getServer().getPlayerList().getPlayers().stream()
                    .filter(p -> p.getUUID().toString().equals(uuid))
                    .map(p -> p.getName().getString())
                    .findFirst()
                    .orElse(uuid);

            source.sendSuccess(() -> Component.literal("§e" + name + "§r: §6" + role), false);
        });

        return 1;
    }
}