package name.modid.binding;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;

import java.util.*;

/**
 * Основна логіка для зв'язування гравців мотузкою
 */
public class RopeBindingLogic {
    private static final Map<Player, RopeBindingSession> activeBindings = new HashMap<>();
    private static final Map<Player, RopeUnbindingSession> activeUnbindings = new HashMap<>();
    private static final Map<Player, BoundPlayerData> boundPlayers = new HashMap<>();
    private static final Map<Player, Integer> playerClickTicks = new HashMap<>(); // Відслідковуємо тривалість ЛКМ
    private static final Map<Player, Boolean> playerHoldingLeftMouse = new HashMap<>(); // Для утримання ЛКМ
    private static boolean initialized = false;
    private static int tickCounter = 0;
    private static final int TICK_INTERVAL = 3;

    public static void init() {
        if (initialized) return;
        initialized = true;

        // Реєструємо обмеження для зв'язаних гравців
        BoundPlayerRestrictions.register();

        // Реєструємо обробник кліків на зв'язаних гравців
        BoundPlayerClickHandler.register();

        // Реєструємо обробник утримання ЛКМ
        LeftMouseButtonHandler.register();

        // Реєструємо тік для обновлення логіки зв'язування
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter >= TICK_INTERVAL) {
                tickCounter = 0;
                tick();
            }
        });
    }

    /**
     * Починаємо процес зв'язування
     */
    public static void startBinding(Player binder) {
        List<Player> players = new ArrayList<>();
        for (Player p : binder.level().players()) {
            if (p == binder) continue;
            if (binder.distanceTo(p) > 2) continue;
            players.add(p);
        }
        if (players.isEmpty()) {
            sendActionBar(binder, Component.literal("§4Немає гравця для зв'язування!"));
            return;
        }
        Player target = players.get(0);

        if (boundPlayers.containsKey(target)) {
            sendActionBar(binder, Component.literal("§4Гравець вже зв'язаний!"));
            return;
        }

        if (activeBindings.values().stream().anyMatch(s -> s.target == target)) {
            sendActionBar(binder, Component.literal("§4Зв'язування вже активне!"));
            return;
        }

        // Знімаємо durability з мотузки у руці, але НЕ для latex_rope
        ItemStack mainHand = binder.getMainHandItem();
        int bindingDurationTicks;
        if (mainHand.getItem().getDescriptionId().contains("latex_rope")) {
            bindingDurationTicks = 140; // 7 секунд для latex_rope
        } else {
            bindingDurationTicks = 600; // 30 секунд для звичайної rope
        }
        if (mainHand.getItem().getDescriptionId().contains("rope") && !mainHand.getItem().getDescriptionId().contains("latex")) {
            mainHand.setDamageValue(mainHand.getDamageValue() + 1);
            if (mainHand.getDamageValue() >= mainHand.getMaxDamage()) {
                mainHand.shrink(1);
            }
        }

        RopeBindingSession session = new RopeBindingSession(binder, target, bindingDurationTicks);
        activeBindings.put(binder, session);
        sendActionBar(binder, Component.literal("§2Почато зв'язування!"));
    }

    /**
     * Починаємо процес розв'язування
     */
    public static void startUnbinding(Player unbinder, Player target) {
        if (!boundPlayers.containsKey(target)) {
            sendActionBar(unbinder, Component.literal("§4Гравець не зв'язаний!"));
            return;
        }

        if (activeUnbindings.values().stream().anyMatch(s -> s.target == target)) {
            sendActionBar(unbinder, Component.literal("§4Розв'язування вже активне!"));
            return;
        }

        RopeUnbindingSession session = new RopeUnbindingSession(unbinder, target);
        activeUnbindings.put(unbinder, session);
        sendActionBar(unbinder, Component.literal("§2Почато розв'язування!"));
    }

    /**
     * Починаємо процес самостійного розв'язування
     */
    public static void startSelfUnbinding(Player player) {
        BoundPlayerData data = boundPlayers.get(player);
        if (data != null && data.selfUnbindingTicks == 0) {
            data.selfUnbindingTicks = 1; // Починаємо з 1
            sendActionBar(player, Component.literal("§2Почато самостійне розв'язування! 0%"));
            // Додаємо ефект світіння
            player.addEffect(new MobEffectInstance(MobEffects.GLOWING, Integer.MAX_VALUE, 0, false, false));
        }
    }

    /**
     * Тікуємо всі активні сесії зв'язування
     */
    private static void tick() {
        // Перевіряємо стан утримання ЛКМ для всіх гравців
        if (!boundPlayers.isEmpty()) {
            for (Player player : new ArrayList<>(boundPlayers.keySet())) {
                LeftMouseButtonHandler.checkIfPlayerIsAttacking(player);
            }
        }

        // Оновлюємо активні сесії зв'язування
        Iterator<Map.Entry<Player, RopeBindingSession>> bindingIterator = activeBindings.entrySet().iterator();
        while (bindingIterator.hasNext()) {
            Map.Entry<Player, RopeBindingSession> entry = bindingIterator.next();
            Player binder = entry.getKey();
            RopeBindingSession session = entry.getValue();

            // Видаляємо якщо бувса опустила мотузку або мета зникла
            if (binder.isRemoved() || session.target.isRemoved()) {
                bindingIterator.remove();
                continue;
            }

            // Перевіряємо чи мета рушилась
            double distance = Math.sqrt(
                Math.pow(session.target.getX() - session.targetStartPos.x, 2) +
                Math.pow(session.target.getY() - session.targetStartPos.y, 2) +
                Math.pow(session.target.getZ() - session.targetStartPos.z, 2)
            );
            if (distance > 0.1) {
                // Мета рушилась - процес переривається, мотузка ламається
                damageRope(binder);
                bindingIterator.remove();
                sendActionBar(session.target, Component.literal("§4Зв'язування переривано!"));
                continue;
            }

            // Перевіряємо чи бувса занадто далеко
            if (session.isTooFar()) {
                damageRope(binder);
                bindingIterator.remove();
                sendActionBar(binder, Component.literal("§4Занадто далеко!"));
                sendActionBar(session.target, Component.literal("§4Зв'язування переривано!"));
                continue;
            }


            // Оновлюємо прогрес
            session.bindingTicks++;
            updateActionBar(binder, session);

            // Додаємо віньєтку та повідомлення для мети
            sendVignette(session.target, session.bindingTicks, session.BINDING_DURATION_TICKS);
            updateTargetActionBar(session.target, session);

            // Зв'язування завершено
            if (session.isBindingComplete()) {
                bindBoundPlayer(session.target);
                bindingIterator.remove();
                sendActionBar(binder, Component.literal("§2Успішно!"));
                sendActionBar(session.target, Component.literal("§4Ви зв'язані!"));
            }
        }

        // Оновлюємо зв'язаних гравців
        Iterator<Map.Entry<Player, BoundPlayerData>> boundIterator = boundPlayers.entrySet().iterator();
        while (boundIterator.hasNext()) {
            Map.Entry<Player, BoundPlayerData> entry = boundIterator.next();
            Player boundPlayer = entry.getKey();
            BoundPlayerData data = entry.getValue();

            if (boundPlayer.isRemoved()) {
                BoundPlayerClickHandler.cleanup(boundPlayer);
                boundIterator.remove();
                continue;
            }

            // Перевіряємо чи гравець рушився
            if (data.hasMoved()) {
                // Гравець рушився - переривання розривання/розв'язування тільки якщо вони були активні
                boolean wasActive = data.breakingTicks > 0 || data.selfUnbindingTicks > 0;
                data.breakingTicks = 0;
                data.selfUnbindingTicks = 0; // Також скидаємо самостійне розв'язування
                boundPlayer.removeEffect(MobEffects.GLOWING); // Знімаємо ефект світіння
                if (wasActive) {
                    sendActionBar(boundPlayer, Component.literal("§4Процес скинено!"));
                }
                data.updatePosition(); // Оновлюємо позицію для наступної перевірки
                continue;
            }

            // Перевіряємо чи самостійне розв'язування завершено (ДО оновлення лічильника)
            // Час розв'язування залежить від наявності Cutter (25 сек) або без (45 сек)
            boolean hasCutterForCompletion = boundPlayer.getMainHandItem().getItem() == name.modid.LastHope.CUTTER ||
                                             boundPlayer.getOffhandItem().getItem() == name.modid.LastHope.CUTTER;
            int requiredTicks = hasCutterForCompletion ? 500 : 900; // 25 сек (500) з Cutter, 45 сек (900) без

            if (data.selfUnbindingTicks >= requiredTicks && data.selfUnbindingTicks > 0) {
                unbindPlayer(boundPlayer);
                BoundPlayerClickHandler.cleanup(boundPlayer);
                boundIterator.remove();
                String message = hasCutterForCompletion ?
                    "§2Ви самостійно розв'язались!" :
                    "§2Ви самостійно розв'язались!";
                sendActionBar(boundPlayer, Component.literal(message));
                continue;
            }

            // Оновлюємо прогрес самостійного розв'язування
            if (data.selfUnbindingTicks > 0) {
                data.selfUnbindingTicks++;
                updateSelfUnbindingActionBar(boundPlayer, data);
            }

            // Оновлюємо прогрес розривання під час утримання ЛКМ
            updateBreakProgress(boundPlayer);

            // Перевіряємо, чи гравець припинив натисок ЛКМ
            int currentTick = (int) boundPlayer.level().getGameTime();
            if (currentTick - data.lastClickedTick > data.CLICK_TIMEOUT) {
                // Гравець припинив натисок - обнулюємо прогрес
                if (data.breakingTicks > 0) {
                    data.breakingTicks = 0;
                    sendActionBar(boundPlayer, Component.literal("§4Процес скинено!"));
                }
            }

            // Показуємо прогрес розривання, якщо він > 0
            if (data.breakingTicks > 0) {
                updateBoundPlayerActionBar(boundPlayer, data);
            }

            if (data.isBindingComplete()) {
                // Мотузка розірвана - звільнення гравця
                unbindPlayer(boundPlayer);
                BoundPlayerClickHandler.cleanup(boundPlayer);
                boundIterator.remove();
                sendActionBar(boundPlayer, Component.literal("§2Ви звільнені!"));
            }
        }

        // Оновлюємо активні сесії розв'язування
        Iterator<Map.Entry<Player, RopeUnbindingSession>> unbindingIterator = activeUnbindings.entrySet().iterator();
        while (unbindingIterator.hasNext()) {
            Map.Entry<Player, RopeUnbindingSession> entry = unbindingIterator.next();
            Player unbinder = entry.getKey();
            RopeUnbindingSession session = entry.getValue();

            // Видаляємо якщо гравці зникли
            if (unbinder.isRemoved() || session.target.isRemoved()) {
                unbindingIterator.remove();
                continue;
            }

            double dx = session.target.getX() - session.targetStartPos.x;
            double dy = session.target.getY() - session.targetStartPos.y;
            double dz = session.target.getZ() - session.targetStartPos.z;
            double distanceSq = dx * dx + dy * dy + dz * dz;
            if (distanceSq > 0.01) {
                damageRope(unbinder);        // ← unbinder (правильна змінна цього циклу)
                unbindingIterator.remove();  // ← unbindingIterator (правильний ітератор)
                sendActionBar(session.target, Component.literal("§4Розв'язування переривано!"));
                continue;
            }

            // Перевіряємо чи занадто далеко
            if (session.isTooFar()) {
                unbindingIterator.remove();
                sendActionBar(unbinder, Component.literal("§4Занадто далеко!"));
                sendActionBar(session.target, Component.literal("§4Розв'язування переривано!"));
                continue;
            }

            // Оновлюємо прогрес
            session.unbindingTicks++;
            updateUnbindingActionBars(unbinder, session.target, session);

            // Розв'язування завершено
            if (session.isUnbindingComplete()) {
                unbindPlayer(session.target);
                boundPlayers.remove(session.target);
                unbindingIterator.remove();
                sendActionBar(unbinder, Component.literal("§2Успішно розв'язано!"));
                sendActionBar(session.target, Component.literal("§2Вас розв'язали!"));
            }
        }
    }

    /**
     * Зв'язуємо гравця - додаємо ефекти та обмеження
     */
    private static void bindBoundPlayer(Player player) {
        if (!(player instanceof ServerPlayer sp)) return;

        // Додаємо ефекти
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, Integer.MAX_VALUE, 1, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, Integer.MAX_VALUE, 4, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, Integer.MAX_VALUE, 0, false, false));

        // Знімаємо елітри з chest slot, якщо вони надіті
        if (player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).getItem() == net.minecraft.world.item.Items.ELYTRA) {
            // Додаємо елітри в інвентар
            player.getInventory().add(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST));
            // Знімаємо з chest slot
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY);
        }

        // Додаємо помітку що гравець зв'язаний
        boundPlayers.put(player, new BoundPlayerData(player));
    }

    /**
     * Звільняємо зв'язаного гравця
     */
    public static void unbindPlayer(Player player) {
        // Видаляємо ефекти
        player.removeEffect(MobEffects.SLOWNESS);
        player.removeEffect(MobEffects.MINING_FATIGUE);
        player.removeEffect(MobEffects.WEAKNESS);
        player.removeEffect(MobEffects.GLOWING);

        // Скидаємо дані розв'язування
        BoundPlayerData data = boundPlayers.get(player);
        if (data != null) {
            data.selfUnbindingTicks = 0;
        }

        // НЕ видаляємо з boundPlayers тут, щоб уникнути ConcurrentModificationException
        // boundPlayers.remove(player);
    }

    /**
     * Ломаємо мотузку на 1 у гравця, але НЕ latex_rope
     */
    private static void damageRope(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.getItem().getDescriptionId().contains("rope") && !stack.getItem().getDescriptionId().contains("latex")) {
                // Для звичайної rope зменшуємо durability замість shrink
                stack.setDamageValue(stack.getDamageValue() + 1);
                if (stack.getDamageValue() >= stack.getMaxDamage()) {
                    stack.shrink(1);
                }
                break;
            }
        }
    }

    /**
     * Оновлюємо actionbar для бувси з прогресом
     */
    private static void updateActionBar(Player player, RopeBindingSession session) {
        int progress = (session.bindingTicks * 100) / session.BINDING_DURATION_TICKS;
        int filledBars = (progress * 23) / 100;
        int emptyBars = 23 - filledBars;

        StringBuilder bar = new StringBuilder();
        bar.append("§2").append(progress).append("% [");
        bar.append("§a");
        for (int i = 0; i < filledBars; i++) bar.append("|");
        bar.append("§4");
        for (int i = 0; i < emptyBars; i++) bar.append("|");
        bar.append("]");

        sendActionBar(player, Component.literal(bar.toString()));
    }

    /**
     * Оновлюємо actionbar для мети
     */
    private static void updateTargetActionBar(Player player, RopeBindingSession session) {
        sendActionBar(player, Component.literal("§4Вас з'вязують!"));
    }

    /**
     * Оновлюємо actionbar для розв'язування залізним мечем - для обох гравців з прогрес-баром
     */
    private static void updateUnbindingActionBars(Player unbinder, Player target, RopeUnbindingSession session) {
        int progress = (session.unbindingTicks * 100) / session.UNBINDING_DURATION_TICKS;
        int filledBars = (progress * 23) / 100;
        int emptyBars = 23 - filledBars;

        StringBuilder bar = new StringBuilder();
        bar.append("§2").append(progress).append("% [");
        bar.append("§a");
        for (int i = 0; i < filledBars; i++) bar.append("|");
        bar.append("§4");
        for (int i = 0; i < emptyBars; i++) bar.append("|");
        bar.append("]");

        // Показуємо обом гравцям
        sendActionBar(unbinder, Component.literal(bar.toString()));
        sendActionBar(target, Component.literal("§2Розв'язування: " + bar.toString()));
    }

    /**
     * Оновлюємо actionbar для зв'язаного гравця під час розв'язування
     */
    private static void updateUnbindingActionBar(Player player, RopeUnbindingSession session) {
        int progress = (session.unbindingTicks * 100) / session.UNBINDING_DURATION_TICKS;
        int filledBars = (progress * 23) / 100;
        int emptyBars = 23 - filledBars;

        StringBuilder bar = new StringBuilder();
        bar.append("§2").append(progress).append("% [");
        bar.append("§a");
        for (int i = 0; i < filledBars; i++) bar.append("|");
        bar.append("§4");
        for (int i = 0; i < emptyBars; i++) bar.append("|");
        bar.append("]");

        sendActionBar(player, Component.literal(bar.toString()));
    }

    /**
     * Оновлюємо actionbar для зв'язаного гравця під час розривання
     */
    private static void updateBoundPlayerActionBar(Player player, BoundPlayerData data) {
        int progress = (data.breakingTicks * 100) / data.BREAK_DURATION_TICKS;
        int filledBars = (progress * 23) / 100;
        int emptyBars = 23 - filledBars;

        StringBuilder bar = new StringBuilder();
        bar.append("§2").append(progress).append("% [");
        bar.append("§a");
        for (int i = 0; i < filledBars; i++) bar.append("|");
        bar.append("§4");
        for (int i = 0; i < emptyBars; i++) bar.append("|");
        bar.append("]");

        sendActionBar(player, Component.literal(bar.toString()));
    }

    /**
     * Оновлюємо actionbar для самостійного розв'язування
     */
    private static void updateSelfUnbindingActionBar(Player player, BoundPlayerData data) {
        // Перевіряємо, чи гравець має Cutter в руці
        boolean hasCutter = player.getMainHandItem().getItem() == name.modid.LastHope.CUTTER ||
                           player.getOffhandItem().getItem() == name.modid.LastHope.CUTTER;
        int totalTicks = hasCutter ? 500 : 900; // 25 сек з Cutter, 45 сек без

        int progress = (data.selfUnbindingTicks * 100) / totalTicks;
        int filledBars = (progress * 23) / 100;
        int emptyBars = 23 - filledBars;

        StringBuilder bar = new StringBuilder();
        bar.append("§2").append(progress).append("% [");
        bar.append("§a");
        for (int i = 0; i < filledBars; i++) bar.append("|");
        bar.append("§4");
        for (int i = 0; i < emptyBars; i++) bar.append("|");
        bar.append("]");

        sendActionBar(player, Component.literal(bar.toString()));
    }

    /**
     * Відправляємо actionbar гравцю
     */
    public static void sendActionBar(Player player, Component component) {
        if (player instanceof ServerPlayer sp && sp.connection != null) {
            sp.connection.send(new ClientboundSetActionBarTextPacket(component));
        }
    }

    /**
     * Відправляємо віньєтку гравцю (червоний оверлей)
     */
    private static void sendVignette(Player player, int currentTick, int totalTicks) {
        if (!(player instanceof ServerPlayer sp)) return;

        // Додаємо ефект ураження для віньєтки
        player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100, 0, false, false));
    }

    /**
     * Перевіряємо чи гравець зв'язаний
     */
    public static boolean isBound(Player player) {
        return boundPlayers.containsKey(player);
    }

    /**
     * Скасовуємо саморозв'язування при ударі в присяді
     */
    public static void cancelSelfUnbinding(Player player) {
        BoundPlayerData data = boundPlayers.get(player);
        if (data != null && data.selfUnbindingTicks > 0) {
            data.selfUnbindingTicks = 0;
            player.removeEffect(MobEffects.GLOWING);
            sendActionBar(player, Component.literal("§4Саморозв'язування скасовано!"));
        }
    }

    /**
     * Скидаємо прогрес розривання для зв'язаного гравця при ударі
     */
    public static void resetBoundPlayerBreakProgress(Player player) {
        BoundPlayerData data = boundPlayers.get(player);
        if (data != null) {
            data.breakingTicks = 0;
            sendActionBar(player, Component.literal("§4Процес скинено!"));
        }
    }

    /**
     * Гравець натиснув ЛКМ
     */
    public static void onLeftMouseDown(Player player) {
        BoundPlayerData data = boundPlayers.get(player);
        if (data != null) {
            playerHoldingLeftMouse.put(player, true);
            data.lastClickedTick = (int) player.level().getGameTime();
        }
    }

    /**
     * Гравець випустив ЛКМ
     */
    public static void onLeftMouseUp(Player player) {
        playerHoldingLeftMouse.put(player, false);
    }

    /**
     * Збільшуємо прогрес розривання під час утримання ЛКМ (викликається кожен тік)
     */
    public static void updateBreakProgress(Player player) {
        BoundPlayerData data = boundPlayers.get(player);
        if (data != null && playerHoldingLeftMouse.getOrDefault(player, false)) {
            // Перевіряємо чи гравець дивиться вниз (pitch близько 90 градусів)
            if (Math.abs(player.getXRot() - 90.0f) < 5.0f) { // Дозволяємо невеликий відхил
                data.breakingTicks++;
            }
        }
    }
}
