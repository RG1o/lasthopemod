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
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.entity.Display;
import net.minecraft.util.Brightness;
import org.joml.Vector3f;
import com.mojang.math.Transformation;

import java.util.*;

public class SponsorPatches {

    private static final Map<UUID, Entity> ACTIVE_PATCHES    = new HashMap<>();
    private static final Map<UUID, String> PLAYER_SETTINGS   = new HashMap<>();
    private static final Set<UUID>         OPEN_SELECT_MENUS = new HashSet<>();

    public static final String PATCH_TAG  = "is_sponsor_patch";

    private static final LinkedHashMap<String, String> TYPES = new LinkedHashMap<>();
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

        // Клік по патчу — відкрити меню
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

    public static boolean isSelectMenuOpen(ServerPlayer player) {
        return OPEN_SELECT_MENUS.contains(player.getUUID());
    }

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
            String key = entry.getKey();
            boolean active = key.equals(current);
            ItemStack stack = new ItemStack(ICONS.get(key));
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(
                    active ? "§a✔ " + entry.getValue() + " §7(активний)" : entry.getValue()));
            stack.set(DataComponents.LORE, new ItemLore(List.of(
                    Component.literal(active ? "§aЗараз активний" : "§eКлікни щоб вибрати")
            )));
            menu.getContainer().setItem(i, stack);
            i++;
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

    public static void removePatchForPlayer(UUID uuid) {
        PLAYER_SETTINGS.remove(uuid);
        removePatch(uuid);
    }

    private static void updatePatch(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        UUID uuid = player.getUUID();
        String type = PLAYER_SETTINGS.get(uuid);
        if (type == null) return;

        Entity patch = ACTIVE_PATCHES.get(uuid);
        if (patch == null || patch.isRemoved() || patch.level() != level) {
            if (patch != null) patch.discard();
            patch = createPatch(level, type);
            if (patch == null) return;
            ACTIVE_PATCHES.put(uuid, patch);
        }

        long ticks = level.getServer().getTickCount();
        float hover = (float) Math.sin(ticks * 0.08) * 0.06f;

        // Позиція біля плеча гравця
        double yawRad = Math.toRadians(player.yBodyRot - 45);
        double x = player.getX() + 0.5 * Math.sin(-yawRad);
        double z = player.getZ() + 0.5 * Math.cos(-yawRad);
        double y = player.getY() + 1.4 + hover;

        // Напрямок погляду завжди на гравця
        double dx = player.getX() - x;
        double dz = player.getZ() - z;
        float yaw = (float)(Math.toDegrees(Math.atan2(-dx, dz)));

        patch.absSnapTo(x, y, z, yaw, 0);

        // Для мобів — вимикаємо AI щотіку щоб не розбігалися
        if (patch instanceof Cat cat) {
            cat.getNavigation().stop();
            cat.setTarget(null);
        } else if (patch instanceof Wolf wolf) {
            wolf.getNavigation().stop();
            wolf.setTarget(null);
        } else if (patch instanceof Axolotl axolotl) {
            axolotl.getNavigation().stop();
        }
    }

    private static Entity createPatch(ServerLevel level, String type) {
        return switch (type) {
            case "CAT"     -> createCat(level);
            case "DOG"     -> createWolf(level);
            case "AXOLOTL" -> createAxolotl(level);
            case "SKULL"   -> createSkullDisplay(level);
            default        -> null;
        };
    }

    private static Cat createCat(ServerLevel level) {
        Cat cat = new Cat(EntityType.CAT, level);
        applyMobPatchSettings(cat);
        level.addFreshEntity(cat);
        return cat;
    }

    private static Wolf createWolf(ServerLevel level) {
        Wolf wolf = new Wolf(EntityType.WOLF, level);
        applyMobPatchSettings(wolf);
        level.addFreshEntity(wolf);
        return wolf;
    }

    private static Axolotl createAxolotl(ServerLevel level) {
        Axolotl axolotl = new Axolotl(EntityType.AXOLOTL, level);
        applyMobPatchSettings(axolotl);
        level.addFreshEntity(axolotl);
        return axolotl;
    }

    private static void applyMobPatchSettings(net.minecraft.world.entity.Mob mob) {
        mob.setNoGravity(true);
        mob.noPhysics = true;                  // без фізики — не штовхає і не блокує
        mob.setInvulnerable(true);
        mob.setSilent(true);
        mob.setBaby(true);                     // мініатюрний розмір
        mob.setNoAi(true);                     // AI повністю вимкнено
        mob.setPersistenceRequired();      // не деспавниться сам
        mob.addTag(PATCH_TAG);
    }

    private static Display.ItemDisplay createSkullDisplay(ServerLevel level) {
        Display.ItemDisplay display = new Display.ItemDisplay(EntityType.ITEM_DISPLAY, level);
        ItemStack skull = new ItemStack(Items.WITHER_SKELETON_SKULL);
        display.setItemStack(skull);
        display.setBrightnessOverride(new Brightness(15, 15));
        display.setTransformation(new Transformation(
                new Vector3f(0, 0, 0), null,
                new Vector3f(0.35f, 0.35f, 0.35f), null
        ));
        display.setNoGravity(true);
        display.noPhysics = true;
        display.addTag(PATCH_TAG);
        level.addFreshEntity(display);
        return display;
    }

    private static void removePatch(UUID uuid) {
        Entity e = ACTIVE_PATCHES.remove(uuid);
        if (e != null) e.discard();
    }
}