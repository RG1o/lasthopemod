package name.modid;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public class ViewNickComads {

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(Commands.literal("viewnick")
                    // ДОДАНО: Перевірка на права оператора (рівень 2)
                    .requires(source -> source.hasPermission(2))
                    .then(Commands.literal("off")
                            .then(Commands.argument("player", EntityArgument.player())
                                    .executes(context -> {
                                        ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                        String name = target.getScoreboardName();

                                        if (!CompassHud.CONFIG.getHiddenNicks().contains(name)) {
                                            CompassHud.CONFIG.getHiddenNicks().add(name);
                                            CompassHud.CONFIG.save();
                                        }

                                        context.getSource().sendSuccess(() -> Component.literal("Нік гравця " + name + " тепер приховано."), true);
                                        return 1;
                                    })
                            )
                    )
                    .then(Commands.literal("on")
                            .then(Commands.argument("player", EntityArgument.player())
                                    .executes(context -> {
                                        ServerPlayer target = EntityArgument.getPlayer(context, "player");
                                        String name = target.getScoreboardName();

                                        if (CompassHud.CONFIG.getHiddenNicks().remove(name)) {
                                            CompassHud.CONFIG.save();
                                        }

                                        context.getSource().sendSuccess(() -> Component.literal("Нік гравця " + name + " тепер знову відображається."), true);
                                        return 1;
                                    })
                            )
                    )
            );
        });
    }
}