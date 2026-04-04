package name.modid.sponsor;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class NickManager {
    private static final Pattern HEX_PATTERN = Pattern.compile("#[a-fA-F0-9]{6}");
    private static final Map<UUID, Component> customNicks = new HashMap<>();
    private static final Set<UUID> OPEN_MENUS = new HashSet<>();

    public static Component getNick(UUID uuid) { return customNicks.get(uuid); }

    public static boolean isMenuOpen(ServerPlayer player) {
        return OPEN_MENUS.contains(player.getUUID());
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(Commands.literal("nick")
                        .requires(source -> source.hasPermission(0))
                        .executes(NickManager::sendHelp)
                        .then(Commands.literal("help").executes(NickManager::sendHelp))
                        .then(Commands.literal("reset").executes(NickManager::resetNick))
                        .then(Commands.literal("select").executes(NickManager::openPresetsMenuCmd))
                        .then(Commands.argument("content", StringArgumentType.greedyString())
                                .executes(NickManager::setCustomNick))
                )
        );
    }

    public static void clearNick(ServerPlayer player) {
        if (!customNicks.containsKey(player.getUUID())) return;
        customNicks.remove(player.getUUID());
        player.setCustomName(null);
        broadcastNameUpdate(player);
        player.sendSystemMessage(Component.literal("§7Нік скинуто (спонсорство закінчилось)."));
    }

    private static int sendHelp(CommandContext<CommandSourceStack> ctx) {
        ctx.getSource().sendSuccess(() -> Component.literal(
                "§6--- [ Nick / Кольоровий нік ] ---\n" +
                        "§7Встанови собі кольоровий нікнейм.\n" +
                        "§7Підтримує HEX-кольори та §-коди.\n" +
                        "\n" +
                        "§eКоманди:\n" +
                        "§b/nick <текст>   §7— встановити нік\n" +
                        "§b/nick select   §7— меню готових стилів\n" +
                        "§b/nick reset     §7— скинути нік\n" +
                        "§b/nick help      §7— ця довідка\n" +
                        "\n" +
                        "§6Приклади:\n" +
                        "§7- Весь HEX:   §b/nick #FFD700Король\n" +
                        "§7- §-коди:     §b/nick &aG&be&cd\n" +
                        "§7- Мікс:       §b/nick #FF0000A#00FF00B"
        ), false);
        return 1;
    }

    private static int openPresetsMenuCmd(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (!SponsorChecker.isSponsor(player)) {
            ctx.getSource().sendFailure(Component.literal("§cТільки для спонсорів!"));
            return 0;
        }
        openPresetsMenu(player);
        return 1;
    }

    public static void openPresetsMenu(ServerPlayer player) {
        OPEN_MENUS.add(player.getUUID());
        player.openMenu(new SimpleMenuProvider(
                (id, playerInv, p) -> {
                    ChestMenu menu = ChestMenu.oneRow(id, playerInv);
                    fillMenu(menu);
                    return menu;
                },
                Component.literal("§6✦ §eСтилі ніку")
        ));
    }

    private static void fillMenu(ChestMenu menu) {
        // 0: Rainbow
        ItemStack rainbow = new ItemStack(Items.FIREWORK_ROCKET);
        rainbow.set(DataComponents.CUSTOM_NAME, Component.literal("§c§lR§6§la§e§li§a§ln§b§lb§9§lo§d§lw"));
        rainbow.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("§7Райдужний стиль"), Component.literal("§eКлікни щоб застосувати"))));
        menu.getContainer().setItem(0, rainbow);

        // 1: Gold
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        gold.set(DataComponents.CUSTOM_NAME, Component.literal("§6§lЗолотий"));
        gold.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("§7Золотий стиль"), Component.literal("§eКлікни щоб застосувати"))));
        menu.getContainer().setItem(1, gold);

        // 2: Dark Red
        ItemStack darkRed = new ItemStack(Items.REDSTONE);
        darkRed.set(DataComponents.CUSTOM_NAME, Component.literal("§4§lТемно-червоний"));
        darkRed.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("§7Бордовий стиль"), Component.literal("§eКлікни щоб застосувати"))));
        menu.getContainer().setItem(2, darkRed);

        // 3: Aqua
        ItemStack aqua = new ItemStack(Items.PRISMARINE_SHARD);
        aqua.set(DataComponents.CUSTOM_NAME, Component.literal("§b§lАква"));
        aqua.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("§7Блакитний стиль"), Component.literal("§eКлікни щоб застосувати"))));
        menu.getContainer().setItem(3, aqua);

        // 4: Green
        ItemStack green = new ItemStack(Items.LIME_DYE);
        green.set(DataComponents.CUSTOM_NAME, Component.literal("§a§lЗелений"));
        green.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("§7Зелений стиль"), Component.literal("§eКлікни щоб застосувати"))));
        menu.getContainer().setItem(4, green);

        // 8: Reset
        ItemStack reset = new ItemStack(Items.BARRIER);
        reset.set(DataComponents.CUSTOM_NAME, Component.literal("§cСкинути нік"));
        reset.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("§7Повернути стандартний нік"))));
        menu.getContainer().setItem(8, reset);

        // Філлер
        ItemStack filler = new ItemStack(Items.GRAY_STAINED_GLASS_PANE);
        filler.set(DataComponents.CUSTOM_NAME, Component.literal(""));
        for (int i = 0; i < 9; i++)
            if (menu.getContainer().getItem(i).isEmpty())
                menu.getContainer().setItem(i, filler.copy());
    }

    public static void handleMenuClick(ServerPlayer player, int slot) {
        OPEN_MENUS.remove(player.getUUID());
        player.closeContainer();
        String name = player.getScoreboardName();
        switch (slot) {
            case 0 -> { applyNick(player, createRainbowText(name)); player.sendSystemMessage(Component.literal("§aРайдужний стиль!")); }
            case 1 -> { applyNick(player, parseColorCodes("#FFD700" + name)); player.sendSystemMessage(Component.literal("§6Золотий стиль!")); }
            case 2 -> { applyNick(player, parseColorCodes("#8B0000" + name)); player.sendSystemMessage(Component.literal("§4Бордовий стиль!")); }
            case 3 -> { applyNick(player, parseColorCodes("#00FFFF" + name)); player.sendSystemMessage(Component.literal("§bАква стиль!")); }
            case 4 -> { applyNick(player, parseColorCodes("#00FF00" + name)); player.sendSystemMessage(Component.literal("§aЗелений стиль!")); }
            case 8 -> { customNicks.remove(player.getUUID()); player.setCustomName(null); broadcastNameUpdate(player); player.sendSystemMessage(Component.literal("§6Нік скинуто.")); }
        }
    }

    private static void applyNick(ServerPlayer player, Component nick) {
        customNicks.put(player.getUUID(), nick);
        player.setCustomName(nick);
        player.setCustomNameVisible(true);
        broadcastNameUpdate(player);
    }

    private static void broadcastNameUpdate(ServerPlayer player) {
        player.level().getServer().getPlayerList().broadcastAll(
                new ClientboundPlayerInfoUpdatePacket(
                        EnumSet.of(ClientboundPlayerInfoUpdatePacket.Action.UPDATE_DISPLAY_NAME),
                        List.of(player)
                )
        );
    }

    private static int setCustomNick(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        if (!SponsorChecker.isSponsor(player)) {
            ctx.getSource().sendFailure(Component.literal("§cТільки для спонсорів!"));
            return 0;
        }
        applyNick(player, parseColorCodes(StringArgumentType.getString(ctx, "content")));
        ctx.getSource().sendSuccess(() -> Component.literal("§aНік змінено!"), false);
        return 1;
    }

    private static int resetNick(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayer();
        if (player == null) return 0;
        customNicks.remove(player.getUUID());
        player.setCustomName(null);
        broadcastNameUpdate(player);
        ctx.getSource().sendSuccess(() -> Component.literal("§6Нік скинуто."), false);
        return 1;
    }

    private static Component createRainbowText(String text) {
        MutableComponent root = Component.empty();
        String[] colors = {"#FF0000","#FF7F00","#FFFF00","#00FF00","#0000FF","#4B0082","#8B00FF"};
        for (int i = 0; i < text.length(); i++) {
            String c = colors[i % colors.length];
            root.append(Component.literal(String.valueOf(text.charAt(i)))
                    .withStyle(s -> s.withColor(TextColor.parseColor(c).getOrThrow())));
        }
        return root;
    }

    private static Component parseColorCodes(String text) {
        String prepared = text.replace("&", "§");
        MutableComponent root = Component.empty();
        Matcher matcher = HEX_PATTERN.matcher(prepared);
        int lastEnd = 0;
        while (matcher.find()) {
            root.append(Component.literal(prepared.substring(lastEnd, matcher.start())));
            String colorCode = matcher.group();
            int end = prepared.length();
            int nx = prepared.indexOf("#", matcher.end()), nl = prepared.indexOf("§", matcher.end());
            if (nx != -1) end = Math.min(end, nx);
            if (nl != -1) end = Math.min(end, nl);
            root.append(Component.literal(prepared.substring(matcher.end(), end))
                    .withStyle(s -> s.withColor(TextColor.parseColor(colorCode).getOrThrow())));
            lastEnd = end;
        }
        if (lastEnd < prepared.length()) root.append(Component.literal(prepared.substring(lastEnd)));
        return root;
    }
}