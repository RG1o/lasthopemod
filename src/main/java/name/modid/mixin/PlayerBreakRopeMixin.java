package name.modid.mixin;

import name.modid.binding.RopeBindingLogic;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Мішина для обробки натиску ЛКМ на зв'язаного гравця для розривання мотузки
 */
@Mixin(Player.class)
public class PlayerBreakRopeMixin {

    @Inject(at = @At("HEAD"), method = "tick")
    private void onPlayerTick(CallbackInfo ci) {
        Player player = (Player) (Object) this;

        // Логіка утримання ЛКМ тепер обробляється через AttackEntityCallback та LeftMouseButtonHandler
        // Цей мікс більше не потрібен для обробки натиску ЛКМ
    }
}



