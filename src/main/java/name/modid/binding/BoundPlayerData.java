package name.modid.binding;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Зберігає інформацію про зв'язаного гравця
 */
public class BoundPlayerData {
    public Player boundPlayer;
    public Vec3 lastPosition;
    public float lastYaw;
    public float lastPitch;
    public int breakingTicks = 0;
    public int lastClickedTick = 0; // Останній тік, коли гравець натиснув
    public final int BREAK_DURATION_TICKS = 600; // 30 секунд * 20 тіків
    public final int CLICK_TIMEOUT = 5; // Якщо не натискав 5 тіків, обнулюємо прогрес

    public int selfUnbindingTicks = 0;
    public final int SELF_UNBINDING_DURATION_TICKS = 800; // 40 секунд * 20 тіків

    public BoundPlayerData(Player player) {
        this.boundPlayer = player;
        this.lastPosition = player.position();
        this.lastYaw = player.getYRot();
        this.lastPitch = player.getXRot();
    }

    /**
     * Перевіряємо, чи гравець рухнувся
     */
    public boolean hasMoved() {
        if (boundPlayer == null || boundPlayer.isRemoved()) {
            return true;
        }

        Vec3 currentPos = boundPlayer.position();
        float currentYaw = boundPlayer.getYRot();
        float currentPitch = boundPlayer.getXRot();

        // Перевіряємо рух на більше ніж 0.1 блока
        if (currentPos.distanceTo(lastPosition) > 0.1) {
            return true;
        }

        // Не враховуємо обертання камери (yaw/pitch) для зв'язаного гравця

        return false;
    }

    /**
     * Оновлюємо останню позицію
     */
    public void updatePosition() {
        if (boundPlayer != null && !boundPlayer.isRemoved()) {
            lastPosition = boundPlayer.position();
            lastYaw = boundPlayer.getYRot();
            lastPitch = boundPlayer.getXRot();
        }
    }

    /**
     * Перевіряємо, чи звільнився гравець
     */
    public boolean isBindingComplete() {
        return breakingTicks >= BREAK_DURATION_TICKS;
    }

    /**
     * Перевіряємо, чи самостійне розв'язування завершено
     */
    public boolean isSelfUnbindingComplete() {
        return selfUnbindingTicks >= SELF_UNBINDING_DURATION_TICKS;
    }
}
