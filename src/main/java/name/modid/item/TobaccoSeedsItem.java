package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import name.modid.LastHope;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class TobaccoSeedsItem extends Item implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "tobacco_seeds");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key,
                new TobaccoSeedsItem(new Item.Properties()
                        .setId(key)
                        .stacksTo(64)
                        .component(DataComponents.ITEM_MODEL, id)
                )
        );
    }

    public TobaccoSeedsItem(Properties properties) { super(properties); }

    @Override
    public @NotNull InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        BlockPos clicked = context.getClickedPos();
        BlockPos above = clicked.relative(Direction.UP);
        BlockState soil = level.getBlockState(clicked);

        if (context.getClickedFace() == Direction.UP
                && soil.is(Blocks.FARMLAND)
                && level.getBlockState(above).isAir()) {

            level.setBlock(above, LastHope.TOBACCO_CROP.defaultBlockState(), 3);
            if (!context.getPlayer().isCreative()) context.getItemInHand().shrink(1);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public @NotNull Item getPolymerItem(ItemStack stack, @Nullable PacketContext context) {
        return Items.WHEAT_SEEDS;
    }
}