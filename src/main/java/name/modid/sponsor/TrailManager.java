package name.modid.sponsor;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public class TrailManager {

    private static final Map<UUID, Vec3>            playerLastPos         = new HashMap<>();
    private static final Map<UUID, Double>          playerDistances       = new HashMap<>();
    private static final Map<UUID, ParticleOptions> playerParticles       = new HashMap<>();
    private static final Map<UUID, Float>           playerParticleDensity = new HashMap<>();
    private static final Set<UUID>                  OPEN_MENUS            = new HashSet<>();

    private static final LinkedHashMap<String, ParticleOptions> TRAILS = new LinkedHashMap<>();
    private static final LinkedHashMap<String, net.minecraft.world.item.Item> TRAIL_ICONS = new LinkedHashMap<>();
    static {
        TRAILS.put("flame",    ParticleTypes.FLAME);
        TRAILS.put("soul",     ParticleTypes.SOUL_FIRE_FLAME);
        TRAILS.put("heart",    ParticleTypes.HEART);
        TRAILS.put("happy",    ParticleTypes.HAPPY_VILLAGER);
        TRAILS.put("glow",     ParticleTypes.GLOW);
        TRAILS.put("cherry",   ParticleTypes.CHERRY_LEAVES);
        TRAILS.put("sculk",    ParticleTypes.SCULK_SOUL);
        TRAILS.put("electric", ParticleTypes.ELECTRIC_SPARK);
        TRAILS.put("portal",   ParticleTypes.PORTAL);

        TRAIL_ICONS.put("flame",    Items.BLAZE_POWDER);
        TRAIL_ICONS.put("soul",     Items.SOUL_LANTERN);
        TRAIL_ICONS.put("heart",    Items.PINK_DYE);
        TRAIL_ICONS.put("happy",    Items.EMERALD);
        TRAIL_ICONS.put("glow",     Items.GLOW_INK_SAC);
        TRAIL_ICONS.put("cherry",   Items.CHERRY_LEAVES);
        TRAIL_ICONS.put("sculk",    Items.SCULK);
        TRAIL_ICONS.put("electric", Items.LIGHTNING_ROD);
        TRAIL_ICONS.put("portal",   Items.ENDER_EYE);
    }

    public static void register() {
        ServerTickEvents.START_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!SponsorChecker.isSponsor(player)) {
                    if (playerParticles.containsKey(player.getUUID()))
                        clearPlayerData(player.getUUID());
                    continue;
                }
                if (hasEffectEnabled(player)) processPlayerMovement(player);
            }
        });

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("trail")
                        .requires(source -> source.hasPermission(0))
                        .executes(TrailManager::sendHelp)
                        .then(Commands.literal("help").executes(TrailManager::sendHelp))
                        .then(Commands.literal("off").executes(TrailManager::disableTrail))
                        .then(Commands.literal("select").executes(TrailManager::openSelectMenuCmd))
                        .then(Commands.argument("density", FloatArgumentType.floatArg(0.1f, 1.0f))
                                .executes(TrailManager::setDensityOnly))
                )
        );
    }

    public static boolean isMenuOpen(ServerPlayer player) {
        return OPEN_MENUS.contains(player.getUUID());
    }

    public static void clearPlayerData(UUID uuid) {
        playerParticles.remove(uuid);
        playerParticleDensity.remove(uuid);
        playerLastPos.remove(uuid);
        playerDistances.remove(uuid);
    }

    private static int sendHelp(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§6--- [ Trail / Слід частинок ] ---\n" +
                        "§7Залишай частинки за собою під час руху.\n" +
                        "\n" +
                        "§eКоманди:\n" +
                        "§b/trail select      §7— меню вибору ефекту\n" +
                        "§b/trail off         §7— вимкнути слід\n" +
                        "§b/trail <щільність> §7— змінити щільність (0.1–1.0)\n" +
                        "§b/trail help        §7— ця довідка\n" +
                        "\n" +
                        "§7Ефекти: §bflame, soul, heart, happy,\n" +
                        "§7         §bglow, cherry, sculk, electric, portal"
        ), false);
        return 1;
    }

    private static int openSelectMenuCmd(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (!SponsorChecker.isSponsor(player)) {
            ctx.getSource().sendFailure(Component.literal("§cТільки для спонсорів!"));
            return 0;
        }
        openSelectMenu(player);
        return 1;
    }

    public static void openSelectMenu(ServerPlayer player) {
        OPEN_MENUS.add(player.getUUID());
        player.openMenu(new SimpleMenuProvider(
                (id, playerInv, p) -> {
                    ChestMenu menu = ChestMenu.oneRow(id, playerInv);
                    fillMenu(menu, player);
                    return menu;
                },
                Component.literal("§b✦ §3Вибір сліду")
        ));
    }

    private static void fillMenu(ChestMenu menu, ServerPlayer player) {
        ParticleOptions current = playerParticles.get(player.getUUID());
        int i = 0;
        for (Map.Entry<String, ParticleOptions> entry : TRAILS.entrySet()) {
            boolean active = entry.getValue().equals(current);
            ItemStack stack = new ItemStack(TRAIL_ICONS.get(entry.getKey()));
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(
                    active ? "§a✔ §b" + entry.getKey() + " §7(активний)" : "§b" + entry.getKey()));
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal(active ? "§aЗараз активний" : "§eКлікни щоб вибрати")
            )));
            menu.getContainer().setItem(i, stack);
            i++;
        }
        // Слот 8: вимкнути
        ItemStack off = new ItemStack(Items.BARRIER);
        off.set(DataComponents.CUSTOM_NAME, Component.literal("§cВимкнути слід"));
        menu.getContainer().setItem(8, off);
    }

    public static void handleMenuClick(ServerPlayer player, int slot) {
        OPEN_MENUS.remove(player.getUUID());
        player.closeContainer();

        if (slot == 8) {
            clearPlayerData(player.getUUID());
            player.sendSystemMessage(Component.literal("§6Слід вимкнено."));
            return;
        }

        List<String> keys = new ArrayList<>(TRAILS.keySet());
        if (slot >= 0 && slot < keys.size()) {
            String name = keys.get(slot);
            playerParticles.put(player.getUUID(), TRAILS.get(name));
            playerParticleDensity.put(player.getUUID(), 1.0f);
            playerLastPos.remove(player.getUUID());
            playerDistances.remove(player.getUUID());
            player.sendSystemMessage(Component.literal("§aЕфект §b" + name + " §aвстановлено!"));
        }
    }

    private static int setDensityOnly(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (!SponsorChecker.isSponsor(player)) {
            ctx.getSource().sendFailure(Component.literal("§cТільки для спонсорів!"));
            return 0;
        }
        if (!playerParticles.containsKey(player.getUUID())) {
            ctx.getSource().sendFailure(Component.literal("§cСпочатку вибери ефект: §b/trail select"));
            return 0;
        }
        float density = FloatArgumentType.getFloat(ctx, "density");
        playerParticleDensity.put(player.getUUID(), density);
        ctx.getSource().sendSuccess(() -> Component.literal("§aЩільність змінено на: §e" + density), false);
        return 1;
    }

    private static int disableTrail(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player != null) {
            clearPlayerData(player.getUUID());
            ctx.getSource().sendSuccess(() -> Component.literal("§6Слід вимкнено."), false);
        }
        return 1;
    }

    private static void processPlayerMovement(ServerPlayer player) {
        UUID uuid = player.getUUID();
        Vec3 currentPos = player.position();
        Vec3 lastPos = playerLastPos.get(uuid);
        if (lastPos == null) { playerLastPos.put(uuid, currentPos); return; }

        double dx = currentPos.x - lastPos.x;
        double dz = currentPos.z - lastPos.z;
        double speed = Math.sqrt(dx * dx + dz * dz);
        playerLastPos.put(uuid, currentPos);
        if (speed < 0.05) return;

        double dist = playerDistances.getOrDefault(uuid, 0.0) + speed;
        if (dist > 0.6) { spawnTrailParticles(player); dist = 0; }
        playerDistances.put(uuid, dist);
    }

    private static void spawnTrailParticles(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        UUID uuid = player.getUUID();
        ParticleOptions particle = playerParticles.getOrDefault(uuid, ParticleTypes.HAPPY_VILLAGER);
        float density = playerParticleDensity.getOrDefault(uuid, 1.0f);
        int count = Math.max(1, (int)(5 * Mth.clamp(density, 0.1f, 1.0f)));
        serverLevel.sendParticles(particle, player.getX(), player.getY() + 0.1, player.getZ(),
                count, 0.1, 0.05, 0.1, 0.02);
    }

    private static boolean hasEffectEnabled(ServerPlayer player) {
        return playerParticles.containsKey(player.getUUID());
    }
}