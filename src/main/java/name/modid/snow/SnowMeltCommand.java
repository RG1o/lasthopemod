package name.modid.snow;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public class SnowMeltCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("snowmelt")
                        .requires(source -> source.hasPermission(2))

                        .then(Commands.literal("on")
                                .executes(ctx -> {
                                    SnowMeltHandler.enabled = true;
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("Танення снігу увімкнено"), false);
                                    return 1;
                                }))

                        .then(Commands.literal("off")
                                .executes(ctx -> {
                                    SnowMeltHandler.enabled = false;
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("Танення снігу вимкнено"), false);
                                    return 1;
                                }))

                        .then(Commands.literal("status")
                                .executes(ctx -> {
                                    String status = SnowMeltHandler.enabled ? "увімкнено" : "вимкнено";
                                    ctx.getSource().sendSuccess(
                                            () -> Component.literal("Танення снігу зараз: " + status), false);
                                    return 1;
                                }))
        );
    }
}
