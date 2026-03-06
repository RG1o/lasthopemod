package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import xyz.nucleoid.packettweaker.PacketContext;
import org.jetbrains.annotations.Nullable;

public class TomatoItem extends Item implements PolymerItem {

    public TomatoItem(Properties properties) {
        super(properties.food(new net.minecraft.world.food.FoodProperties.Builder()
                .nutrition(4)
                .saturationModifier(0.3f)
                .build()));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (player.isShiftKeyDown()) {
            // Shift + ПКМ — кинути
            ItemStack stack = player.getItemInHand(hand);

            if (!level.isClientSide()) {
                TomatoProjectile projectile = new TomatoProjectile(level, player);
                projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 1.5F, 1.0F);
                level.addFreshEntity(projectile);

                if (!player.isCreative()) {
                    stack.shrink(1);
                }
            }
            return InteractionResult.SUCCESS;
        } else {
            // Просто ПКМ — їсти (стандартна логіка)
            return super.use(level, player, hand);
        }
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        return Items.BEETROOT;
    }

}