package name.modid.sponsor;

import name.modid.LastHope;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

import java.util.*;

public class SponsorMenuHandler {

    private static final Set<UUID>          OPEN_MENUS    = new HashSet<>();
    private static final Map<Integer, String> SLOT_COMMANDS = new LinkedHashMap<>();

    static {
        SLOT_COMMANDS.put(1,  "/trail select");
        SLOT_COMMANDS.put(3,  "/trimTrail");
        SLOT_COMMANDS.put(5,  "/hat help");
        SLOT_COMMANDS.put(7,  "/growth help");
        // слот 10 — ендер мішечок, обробляється окремо
        SLOT_COMMANDS.put(12, "/patch select");
        SLOT_COMMANDS.put(14, "/deathanim select");
        SLOT_COMMANDS.put(22, "/sponsor info");
    }

    public static boolean isOpen(ServerPlayer player) {
        return OPEN_MENUS.contains(player.getUUID());
    }

    public static void handleClick(ServerPlayer player, int slot) {
        OPEN_MENUS.remove(player.getUUID());
        player.closeContainer();

        if (slot == 10) {
            giveEnderPouch(player);
            return;
        }

        if (slot == 16) {
            giveSpecialItem(player);
            return;
        }

        String command = SLOT_COMMANDS.get(slot);
        if (command == null) return;

        if (needsArgs(command)) {
            player.sendSystemMessage(
                    Component.empty()
                            .append(Component.literal("§7Введи: "))
                            .append(
                                    Component.literal("§b" + command.trim())
                                            .withStyle(style -> style
                                                    .withClickEvent(new ClickEvent.SuggestCommand(command))
                                                    .withUnderlined(true)
                                            )
                            )
                            .append(Component.literal("§7 (клікни щоб вставити)"))
            );
        }

        if (player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            serverLevel.getServer().getCommands().performPrefixedCommand(
                    player.createCommandSourceStack(),
                    command.substring(1)
            );
        }
    }

    // ── Ендер мішечок ────────────────────────────────────────────────────────

    private static void giveEnderPouch(ServerPlayer player) {
        String name = player.getName().getString();

        if (LastHope.CONFIG.hasClaimedPouch(name)) {
            player.sendSystemMessage(Component.literal("§cВи вже отримали свій ендер мішечок!"));
            return;
        }

        ItemStack pouch = EnderPouchItem.createFor(player);

        if (player.getInventory().add(pouch)) {
            LastHope.CONFIG.setClaimedPouch(name);
            player.sendSystemMessage(Component.literal("§aВи отримали свій ендер мішечок!"));
        } else {
            player.sendSystemMessage(Component.literal("§cУ вас немає місця в інвентарі!"));
        }
    }

    // ── Спеціальний айтем ────────────────────────────────────────────────────

    private static void giveSpecialItem(ServerPlayer player) {
        String name = player.getName().getString();

        if (LastHope.CONFIG.hasClaimed(name)) {
            player.sendSystemMessage(Component.literal("§cВи вже отримали свій унікальний айтем!"));
            return;
        }

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "mob_catcher");
        Optional<Holder.Reference<Item>> holder = BuiltInRegistries.ITEM.get(id);

        if (holder.isEmpty() || holder.get().value() == Items.AIR) {
            player.sendSystemMessage(Component.literal("§cПомилка: Предмет не знайдено!"));
            return;
        }

        ItemStack specialItem = new ItemStack(holder.get().value());
        specialItem.set(DataComponents.CUSTOM_NAME, Component.literal("§6Сачок для мобів"));

        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Owner", net.minecraft.core.UUIDUtil.uuidToIntArray(player.getUUID()));
        specialItem.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));

        if (player.getInventory().add(specialItem)) {
            LastHope.CONFIG.setClaimed(name);
            player.sendSystemMessage(Component.literal("§aВи успішно отримали свій сачок!"));
            player.sendSystemMessage(Component.literal("§7(Використовуйте її на мобах, щоб зловити їх)"));
        } else {
            player.sendSystemMessage(Component.literal("§cУ вас немає місця в інвентарі!"));
        }
    }

    // ── Відкриття меню ───────────────────────────────────────────────────────

    public static void open(ServerPlayer player) {
        OPEN_MENUS.add(player.getUUID());
        player.openMenu(new SimpleMenuProvider(
                (id, playerInv, p) -> {
                    ChestMenu menu = ChestMenu.threeRows(id, playerInv);
                    fillMenu(menu);
                    return menu;
                },
                Component.literal("§6 §eСпонсорське меню")
        ));
    }

    private static boolean needsArgs(String command) {
        return command.contains("/trail") || command.contains("/growth")
                || command.contains("/patch") || command.contains("/deathanim");
    }

    private static void fillMenu(ChestMenu menu) {

        setSlot(menu, 1,
                Items.BLAZE_POWDER, "§b✦ Слід частинок",
                "§7Залишай частинки за собою",
                "§7під час руху.",
                "",
                "§eКоманда: §b/trail select",
                "§7Вимкнути: §b/trail off",
                "",
                "§aКлікни щоб відкрити меню"
        );

        setSlot(menu, 3,
                Items.ELYTRA, "§d✦ Слід тріму (Elytra)",
                "§7При польоті на ельтрі залишаєш",
                "§7слід із частинок за кольором тріму.",
                "",
                "§eКоманда: §b/trimTrail",
                "§7(перемикач вкл/викл)",
                "",
                "§aКлікни щоб увімкнути/вимкнути"
        );

        setSlot(menu, 5,
                Items.CARVED_PUMPKIN, "§a✦ Капелюх (Hat)",
                "§7Надінь будь-який предмет на голову.",
                "",
                "§7Візьми предмет у руку і введи:",
                "§eКоманда: §b/hat",
                "",
                "§aКлікни щоб виконати"
        );

        setSlot(menu, 7,
                Items.RABBIT_FOOT, "§e✦ Зміна росту",
                "§7Зміни свій ріст від §e0.4 §7до §e2.0§7.",
                "",
                "§eКоманда: §b/growth <число>",
                "§7Скинути: §b/growth reset",
                "",
                "§aКлікни щоб відкрити команду"
        );

        setSlot(menu, 10,
                Items.ENDER_CHEST, "§5✦ Ендер мішечок",
                "§7Відкрий свою ендерскриньку",
                "§7прямо з меню, де завгодно.",
                "",
                "§aКлікни щоб відкрити"
        );

        setSlot(menu, 12,
                Items.CAT_SPAWN_EGG, "§5✦ Компаньйон (Patch)",
                "§7Маленька тваринка, що літає",
                "§7біля твого плеча.",
                "",
                "§eКоманда: §b/patch select",
                "§7Типи: §bcat§7, §bdog§7, §baxolotl§7, §bskull",
                "§7Вимкнути: §b/patch off",
                "",
                "§aКлікни щоб відкрити меню"
        );

        setSlot(menu, 14,
                Items.SKELETON_SKULL, "§c✦ Анімація смерті",
                "§7Красива анімація при загибелі.",
                "",
                "§eКоманда: §b/deathanim <тип>",
                "§7Типи: §bgrave§7, §bflash§7, §bexplode§7,",
                "§7       §bsoul§7, §bshatter",
                "§7Вимкнути: §b/deathanim off",
                "",
                "§aКлікни щоб відкрити команду"
        );

        setSlot(menu, 16, LastHope.MOB_TRAP_ITEM, "§6[ ОТРИМАТИ АЙТЕМ ]",
                "§7Отримай свій унікальний спонсорський",
                "§7предмет. Доступно лише §e1 раз§7!",
                "",
                "§c⚠ Увага: §7Предмет прив'язаний до вас."
        );

        setSlot(menu, 22,
                Items.COMPASS, "§f✦ Моя спонсорка",
                "§7Переглянь інфо про своє спонсорство.",
                "",
                "§eКоманда: §b/sponsor info",
                "",
                "§aКлікни щоб переглянути"
        );

        // Філлер
        ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(""));
        for (int i = 0; i < 27; i++) {
            if (menu.getContainer().getItem(i).isEmpty())
                menu.getContainer().setItem(i, filler.copy());
        }
    }

    private static void setSlot(ChestMenu menu, int slot, Item icon,
                                String name, String... loreLines) {
        ItemStack stack = new ItemStack(icon);
        stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
        stack.set(DataComponents.LORE,
                new net.minecraft.world.item.component.ItemLore(
                        Arrays.stream(loreLines)
                                .map(Component::literal)
                                .map(c -> (Component) c)
                                .toList()
                ));
        menu.getContainer().setItem(slot, stack);
    }
}