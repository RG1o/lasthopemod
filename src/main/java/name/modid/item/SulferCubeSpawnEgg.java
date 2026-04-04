//package name.modid.item;
//
//import eu.pb4.polymer.core.api.item.PolymerItem;
//import name.modid.entity.SulferCubeEntity;
//import net.minecraft.core.Registry;
//import net.minecraft.core.component.DataComponents;
//import net.minecraft.core.registries.BuiltInRegistries;
//import net.minecraft.resources.ResourceKey;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.world.InteractionResult;
//import net.minecraft.world.entity.MobSpawnType;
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
//public class SulferCubeSpawnEgg extends Item implements PolymerItem {
//
//    public static SulferCubeSpawnEgg register() {
//        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "sulfer_cube_spawn_egg");
//        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
//
//        SulferCubeSpawnEgg item = new SulferCubeSpawnEgg(new Item.Properties()
//                .setId(key)
//                .stacksTo(64)
//                .component(DataComponents.ITEM_MODEL, id)
//        );
//
//        return Registry.register(BuiltInRegistries.ITEM, key, item);
//    }
//
//    public SulferCubeSpawnEgg(Properties properties) {
//        super(properties);
//    }
//
//    @Override
//    public @NotNull Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
//        return Items.SLIME_SPAWN_EGG;
//    }
//
//    @Override
//    public @NotNull InteractionResult useOn(UseOnContext context) {
//        Level level = context.getLevel();
//        if (level.isClientSide()) return InteractionResult.SUCCESS;
//
//        SulferCubeEntity entity = new SulferCubeEntity(SulferCubeEntity.TYPE, level);
//        entity.setPos(
//                context.getClickedPos().getX() + 0.5,
//                context.getClickedPos().getY() + 1,
//                context.getClickedPos().getZ() + 0.5
//        );
//        entity.finalizeSpawn(
//                (ServerLevelAccessor) level,
//                level.getCurrentDifficultyAt(context.getClickedPos()),
//                MobSpawnType.SPAWN_EGG,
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