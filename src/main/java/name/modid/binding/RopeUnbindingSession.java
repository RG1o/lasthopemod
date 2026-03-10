package name.modid.binding;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Зберігає інформацію про гравця, який розв'язує іншого гравця
 */
public class RopeUnbindingSession {
    public Player unbinder;
    public Player target;
    public Vec3 unbinderStartPos;
    public Vec3 targetStartPos;
    public int unbindingTicks = 0;
    public final int UNBINDING_DURATION_TICKS = 200; // 10 секунд * 20 тіків
    public final int MAX_DISTANCE = 2; // Максимальна відстань для розв'язування

    public RopeUnbindingSession(Player unbinder, Player target) {
        this.unbinder = unbinder;
        this.target = target;
        this.unbinderStartPos = unbinder.position();
        this.targetStartPos = target.position();
    }

    /**
     * Перевіряємо чи гравці занадто далеко один від одного
     */
    public boolean isTooFar() {
        if (unbinder == null || unbinder.isRemoved() || target == null || target.isRemoved()) {
            return true;
        }
        return unbinder.distanceTo(target) > MAX_DISTANCE;
    }

    /**
     * Перевіряємо чи розв'язування завершено
     */
    public boolean isUnbindingComplete() {
        return unbindingTicks >= UNBINDING_DURATION_TICKS;
    }
}
