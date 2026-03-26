package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem; // Використовуємо BlockItem замість Aliased
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import xyz.nucleoid.packettweaker.PacketContext;
import org.jetbrains.annotations.Nullable;
import name.modid.LastHope;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.state.BlockState;

public class TomatoSeedsItem extends BlockItem implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_seeds");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key, new TomatoSeedsItem(new Item.Properties().setId(key).stacksTo(64)));
    }

    public static void registerLoot() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (source.isBuiltin() && (key.location().getPath().equals("blocks/grass") ||
                    key.location().getPath().equals("blocks/tall_grass"))) {
                LootPool.Builder poolBuilder = LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0f))
                        .add(LootItem.lootTableItem(LastHope.TOMATO_SEEDS))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(0.1f, 1.0f)));
                tableBuilder.withPool(poolBuilder);
            }
        });
    }

    public TomatoSeedsItem(Item.Properties properties) {
        // Передаємо БЛОК (рослину) та властивості предмета
        super(LastHope.TOMATO_CROP, properties);
    }

    @Override
    public Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
        // Те, що бачить гравець без мода
        return Items.PUMPKIN_SEEDS;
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