package name.modid;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class CompassHud implements ModInitializer {
    public static ModConfig CONFIG;
    public static final String MOD_ID = "compass";

    @Override
    public void onInitialize() {
        CONFIG = ModConfig.load();
        PlayerClickRegistry.register();


        // РЕЄСТРУЄМО ЛОГІКУ ПАЛИЦІ З НОВОГО КЛАСУ
        InspectStick.register();

        // Команда reload
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(net.minecraft.commands.Commands.literal("reloadcompass")
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> {
                        ModConfig.reload();
                        context.getSource().sendSuccess(() ->
                                Component.literal("Конфіг перезавантажено!").withStyle(ChatFormatting.GREEN), true);
                        return 1;
                    })
            );
        });

        // Логіка HUD
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerList().getPlayers()) {
                if (PlayerClickRegistry.isHudHidden(player.getUUID())) continue;
                if (isCompass(player.getMainHandItem()) || isCompass(player.getOffhandItem())) {
                    renderHud(player);
                }
            }
        });
    }

    private void renderHud(ServerPlayer player) {
        if (CONFIG == null) return;
        var text = Component.empty()
                .append(Component.literal("X: ").withStyle(CONFIG.getXFormatting()))
                .append(Component.literal(String.valueOf((int)player.getX())).withStyle(CONFIG.getValueFormatting()))
                .append(Component.literal("  Y: ").withStyle(CONFIG.getYFormatting()))
                .append(Component.literal(String.valueOf((int)player.getY())).withStyle(CONFIG.getValueFormatting()))
                .append(Component.literal("  Z: ").withStyle(CONFIG.getZFormatting()))
                .append(Component.literal(String.valueOf((int)player.getZ())).withStyle(CONFIG.getValueFormatting()));
        player.displayClientMessage(text, true);
    }

    private boolean isCompass(ItemStack stack) {
        return stack.is(Items.COMPASS) || stack.is(Items.RECOVERY_COMPASS);
    }
}