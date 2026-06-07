package name.modid.sponsor;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;

public class GrowthCommand {

    private static final float MIN     = 0.75f;
    private static final float MAX     = 1.25f;
    private static final float DEFAULT = 1.0f;

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("growth")
                        .requires(source -> source.hasPermission(0))
                        .executes(GrowthCommand::sendHelp)
                        .then(Commands.literal("help").executes(GrowthCommand::sendHelp))
                        .then(Commands.literal("reset").executes(ctx -> setScale(ctx, DEFAULT)))
                        .then(Commands.literal("min").executes(ctx -> setScale(ctx, MIN)))
                        .then(Commands.literal("max").executes(ctx -> setScale(ctx, MAX)))
                        .then(Commands.argument("value", FloatArgumentType.floatArg(MIN, MAX))
                                .executes(ctx -> setScale(ctx, FloatArgumentType.getFloat(ctx, "value"))))
                )
        );
    }

    public static void resetScale(ServerPlayer player) {
        AttributeInstance attr = player.getAttribute(Attributes.SCALE);
        if (attr != null) attr.setBaseValue(DEFAULT);
    }

    private static int sendHelp(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§6--- [ Growth / Зміна розміру ] ---\n" +
                        "§7Зміни свій розмір від §e" + MIN + " §7до §e" + MAX + "§7.\n" +
                        "\n" +
                        "§eКоманди:\n" +
                        "§b/growth <число> §7— встановити розмір\n" +
                        "§b/growth reset   §7— стандартний (" + DEFAULT + ")\n" +
                        "§b/growth min     §7— мінімальний (" + MIN + ")\n" +
                        "§b/growth max     §7— максимальний (" + MAX + ")\n" +
                        "§b/growth help    §7— ця довідка\n" +
                        "\n" +
                        "§7Приклад: §b/growth 1.25"
        ), false);
        return 1;
    }

    private static int setScale(CommandContext<CommandSourceStack> ctx, float scale) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) { ctx.getSource().sendFailure(Component.literal("§cТільки для гравців!")); return 0; }
        if (!SponsorChecker.isSponsor(player)) { ctx.getSource().sendFailure(Component.literal("§cТільки для спонсорів!")); return 0; }
        AttributeInstance attr = player.getAttribute(Attributes.SCALE);
        if (attr == null) { ctx.getSource().sendFailure(Component.literal("§cНе вдалось змінити розмір.")); return 0; }
        attr.setBaseValue(scale);
        ctx.getSource().sendSuccess(() -> Component.literal("§aРозмір змінено на: §e" + scale), false);
        return 1;
    }
}