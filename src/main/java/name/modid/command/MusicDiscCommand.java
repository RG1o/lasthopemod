package name.modid.command;

import com.mojang.brigadier.CommandDispatcher;
import name.modid.item.TrimMusicDiscItem;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class MusicDiscCommand {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            registerCommand(dispatcher);
        });
    }

    private static void registerCommand(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("MusicDiscReload")
                .requires(source -> source.hasPermission(2)) // Доступно тільки адмінам (OP 2)
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(context -> {
                            ServerPlayer target = EntityArgument.getPlayer(context, "player");

                            // Використовуємо константу тегу з вашого класу предмета
                            boolean removed = target.removeTag(TrimMusicDiscItem.TAG_RECEIVED);

                            if (removed) {
                                context.getSource().sendSuccess(() ->
                                                Component.literal("§a[Lasthope] Шанс для " + target.getName().getString() + " успішно обнулено!"),
                                        true
                                );
                            } else {
                                context.getSource().sendFailure(
                                        Component.literal("§c[Lasthope] У гравця " + target.getName().getString() + " не знайдено тегу отримання пластинки.")
                                );
                            }

                            return 1;
                        })
                )
        );
    }
}