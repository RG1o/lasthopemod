package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraft.world.phys.BlockHitResult;
import xyz.nucleoid.packettweaker.PacketContext;
import name.modid.LastHope;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import org.jetbrains.annotations.Nullable;

public class CabbageSeedsItem extends BlockItem implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "cabbage_seeds");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key,
                new CabbageSeedsItem(new Item.Properties().setId(key).stacksTo(64)));
    }

    public static void registerLoot() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && (key.location().getPath().equals("blocks/grass") ||
                    key.location().getPath().equals("blocks/tall_grass"))) {
                LootPool.Builder poolBuilder = LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(LastHope.CABBAGE_SEEDS))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.1f, 1.0f)));
                tableBuilder.withPool(poolBuilder);
            }
        });
    }

    public CabbageSeedsItem(Item.Properties properties) {
        super((net.minecraft.world.level.block.Block) LastHope.CABBAGE_CROP, properties);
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
            BlockHitResult hit,
            InteractionResult result) {
        return true;
    }
}