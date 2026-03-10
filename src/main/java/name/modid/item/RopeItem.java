package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import name.modid.binding.RopeBindingLogic;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class RopeItem extends Item implements PolymerItem {
    public RopeItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        return Items.LEAD;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof net.minecraft.server.level.ServerLevel && player.isShiftKeyDown()) {
            // Починаємо логіку зв'язування
            RopeBindingLogic.startBinding(player);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}