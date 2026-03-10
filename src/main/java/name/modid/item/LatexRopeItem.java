package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;
import name.modid.binding.RopeBindingLogic;

public class LatexRopeItem extends Item implements PolymerItem {
    public LatexRopeItem(Properties properties) {
        super(properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        // Клієнт побачить LEAD (повідець)
        return Items.LEAD;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level instanceof net.minecraft.server.level.ServerLevel && player.isShiftKeyDown()) {
            // Починаємо логіку зв'язування з latex_rope
            RopeBindingLogic.startBinding(player);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }
}