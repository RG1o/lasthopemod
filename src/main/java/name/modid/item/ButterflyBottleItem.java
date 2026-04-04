//package name.modid.item;
//
//import eu.pb4.polymer.core.api.item.PolymerItem;
//import name.modid.entity.ButterflyEntity;
//import net.minecraft.core.BlockPos;
//import net.minecraft.core.Registry;
//import net.minecraft.core.component.DataComponents;
//import net.minecraft.core.registries.BuiltInRegistries;
//import net.minecraft.resources.ResourceKey;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.sounds.SoundEvents;
//import net.minecraft.sounds.SoundSource;
//import net.minecraft.world.InteractionResult;
//import net.minecraft.world.item.Item;
//import net.minecraft.world.item.ItemStack;
//import net.minecraft.world.item.Items;
//import net.minecraft.world.item.TooltipFlag;
//import net.minecraft.world.item.context.UseOnContext;
//import net.minecraft.world.level.Level;
//import xyz.nucleoid.packettweaker.PacketContext;
//
//public class ButterflyBottleItem extends Item implements PolymerItem {
//
//    public static Item register() {
//        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "butterfly_bottle");
//        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
//        return Registry.register(BuiltInRegistries.ITEM, key, new ButterflyBottleItem(new Item.Properties().setId(key).stacksTo(1)));
//    }
//
//    public ButterflyBottleItem(Item.Properties properties) {
//        super(properties);
//    }
//
//    @Override
//    public InteractionResult useOn(UseOnContext context) {
//        Level level = context.getLevel();
//        if (!level.isClientSide) {
//            BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
//
//            // Спавним метелика (ButterflyEntity.TYPE має бути зареєстрований)
//            ButterflyEntity butterfly = new ButterflyEntity(ButterflyEntity.TYPE, level);
//            butterfly.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
//            level.addFreshEntity(butterfly);
//
//            // Повертаємо порожню пляшку
//            context.getItemInHand().consume(1, context.getPlayer());
//            if (context.getPlayer() != null) {
//                ItemStack emptyBottle = new ItemStack(Items.GLASS_BOTTLE);
//                if (!context.getPlayer().getInventory().add(emptyBottle)) {
//                    context.getPlayer().drop(emptyBottle, false);
//                }
//            }
//
//            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0f, 1.0f);
//            return InteractionResult.SUCCESS;
//        }
//        return InteractionResult.SUCCESS;
//    }
//
//    @Override
//    public Item getPolymerItem(ItemStack itemStack, PacketContext context) {
//        return Items.HONEY_BOTTLE; // Ванільний вигляд
//    }
//
//    @Override
//    public ItemStack getPolymerItemStack(ItemStack itemStack, TooltipFlag tooltipType, PacketContext context) {
//        ItemStack stack = PolymerItem.super.getPolymerItemStack(itemStack, tooltipType, context);
//        stack.set(DataComponents.CUSTOM_NAME, itemStack.getHoverName());
//        return stack;
//    }
//}