package name.modid.binding;

import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import java.util.HashSet;
import java.util.Set;

/**
 * Обробляє натиск ЛКМ на зв'язаного гравця
 */
public class BoundPlayerClickHandler {
    private static final Set<Player> playersHoldingClick = new HashSet<>();

    public static void register() {
        // Обробка ЛКМ на сутностях (зв'язаних гравцях)
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity instanceof Player target) {
                // Якщо гравець зв'язаний та його вдарили
                if (RopeBindingLogic.isBound(target)) {
                    // Якщо атакуючий у присяді - скасовуємо саморозв'язування БЕЗ урону
                    if (player.isShiftKeyDown()) {
                        RopeBindingLogic.cancelSelfUnbinding(target);
                        playersHoldingClick.remove(player);
                        return InteractionResult.FAIL;
                    } else {
                        // Звичайний натиск - наносимо урон та розпочинаємо розривання
                        target.hurtServer((ServerLevel) target.level(), target.damageSources().playerAttack(player), 1.0f);
                        if (!playersHoldingClick.contains(player)) {
                            playersHoldingClick.add(player);
                            RopeBindingLogic.onLeftMouseDown(player);
                        }
                        return InteractionResult.FAIL;
                    }
                }
            }

            return InteractionResult.PASS;
        });

        // Обробка ПКМ на зв'язаних гравцях для розв'язування або самостійного розв'язування
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (entity instanceof Player target) {
                // Умови для годування медом або розв'язування: присяд
                if (RopeBindingLogic.isBound(target) && player.isShiftKeyDown()) {
                    if (player.getMainHandItem().getItem() == name.modid.LastHope.HONNEY) {
                        // Годуємо зв'язаного гравця медом
                        // Видаляємо мед з руки
                        player.getMainHandItem().shrink(1);

                        // Додаємо ефекти
                        target.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1)); // Regeneration 2 for 15 seconds
                        target.addEffect(new MobEffectInstance(MobEffects.SATURATION, 40, 4)); // Saturation 5 for 2 seconds
                        target.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0)); // Resistance 1 for 10 seconds

                        // Створюємо партікли сердечок
                        for (int i = 0; i < 10; i++) {
                            double offsetX = (world.random.nextDouble() - 0.5) * 2.0;
                            double offsetY = world.random.nextDouble() * 2.0;
                            double offsetZ = (world.random.nextDouble() - 0.5) * 2.0;
                            world.addParticle(net.minecraft.core.particles.ParticleTypes.HEART,
                                target.getX() + offsetX, target.getY() + offsetY, target.getZ() + offsetZ,
                                0.0, 0.1, 0.0);
                        }

                        return InteractionResult.SUCCESS;
                    } else if (player.getMainHandItem().getItem() == name.modid.LastHope.CUTTER) {
                        RopeBindingLogic.startUnbinding(player, target);
                        return InteractionResult.SUCCESS;
                    }
                }

                // Самостійне розв'язування тепер обробляється через UseItemCallback в BoundPlayerRestrictions
            }

            return InteractionResult.PASS;
        });
    }

    /**
     * Викликається коли гравець випустив ЛКМ
     */
    public static void onMouseReleased(Player player) {
        if (playersHoldingClick.contains(player)) {
            playersHoldingClick.remove(player);
            RopeBindingLogic.onLeftMouseUp(player);
        }
    }

    /**
     * Перевіряємо чи гравець все ще тримає ЛКМ
     */
    public static boolean isPlayerHoldingClick(Player player) {
        return playersHoldingClick.contains(player);
    }

    /**
     * Очищуємо список гравців (коли вони відключаються)
     */
    public static void cleanup(Player player) {
        playersHoldingClick.remove(player);
    }
}
