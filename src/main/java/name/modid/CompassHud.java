package name.modid;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CompassHud implements ModInitializer {
    public static ModConfig CONFIG;
    public static final String MOD_ID = "compass";
    private static int hudTickCounter = 0;
    private static final int HUD_TICK_INTERVAL = 5;
    private static final Map<UUID, int[]> lastCoords = new HashMap<>();

    @Override
    public void onInitialize() {
        CONFIG = ModConfig.load();
        PlayerClickRegistry.register();
        InspectStick.register();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(net.minecraft.commands.Commands.literal("lasthopeconfig")
                    .requires(source -> source.hasPermission(2))
                    .executes(context -> {
                        ModConfig.reload();
                        context.getSource().sendSuccess(() ->
                                Component.literal("Конфіг перезавантажено!").withStyle(ChatFormatting.GREEN), true);
                        return 1;
                    })
            );
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            hudTickCounter++;
            if (hudTickCounter >= HUD_TICK_INTERVAL) {
                hudTickCounter = 0;
                for (var player : server.getPlayerList().getPlayers()) {
                    if (PlayerClickRegistry.isHudHidden(player.getUUID())) continue;
                    if (isCompass(player.getMainHandItem()) || isCompass(player.getOffhandItem())) {
                        renderHud(player);
                    }
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            lastCoords.remove(handler.player.getUUID());
        });
    }

    private void renderHud(ServerPlayer player) {
        if (CONFIG == null) return;

        int x = (int) player.getX();
        int y = (int) player.getY();
        int z = (int) player.getZ();

        int[] last = lastCoords.get(player.getUUID());
        if (last != null && last[0] == x && last[1] == y && last[2] == z) return;

        lastCoords.put(player.getUUID(), new int[]{x, y, z});

        var text = Component.empty()
                .append(Component.literal("  X: ").withStyle(CONFIG.getXFormatting()))
                .append(Component.literal(String.valueOf(x)).withStyle(CONFIG.getValueFormatting()))
                .append(Component.literal("  Y: ").withStyle(CONFIG.getYFormatting()))
                .append(Component.literal(String.valueOf(y)).withStyle(CONFIG.getValueFormatting()))
                .append(Component.literal("  Z: ").withStyle(CONFIG.getZFormatting()))
                .append(Component.literal(String.valueOf(z)).withStyle(CONFIG.getValueFormatting()));
        player.displayClientMessage(text, true);
    }

    private boolean isCompass(ItemStack stack) {
        return stack.is(Items.COMPASS) || stack.is(Items.RECOVERY_COMPASS);
    }
}