package name.modid.mixin;

import name.modid.item.TrimMusicDiscItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin extends ItemCombinerMenu {

    public SmithingMenuMixin(int i, net.minecraft.world.entity.player.Inventory inventory, net.minecraft.world.inventory.ContainerLevelAccess access) {
        super(null, i, inventory, access, null);
    }

    @Inject(method = "onTake", at = @At("HEAD"))
    private void lasthope$onTakeElytra(Player player, ItemStack stack, CallbackInfo ci) {
        ItemStack resultStack = this.getSlot(3).getItem();
        ItemStack actualStack = (stack != null && !stack.isEmpty()) ? stack : resultStack;

        if (actualStack.is(Items.ELYTRA)) {
            boolean hasTrim = actualStack.getComponents().has(DataComponents.TRIM);
            boolean hasColor = actualStack.getComponents().has(DataComponents.DYED_COLOR);

            if (hasTrim || hasColor) {
                TrimMusicDiscItem.tryGiveToPlayer(player);
            }
        }
    }
}