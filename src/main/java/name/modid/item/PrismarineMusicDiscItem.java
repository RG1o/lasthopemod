//package name.modid.item;
//
//import eu.pb4.polymer.core.api.item.PolymerItem;
//import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
//import net.minecraft.core.Registry;
//import net.minecraft.core.component.DataComponents;
//import net.minecraft.core.registries.BuiltInRegistries;
//import net.minecraft.core.registries.Registries;
//import net.minecraft.network.chat.Component;
//import net.minecraft.resources.ResourceKey;
//import net.minecraft.resources.ResourceLocation;
//import net.minecraft.sounds.SoundEvent;
//import net.minecraft.world.item.*;
//import net.minecraft.world.item.component.TooltipDisplay;
//import net.minecraft.world.level.storage.loot.LootPool;
//import net.minecraft.world.level.storage.loot.entries.LootItem;
//import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
//import org.jetbrains.annotations.NotNull;
//import org.jetbrains.annotations.Nullable;
//import xyz.nucleoid.packettweaker.PacketContext;
//
//import java.util.function.Consumer;
//
//public class PrismarineMusicDiscItem extends Item implements PolymerItem {
//
//    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("lasthope", "music_disc_prismarin");
//
//    public static Item ITEM;
//
//
//    public static Item register() {
//
//        ResourceKey<Item> itemKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), ID);
//
//        ResourceKey<JukeboxSong> songKey = ResourceKey.create(
//                Registries.JUKEBOX_SONG,
//                ID
//        );
//
//        ITEM = new PrismarineMusicDiscItem(new Item.Properties()
//                .setId(itemKey)
//                .stacksTo(1)
//                .rarity(Rarity.RARE)
//                .component(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(new EitherHolder<>(songKey)))
//                .component(DataComponents.ITEM_MODEL, ID)
//        );
//
//        Item registeredItem = Registry.register(BuiltInRegistries.ITEM, itemKey, ITEM);
//        registerLoot();
//        return registeredItem;
//    }
//
//    public PrismarineMusicDiscItem(Properties properties) {
//        super(properties);
//    }
//
//    @Override
//    public @NotNull Item getPolymerItem(ItemStack itemStack, @Nullable PacketContext context) {
//        return Items.MUSIC_DISC_5;
//    }
//
//    @Override
//    public ItemStack getPolymerItemStack(ItemStack itemStack, TooltipFlag tooltipFlag, PacketContext context) {
//        ItemStack out = PolymerItem.super.getPolymerItemStack(itemStack, tooltipFlag, context);
//        out.set(DataComponents.JUKEBOX_PLAYABLE,
//                new JukeboxPlayable(new EitherHolder<>(
//                        ResourceKey.create(Registries.JUKEBOX_SONG,
//                                ResourceLocation.withDefaultNamespace("thirteen"))
//                ))
//        );
//        return out;
//    }
//
//    @Override
//    public void appendHoverText(ItemStack itemStack, TooltipContext tooltipContext, TooltipDisplay tooltipDisplay, Consumer<Component> consumer, TooltipFlag tooltipFlag) {
//        consumer.accept(
//                Component.literal("C418 - Ocean Echoes")
//                        .withStyle(style -> style.withColor(0x808080).withItalic(false))
//        );
//    }
//
//    private static void registerLoot() {
//        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
//            String path = key.location().getPath();
//            if (path.equals("entities/guardian") || path.equals("entities/elder_guardian")) {
//                float chance = path.contains("elder") ? 0.25f : 0.0015f;
//                tableBuilder.withPool(LootPool.lootPool()
//                        .when(LootItemRandomChanceCondition.randomChance(chance))
//                        .add(LootItem.lootTableItem(ITEM)));
//            }
//        });
//    }
//}