package name.modid.sponsor;

import com.mojang.brigadier.context.CommandContext;
import name.modid.mixin.GraveTickManager;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import com.mojang.math.Transformation;

import java.util.*;

public class SponsorTrimTrail {

    // По дефолту вимкнено — трейл працює лише для тих, хто явно увімкнув
    private static final Set<UUID> ENABLED_PLAYERS = new HashSet<>();
    private static final Map<String, int[]> MATERIAL_COLORS = new HashMap<>();

    public static void register() {
        initializeMaterialColors();

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("trimTrail")
                        .requires(source -> source.hasPermission(0))
                        .executes(SponsorTrimTrail::sendHelp)
                        .then(Commands.literal("help")
                                .executes(SponsorTrimTrail::sendHelp))
                        .then(Commands.literal("on")
                                .executes(SponsorTrimTrail::enableTrail))
                        .then(Commands.literal("off")
                                .executes(SponsorTrimTrail::disableTrail))
                        .then(Commands.literal("toggle")
                                .executes(SponsorTrimTrail::toggleTrail)))
        );

        ServerTickEvents.START_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!SponsorChecker.isSponsor(player)) {
                    ENABLED_PLAYERS.remove(player.getUUID());
                    continue;
                }
                if (server.getTickCount() % 2 == 0
                        && player.isFallFlying()
                        && ENABLED_PLAYERS.contains(player.getUUID())) {
                    spawnPatternTrail(player);
                }
            }
        });
    }

    /** Викликається при закінченні спонсорки */
    public static void disableForPlayer(UUID uuid) {
        ENABLED_PLAYERS.remove(uuid);
    }

    // ── Commands ──────────────────────────────────────────────────────────────

    private static int sendHelp(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§6--- [ TrimTrail Help ] ---\n" +
                        "§7Залишаєш слід із міні-блоків під час польоту на §eельтрі§7.\n" +
                        "§7Колір блоків відповідає §eматеріалу тріму§7 на броні,\n" +
                        "§7а форма — §eпатерну тріму§7 (coast, bolt, flow...).\n" +
                        "\n" +
                        "§eКоманди:\n" +
                        "§b/trimTrail on     §7— увімкнути трейл\n" +
                        "§b/trimTrail off    §7— вимкнути трейл\n" +
                        "§b/trimTrail toggle §7— перемикач вкл/викл\n" +
                        "§b/trimTrail help   §7— ця довідка\n" +
                        "\n" +
                        "§7За замовчуванням: §cвимкнено§7.\n" +
                        "§7Потрібно: §eельтра §7+ §eброня з трімом§7."
        ), false);
        return 1;
    }

    private static int enableTrail(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = ctx.getSource().getPlayer();
        if (p == null) return 0;

        if (!SponsorChecker.isSponsor(p)) {
            ctx.getSource().sendFailure(Component.literal("§cЦя функція тільки для спонсорів!"));
            return 0;
        }

        ENABLED_PLAYERS.add(p.getUUID());
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§aТрім-трейл §2увімкнено§a!\n" +
                        "§7Надягни ельтру та броню з трімом і злети."
        ), false);
        return 1;
    }

    private static int disableTrail(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = ctx.getSource().getPlayer();
        if (p == null) return 0;

        ENABLED_PLAYERS.remove(p.getUUID());
        ctx.getSource().sendSuccess(() -> Component.literal("§6Трім-трейл §6вимкнено§6."), false);
        return 1;
    }

    private static int toggleTrail(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer p = ctx.getSource().getPlayer();
        if (p == null) return 0;

        if (!SponsorChecker.isSponsor(p)) {
            ctx.getSource().sendFailure(Component.literal("§cЦя функція тільки для спонсорів!"));
            return 0;
        }

        if (ENABLED_PLAYERS.contains(p.getUUID())) {
            ENABLED_PLAYERS.remove(p.getUUID());
            ctx.getSource().sendSuccess(() -> Component.literal("§6Трім-трейл вимкнено."), false);
        } else {
            ENABLED_PLAYERS.add(p.getUUID());
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "§aТрім-трейл увімкнено!\n§7Надягни ельтру та броню з трімом і злети."
            ), false);
        }
        return 1;
    }

    // ── Trail logic ───────────────────────────────────────────────────────────

    private static void spawnPatternTrail(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) return;

        ItemStack chestStack = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chestStack.isEmpty()) return;

        ArmorTrim trim = chestStack.get(DataComponents.TRIM);
        if (trim == null) return;

        String materialId = trim.material().unwrapKey().map(k -> k.location().getPath()).orElse("iron");
        String patternId  = trim.pattern().unwrapKey().map(k -> k.location().getPath()).orElse("coast");

        drawPatternShape(player, serverLevel, patternId, materialId, Math.toRadians(player.yBodyRot));
    }

    private static void drawPatternShape(ServerPlayer player, ServerLevel level,
                                         String pattern, String material, double yaw) {
        int[] rgb = MATERIAL_COLORS.getOrDefault(material, new int[]{200, 200, 200});

        // DustParticleOptions приймає int у форматі 0xRRGGBB та float розмір
        int color = (rgb[0] << 16) | (rgb[1] << 8) | rgb[2];
        var particle = new net.minecraft.core.particles.DustParticleOptions(color, 0.6f);

        int points = 12;
        for (int i = 0; i < points; i++) {
            double t = (double) i / (points - 1);

            // Рахуємо ОДИН РАЗ, без side
            double xAbs, yRel;
            switch (pattern) {
                case "coast"     -> { xAbs = 0.3 + t * 0.8;                        yRel = 0.7 - (t * 0.4); }
                case "sentry"    -> { xAbs = 0.4 + t * 0.6;                        yRel = 0.8 - (t * 0.5) + (i % 2 == 0 ? 0.05 : -0.05); }
                case "dune"      -> { xAbs = 0.2 + Math.sin(t * Math.PI) * 0.7;    yRel = 0.9 - t * 0.7; }
                case "wild"      -> { xAbs = 0.3 + t * 0.7;                        yRel = 0.6 + (i % 2 == 0 ? 0.15 : -0.15); }
                case "ward"      -> { xAbs = 0.4 + (t > 0.5 ? 0.2 : 0);           yRel = 0.3 + t * 0.6; }
                case "eye"       -> { double a = t * Math.PI * 2; xAbs = 0.5 + Math.cos(a) * 0.2; yRel = 0.6 + Math.sin(a) * 0.2; }
                case "vex"       -> { xAbs = 0.2 + t * 0.9;                        yRel = 0.2 + (t * t * 0.8); }
                case "tide"      -> { xAbs = 0.3 + t * 0.8;                        yRel = 0.5 + Math.sin(t * 10) * 0.15; }
                case "snout"     -> { xAbs = 0.6;                                   yRel = 0.2 + t * 0.8; }
                case "rib"       -> { xAbs = 0.3 + (i % 3 == 0 ? 0.5 : 0.1);      yRel = 0.9 - t * 0.8; }
                case "wayfinder" -> { xAbs = 0.1 + t * 1.1;                        yRel = 0.5; }
                case "shaper"    -> { xAbs = 0.2 + t * 0.9;                        yRel = 0.1 + (Math.abs(Math.sin(t * 6)) * 0.5); }
                case "silence"   -> { xAbs = 0.1 + t * 1.0;                        yRel = 0.1 + Math.pow(t, 0.5) * 0.9; }
                case "raiser"    -> { xAbs = 0.3 + t * 0.5;                        yRel = 0.1 + t * 0.9; }
                case "host"      -> { xAbs = 0.5 + Math.sin(t * 3) * 0.2;         yRel = 0.2 + t * 0.7; }
                case "spire"     -> { xAbs = 0.1 + t * 0.4;                        yRel = 0.1 + t * 1.1; }
                case "bolt"      -> { xAbs = 0.2 + t * 0.8;                        yRel = 0.9 - (t * 0.7) + (i % 2 == 0 ? 0.2 : 0); }
                case "flow"      -> { xAbs = 0.3 + Math.cos(t * 5) * 0.3;         yRel = 0.2 + t * 0.7; }
                default          -> { xAbs = 0.4 + t * 0.6;                        yRel = 0.6 - (t * 0.3); }
            }

            // Cos/sin теж рахуємо ОДИН РАЗ на точку, а не двічі
            double cosYaw = Math.cos(yaw);
            double sinYaw = Math.sin(yaw);
            double baseX = player.getX() - (xAbs * cosYaw);
            double baseZ = player.getZ() - (xAbs * sinYaw);
            double py    = player.getY() + 1.0 + yRel;

            // Два виклики з +xAbs і -xAbs замість двох окремих ітерацій
            level.sendParticles(particle, false, false, baseX, py, baseZ, 1, 0.0, 0.0, 0.0, 0.0);
            level.sendParticles(particle, false, false,
                    player.getX() + (xAbs * cosYaw),
                    py,
                    player.getZ() + (xAbs * sinYaw),
                    1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    // ── Material blocks ───────────────────────────────────────────────────────

    private static void initializeMaterialColors() {
        MATERIAL_COLORS.put("quartz",              new int[]{255, 245, 235});
        MATERIAL_COLORS.put("iron",                new int[]{210, 210, 210});
        MATERIAL_COLORS.put("gold",                new int[]{255, 210, 50});
        MATERIAL_COLORS.put("diamond",             new int[]{80, 220, 220});
        MATERIAL_COLORS.put("netherite",           new int[]{80, 70, 80});
        MATERIAL_COLORS.put("redstone",            new int[]{220, 30, 30});
        MATERIAL_COLORS.put("copper",              new int[]{200, 120, 80});
        MATERIAL_COLORS.put("emerald",             new int[]{50, 200, 80});
        MATERIAL_COLORS.put("lapis",               new int[]{30, 80, 200});
        MATERIAL_COLORS.put("amethyst",            new int[]{170, 100, 220});
        MATERIAL_COLORS.put("resin",               new int[]{220, 130, 40});   // ORANGE_CONCRETE
        MATERIAL_COLORS.put("armadillo_scute",     new int[]{160, 100, 70});   // TERRACOTTA
        MATERIAL_COLORS.put("blaze_rod",           new int[]{255, 180, 20});   // GOLD_BLOCK
        MATERIAL_COLORS.put("bone",                new int[]{230, 225, 195});   // BONE_BLOCK
        MATERIAL_COLORS.put("breeze_rod",          new int[]{100, 200, 255});   // LIGHT_BLUE_STAINED_GLASS
        MATERIAL_COLORS.put("coal",                new int[]{50, 50, 50});      // COAL_BLOCK
        MATERIAL_COLORS.put("dragon_breath",       new int[]{180, 50, 200});    // MAGENTA_CONCRETE
        MATERIAL_COLORS.put("echo_shard",          new int[]{20, 20, 60});      // OBSIDIAN
        MATERIAL_COLORS.put("end_crystal",         new int[]{220, 220, 180});   // END_STONE
        MATERIAL_COLORS.put("ender_pearl",         new int[]{40, 160, 120});    // WARPED_WART_BLOCK
        MATERIAL_COLORS.put("experience_bottle",   new int[]{100, 220, 60});    // LIME_STAINED_GLASS
        MATERIAL_COLORS.put("fire_charge",         new int[]{200, 60, 20});     // MAGMA_BLOCK
        MATERIAL_COLORS.put("glow_ink",            new int[]{0, 200, 200});     // CYAN_STAINED_GLASS
        MATERIAL_COLORS.put("glow_ink_emissive",   new int[]{0, 220, 220});     // CYAN_STAINED_GLASS
        MATERIAL_COLORS.put("glowstone",           new int[]{255, 200, 80});    // GLOWSTONE
        MATERIAL_COLORS.put("gunpowder",           new int[]{100, 100, 100});   // GRAY_CONCRETE
        MATERIAL_COLORS.put("heart_of_the_sea",    new int[]{20, 80, 220});     // BLUE_STAINED_GLASS
        MATERIAL_COLORS.put("honeycomb",           new int[]{230, 160, 30});    // HONEYCOMB_BLOCK
        MATERIAL_COLORS.put("leather",             new int[]{120, 70, 40});     // BROWN_CONCRETE
        MATERIAL_COLORS.put("nautilus",            new int[]{220, 220, 215});   // CALCITE
        MATERIAL_COLORS.put("nether_brick",        new int[]{60, 20, 20});      // NETHER_BRICKS
        MATERIAL_COLORS.put("nether_star",         new int[]{240, 240, 200});   // SEA_LANTERN
        MATERIAL_COLORS.put("netherite_scrap",     new int[]{90, 60, 50});      // ANCIENT_DEBRIS
        MATERIAL_COLORS.put("phantom_membrane",    new int[]{200, 220, 200});   // WHITE_STAINED_GLASS
        MATERIAL_COLORS.put("prismarine",          new int[]{80, 180, 160});    // PRISMARINE
        MATERIAL_COLORS.put("prismarine_crystals", new int[]{180, 230, 220});   // SEA_LANTERN
        MATERIAL_COLORS.put("purpur",              new int[]{160, 80, 160});    // PURPUR_BLOCK
        MATERIAL_COLORS.put("rabbit_hide",         new int[]{150, 110, 70});    // BROWN_WOOL
        MATERIAL_COLORS.put("slime",               new int[]{100, 200, 80});    // SLIME_BLOCK
        MATERIAL_COLORS.put("turtle_scute",        new int[]{60, 160, 60});     // GREEN_CONCRETE
    }
}