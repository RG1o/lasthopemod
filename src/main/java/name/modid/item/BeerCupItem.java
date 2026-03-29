package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import name.modid.LastHope;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import name.modid.block.BeerCupBlock;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class BeerCupItem extends Item implements PolymerItem {

    public static BeerCupItem register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "beer_cup");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);

        BeerCupItem item = new BeerCupItem(new Item.Properties()
                .setId(key)
                .stacksTo(64)
                .component(DataComponents.ITEM_MODEL, id)
        );

        return Registry.register(BuiltInRegistries.ITEM, key, item);
    }

    public BeerCupItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        return Items.OAK_PLANKS;
    }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos().relative(context.getClickedFace());

        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player == null) return InteractionResult.PASS;

        if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, LastHope.BEER_CUP_BLOCK.defaultBlockState()
                            .setValue(BeerCupBlock.FACING,
                                    context.getHorizontalDirection().getOpposite()),
                    3);

            if (!player.isCreative()) {
                context.getItemInHand().shrink(1);
            }

            return InteractionResult.CONSUME;
        }

        return InteractionResult.PASS;
    }
}