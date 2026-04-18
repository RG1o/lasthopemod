package name.modid;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.*;

public class CompassHud {

    private static int hudTickCounter = 0;
    private static final int HUD_TICK_INTERVAL = 5;
    private static final Map<UUID, int[]> lastCoords = new HashMap<>();

    public static void register() {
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
                    updatePlayer(player);
                }
            }
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            lastCoords.remove(handler.player.getUUID());
            clearAllCompassLore(handler.player);
        });
    }

    private static void updatePlayer(ServerPlayer player) {
        ModConfig config = LastHope.CONFIG;
        if (config == null) return;

        int x = (int) player.getX();
        int y = (int) player.getY();
        int z = (int) player.getZ();

        int[] last = lastCoords.get(player.getUUID());
        boolean coordsChanged = last == null || last[0] != x || last[1] != y || last[2] != z;

        if (coordsChanged) {
            lastCoords.put(player.getUUID(), new int[]{x, y, z});

            if (!PlayerClickRegistry.isHudHidden(player.getUUID()) &&
                    (isCompass(player.getMainHandItem()) || isCompass(player.getOffhandItem()))) {
                var text = Component.empty()
                        .append(Component.literal("  X: ").withStyle(config.getXFormatting()))
                        .append(Component.literal(String.valueOf(x)).withStyle(config.getValueFormatting()))
                        .append(Component.literal("  Y: ").withStyle(config.getYFormatting()))
                        .append(Component.literal(String.valueOf(y)).withStyle(config.getValueFormatting()))
                        .append(Component.literal("  Z: ").withStyle(config.getZFormatting()))
                        .append(Component.literal(String.valueOf(z)).withStyle(config.getValueFormatting()));
                player.displayClientMessage(text, true);
            }
        }

        updateAllCompassLore(player, x, y, z, config);
    }

    private static void updateAllCompassLore(ServerPlayer player, int x, int y, int z, ModConfig config) {
        String dim = player.level().dimension().location().getPath();

        var coordLine = Component.empty()
                .append(Component.literal("X: ").withStyle(config.getXFormatting()))
                .append(Component.literal(String.valueOf(x)).withStyle(config.getValueFormatting()))
                .append(Component.literal("  Y: ").withStyle(config.getYFormatting()))
                .append(Component.literal(String.valueOf(y)).withStyle(config.getValueFormatting()))
                .append(Component.literal("  Z: ").withStyle(config.getZFormatting()))
                .append(Component.literal(String.valueOf(z)).withStyle(config.getValueFormatting()));

        var dimLine = Component.empty()
                .append(Component.literal("Вимір: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(dim).withStyle(ChatFormatting.AQUA));

        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!isCompass(stack)) continue;

            List<Component> lines = new ArrayList<>();
            lines.add(coordLine);
            lines.add(dimLine);

            // Перевіряємо чи компас намагнічений (має LodestoneTarget)
            var lodestoneTracker = stack.get(DataComponents.LODESTONE_TRACKER);
            if (lodestoneTracker != null) {
                Optional<GlobalPos> targetOpt = lodestoneTracker.target();
                if (targetOpt.isPresent()) {
                    GlobalPos globalPos = targetOpt.get();
                    int tx = globalPos.pos().getX();
                    int ty = globalPos.pos().getY();
                    int tz = globalPos.pos().getZ();
                    String targetDim = globalPos.dimension().location().getPath();

                    lines.add(Component.literal("- - - - - - - -").withStyle(ChatFormatting.DARK_GRAY));

                    var targetCoordLine = Component.empty()
                            .append(Component.literal("X: ").withStyle(config.getXFormatting()))
                            .append(Component.literal(String.valueOf(tx)).withStyle(ChatFormatting.WHITE))
                            .append(Component.literal("  Y: ").withStyle(config.getYFormatting()))
                            .append(Component.literal(String.valueOf(ty)).withStyle(ChatFormatting.WHITE))
                            .append(Component.literal("  Z: ").withStyle(config.getZFormatting()))
                            .append(Component.literal(String.valueOf(tz)).withStyle(ChatFormatting.WHITE));

                    var targetDimLine = Component.empty()
                            .append(Component.literal("Вимір: ").withStyle(ChatFormatting.GRAY))
                            .append(Component.literal(targetDim).withStyle(ChatFormatting.GOLD));

                    lines.add(targetCoordLine);
                    lines.add(targetDimLine);
                }
            }

            var lore = new ItemLore(lines, lines);
            stack.set(DataComponents.LORE, lore);
        }
    }

    private static void clearAllCompassLore(ServerPlayer player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (isCompass(stack)) {
                stack.remove(DataComponents.LORE);
            }
        }
    }

    private static boolean isCompass(ItemStack stack) {
        return stack.is(Items.COMPASS) || stack.is(Items.RECOVERY_COMPASS);
    }
}