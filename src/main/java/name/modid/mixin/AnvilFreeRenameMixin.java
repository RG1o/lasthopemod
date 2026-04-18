package name.modid.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilMenu.class)
public abstract class AnvilFreeRenameMixin extends ItemCombinerMenu {

    @Shadow
    private DataSlot cost;

    @Shadow
    private boolean onlyRenaming;

    public AnvilFreeRenameMixin(int i, net.minecraft.world.entity.player.Inventory inventory, ContainerLevelAccess access) {
        super(null, i, inventory, access, null);
    }

    @Inject(method = "createResult", at = @At("RETURN"))
    private void lasthope$freeRename(CallbackInfo ci) {
        if (this.onlyRenaming) {
            this.cost.set(0);
        }
    }

    // Дозволяємо взяти предмет навіть якщо cost = 0
    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void lasthope$allowPickup(Player player, boolean bl, CallbackInfoReturnable<Boolean> cir) {
        if (this.onlyRenaming) {
            cir.setReturnValue(true);
        }
    }


    @Inject(method = "onTake", at = @At("HEAD"))
    private void lasthope$noExpCost(Player player, ItemStack stack, CallbackInfo ci) {
        if (this.onlyRenaming) {
            this.cost.set(0);
        }
    }
}