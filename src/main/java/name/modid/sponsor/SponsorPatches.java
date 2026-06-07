package name.modid.sponsor;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.util.Brightness;
import org.joml.Vector3f;
import com.mojang.math.Transformation;

import java.util.*;

public class SponsorPatches {

    private static final Map<UUID, Entity> ACTIVE_PATCHES    = new HashMap<>();
    private static final Map<UUID, String> PLAYER_SETTINGS   = new HashMap<>();
    private static final Set<UUID>         OPEN_SELECT_MENUS = new HashSet<>();

    public static final String PATCH_TAG = "is_sponsor_patch";

    private static final Vector3f SKULL_SCALE = new Vector3f(0.35f, 0.35f, 0.35f);

    private static final LinkedHashMap<String, String>                        TYPES = new LinkedHashMap<>();
    private static final LinkedHashMap<String, net.minecraft.world.item.Item> ICONS = new LinkedHashMap<>();
    static {
        TYPES.put("CAT",     "§fКіт");
        TYPES.put("DOG",     "§fПес");
        TYPES.put("AXOLOTL", "§fАксолотль");
        TYPES.put("SKULL",   "§fЧереп");

        ICONS.put("CAT",     Items.CAT_SPAWN_EGG);
        ICONS.put("DOG",     Items.WOLF_SPAWN_EGG);
        ICONS.put("AXOLOTL", Items.AXOLOTL_SPAWN_EGG);
        ICONS.put("SKULL",   Items.WITHER_SKELETON_SKULL);
    }

    // -------------------------------------------------------------------------
    //  Реєстрація
    // -------------------------------------------------------------------------

    public static void register() {

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("patch")
                        .requires(source -> source.hasPermission(0))
                        .executes(SponsorPatches::sendHelp)
                        .then(Commands.literal("help").executes(SponsorPatches::sendHelp))
                        .then(Commands.literal("off").executes(SponsorPatches::removePatchCmd))
                        .then(Commands.literal("select").executes(SponsorPatches::openSelectMenuCmd))
                )
        );

        ServerTickEvents.START_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (!SponsorChecker.isSponsor(player)) {
                    if (PLAYER_SETTINGS.containsKey(player.getUUID()))
                        removePatchForPlayer(player.getUUID());
                    continue;
                }
                updatePatch(player);
            }
        });

        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity.getTags().contains(PATCH_TAG)) {
                if (player instanceof ServerPlayer sp && SponsorChecker.isSponsor(sp))
                    world.getServer().execute(() -> openSelectMenu(sp));
                return InteractionResult.FAIL;
            }
            return InteractionResult.PASS;
        });

        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            removePatch(handler.player.getUUID());
            OPEN_SELECT_MENUS.remove(handler.player.getUUID());
        });
    }

    // -------------------------------------------------------------------------
    //  Тік — оновлення
    // -------------------------------------------------------------------------

    private static void updatePatch(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;

        UUID   uuid = player.getUUID();
        String type = PLAYER_SETTINGS.get(uuid);
        if (type == null) return;

        Entity patch = ACTIVE_PATCHES.get(uuid);

        if (patch == null || patch.isRemoved() || patch.level() != level) {
            if (patch != null) patch.discard();
            patch = createPatch(level, player, type);
            if (patch == null) return;
            ACTIVE_PATCHES.put(uuid, patch);
        }

        // Всі типи — щотіку ставимо поруч з гравцем вручну через absSnapTo.
        // Для черепа (Display) — трохи вище, для мобів — на рівні плеча.
        positionPatch(player, patch);
    }

    private static void positionPatch(ServerPlayer player, Entity patch) {
        double yawRad = Math.toRadians(player.yBodyRot - 90.0); // було +90, треба -90
        double ox = Math.cos(yawRad) * 0.7;
        double oz = Math.sin(yawRad) * 0.7;

        double targetX = player.getX() + ox;
        double targetZ = player.getZ() + oz;
        double headY   = player.getY() + player.getBbHeight();
        double targetY = (patch instanceof Display) ? headY - 0.15 : headY - 0.4;

        if (patch instanceof net.minecraft.world.entity.Mob mob) {
            mob.setTicksFrozen(400);
            mob.setDeltaMovement(0, 0, 0);
            mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED)
                    .setBaseValue(0);
        }

        double dx = patch.getX() - targetX;
        double dy = patch.getY() - targetY;
        double dz = patch.getZ() - targetZ;

        if (dx*dx + dy*dy + dz*dz > 0.09) {
            patch.absSnapTo(targetX, targetY, targetZ, player.yBodyRot, 0);
        }
    }

    // -------------------------------------------------------------------------
    //  Фабрика entity
    // -------------------------------------------------------------------------

    private static Entity createPatch(ServerLevel level, ServerPlayer player, String type) {
        return switch (type) {
            case "CAT"     -> createCat(level);
            case "DOG"     -> createWolf(level);
            case "AXOLOTL" -> createAxolotl(level);
            case "SKULL"   -> createSkullDisplay(level, player);
            default        -> null;
        };
    }

    private static Cat createCat(ServerLevel level) {
        Cat cat = new Cat(EntityType.CAT, level);
        applyMobSettings(cat);
        level.addFreshEntity(cat);
        return cat;
    }

    private static Wolf createWolf(ServerLevel level) {
        Wolf wolf = new Wolf(EntityType.WOLF, level);
        applyMobSettings(wolf);
        level.addFreshEntity(wolf);
        return wolf;
    }

    private static Axolotl createAxolotl(ServerLevel level) {
        Axolotl axolotl = new Axolotl(EntityType.AXOLOTL, level);
        applyMobSettings(axolotl);
        level.addFreshEntity(axolotl);
        return axolotl;
    }

    private static void applyMobSettings(net.minecraft.world.entity.Mob mob) {
        mob.setBaby(true);
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.noPhysics = true;
        mob.setInvulnerable(true);
        mob.setSilent(true);
        mob.setPersistenceRequired();
        mob.addTag(PATCH_TAG);
        mob.setTicksFrozen(Integer.MAX_VALUE);
        mob.setSpeed(0);
        mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
    }

    /**
     * Череп як ItemDisplay — щотіку телепортується поруч з гравцем через absSnapTo.
     * Transformation тут не задіяна для офсету — офсет рахується вручну в positionPatch.
     */
    private static Display.ItemDisplay createSkullDisplay(ServerLevel level, ServerPlayer player) {
        Display.ItemDisplay display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
        display.setItemStack(new ItemStack(Items.WITHER_SKELETON_SKULL));
        display.setBrightnessOverride(new Brightness(15, 15));
        display.setBillboardConstraints(Display.BillboardConstraints.FIXED);
        display.setTransformation(new Transformation(
                new Vector3f(0, 0, 0), null, SKULL_SCALE, null
        ));
        display.setNoGravity(true);
        display.noPhysics = true;
        display.setInvulnerable(true);
        display.addTag(PATCH_TAG);
        display.absSnapTo(player.getX(), player.getY(), player.getZ(), 0, 0);
        level.addFreshEntity(display);
        return display;
    }

    // -------------------------------------------------------------------------
    //  Меню вибору
    // -------------------------------------------------------------------------

    public static boolean isSelectMenuOpen(ServerPlayer player) {
        return OPEN_SELECT_MENUS.contains(player.getUUID());
    }

    public static void openSelectMenu(ServerPlayer player) {
        OPEN_SELECT_MENUS.add(player.getUUID());
        player.openMenu(new SimpleMenuProvider(
                (id, playerInv, p) -> {
                    ChestMenu menu = ChestMenu.oneRow(id, playerInv);
                    fillMenu(menu, player);
                    return menu;
                },
                Component.literal("§5✦ §dВибір компаньйона")
        ));
    }

    private static void fillMenu(ChestMenu menu, ServerPlayer player) {
        String current = PLAYER_SETTINGS.getOrDefault(player.getUUID(), "");
        int i = 0;
        for (Map.Entry<String, String> entry : TYPES.entrySet()) {
            String  key    = entry.getKey();
            boolean active = key.equals(current);
            ItemStack stack = new ItemStack(ICONS.get(key));
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(
                    active ? "§a✔ " + entry.getValue() + " §7(активний)" : entry.getValue()));
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal(active ? "§aЗараз активний" : "§eКлікни щоб вибрати")
            )));
            menu.getContainer().setItem(i++, stack);
        }

        ItemStack off = new ItemStack(Items.BARRIER);
        off.set(DataComponents.CUSTOM_NAME, Component.literal("§cВимкнути"));
        off.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("§7Прибрати компаньйона"))));
        menu.getContainer().setItem(8, off);

        ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(""));
        for (int s = 0; s < 9; s++) {
            if (menu.getContainer().getItem(s).isEmpty())
                menu.getContainer().setItem(s, filler.copy());
        }
    }

    public static void handleMenuClick(ServerPlayer player, int slot) {
        OPEN_SELECT_MENUS.remove(player.getUUID());
        player.closeContainer();

        if (slot == 8) {
            PLAYER_SETTINGS.remove(player.getUUID());
            removePatch(player.getUUID());
            player.sendSystemMessage(Component.literal("§6Компаньйона прибрано."));
            return;
        }

        List<String> keys = new ArrayList<>(TYPES.keySet());
        if (slot >= 0 && slot < keys.size()) {
            String type = keys.get(slot);
            PLAYER_SETTINGS.put(player.getUUID(), type);
            removePatch(player.getUUID());
            player.sendSystemMessage(Component.literal("§aКомпаньйона змінено на: " + TYPES.get(type)));
        }
    }

    // -------------------------------------------------------------------------
    //  Утиліти
    // -------------------------------------------------------------------------

    private static int sendHelp(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§6--- [ Patch / Компаньйон ] ---\n" +
                        "§b/patch select §7— меню вибору\n" +
                        "§b/patch off    §7— прибрати\n" +
                        "§b/patch help   §7— ця довідка\n" +
                        "§7Варіанти: §bкіт, пес, аксолотль, череп"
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

    private static int removePatchCmd(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        PLAYER_SETTINGS.remove(player.getUUID());
        removePatch(player.getUUID());
        ctx.getSource().sendSuccess(() -> Component.literal("§6Компаньйона прибрано."), false);
        return 1;
    }

    public static void removePatchForPlayer(UUID uuid) {
        PLAYER_SETTINGS.remove(uuid);
        removePatch(uuid);
    }

    private static void removePatch(UUID uuid) {
        Entity e = ACTIVE_PATCHES.remove(uuid);
        if (e != null) e.discard();
    }
}