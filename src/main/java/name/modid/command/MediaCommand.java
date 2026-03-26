package name.modid.command;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback; // <--- ДОДАЛИ ІМПОРТ
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import name.modid.PrefixManager;
import name.modid.LastHope;

public class MediaCommand {

    // Тепер метод не приймає аргументів, ми викликаємо його з LastHope
    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            // Команда /stream
            dispatcher.register(Commands.literal("stream")
                    .then(Commands.literal("on").executes(ctx -> setMediaStatus(ctx.getSource(), "status_stream", "Стрім")))
                    .then(Commands.literal("off").executes(ctx -> clearMediaStatus(ctx.getSource())))
            );

            // Команда /record
            dispatcher.register(Commands.literal("record")
                    .then(Commands.literal("on").executes(ctx -> setMediaStatus(ctx.getSource(), "status_record", "Запис")))
                    .then(Commands.literal("off").executes(ctx -> clearMediaStatus(ctx.getSource())))
            );
        });
    }

    private static int setMediaStatus(CommandSourceStack source, String roleId, String statusName) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            PrefixManager.applyRole(player, roleId);
            source.sendSuccess(() -> Component.literal("Ви увімкнули статус: " + statusName).withStyle(ChatFormatting.GREEN), false);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    private static int clearMediaStatus(CommandSourceStack source) {
        try {
            ServerPlayer player = source.getPlayerOrException();
            String uuid = player.getUUID().toString();
            String originalRole = LastHope.CONFIG.playerRoles.getOrDefault(uuid, "player");
            PrefixManager.applyRole(player, originalRole);
            source.sendSuccess(() -> Component.literal("Ви вимкнули медіа статус.").withStyle(ChatFormatting.YELLOW), false);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }
}