//package name.modid.item;
//
//import eu.pb4.polymer.core.api.item.PolymerItem;
//import name.modid.entity.DragonflyEntity;
//import net.minecraft.core.Registry;
//import net.minecraft.core.registries.BuiltInRegistries;
//import net.minecraft.resources.ResourceKey;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.world.InteractionResult;
//import net.minecraft.world.entity.EntitySpawnReason;
//import net.minecraft.world.item.Item;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//import net.minecraft.world.item.context.UseOnContext;
//import net.minecraft.world.level.Level;
//import net.minecraft.world.level.ServerLevelAccessor;
//import org.jetbrains.annotations.NotNull;
//import org.jetbrains.annotations.Nullable;
//import xyz.nucleoid.packettweaker.PacketContext;
//
///**
// * Spawn egg для бабки.
// * На клієнті відображається як Bee spawn egg (ванільна).
// */
//public class DragonflySpawnEggItem extends Item implements PolymerItem {
//
//    public static DragonflySpawnEggItem INSTANCE;
//
//    public static DragonflySpawnEggItem register() {
//        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "dragonfly_spawn_egg");
//        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
//
//        INSTANCE = new DragonflySpawnEggItem(new Item.Properties()
//                .setId(key)
//                .stacksTo(64)
//        );
//
//        return Registry.register(BuiltInRegistries.ITEM, key, INSTANCE);
//    }
//
//    public DragonflySpawnEggItem(Properties properties) {
//        super(properties);
//    }
//
//    @Override
//    public @NotNull Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
//        return Items.BEE_SPAWN_EGG;
//    }
//
//    @Override
//    public @NotNull InteractionResult useOn(UseOnContext context) {
//        Level level = context.getLevel();
//        if (level.isClientSide()) return InteractionResult.SUCCESS;
//
//        DragonflyEntity entity = new DragonflyEntity(DragonflyEntity.TYPE, level);
//        entity.setPos(
//                context.getClickedPos().getX() + 0.5,
//                context.getClickedPos().getY() + 1.0,
//                context.getClickedPos().getZ() + 0.5
//        );
//        entity.finalizeSpawn(
//                (ServerLevelAccessor) level,
//                level.getCurrentDifficultyAt(context.getClickedPos()),
//                EntitySpawnReason.SPAWN_ITEM_USE,
//                null
//        );
//        level.addFreshEntity(entity);
//
//        if (!context.getPlayer().isCreative()) {
//            context.getItemInHand().shrink(1);
//        }
//
//        return InteractionResult.CONSUME;
//    }
//}