package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import name.modid.LastHope;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class RiceItem extends BlockItem implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "rice");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);

        return Registry.register(BuiltInRegistries.ITEM, key,
                new RiceItem(new Item.Properties().setId(key).stacksTo(64))
        );
    }

    public RiceItem(Item.Properties properties) {
        // Передаємо блок нижньої частини рису, як у томаті
        super(LastHope.RICE_CROP_BLOCK, properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        return Items.WHEAT_SEEDS;
    }

    @Override
    public boolean isPolymerBlockInteraction(
            BlockState state,
            net.minecraft.server.level.ServerPlayer player,
            InteractionHand hand,
            ItemStack stack,
            ServerLevel world,
            net.minecraft.world.phys.BlockHitResult hit,
            InteractionResult result) {
        return true;
    }
}