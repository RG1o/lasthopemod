package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.EntityTypePredicate;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.*;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemEntityPropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.nucleoid.packettweaker.PacketContext;


public class DuetMusicDiscItem extends Item implements PolymerItem {

    private static final Logger LOGGER = LoggerFactory.getLogger("lasthope");

    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("lasthope", "duet_music_disc");
    public static Item ITEM;

    public static Item register() {
        ResourceKey<Item> itemKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), ID);

        ResourceKey<JukeboxSong> songKey = ResourceKey.create(
                Registries.JUKEBOX_SONG,
                ID
        );

        ITEM = new DuetMusicDiscItem(new Item.Properties()
                .setId(itemKey)
                .stacksTo(1)
                .rarity(Rarity.RARE)
                .component(DataComponents.JUKEBOX_PLAYABLE, new JukeboxPlayable(new EitherHolder<>(songKey)))
                .component(DataComponents.ITEM_MODEL, ID)
        );

        Item registeredItem = Registry.register(BuiltInRegistries.ITEM, itemKey, ITEM);
        registerLoot();
        return registeredItem;
    }

    public DuetMusicDiscItem(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull Item getPolymerItem(ItemStack stack, @Nullable PacketContext context) {
        return Items.MUSIC_DISC_5;
    }

    @Override
    public ItemStack getPolymerItemStack(ItemStack stack, TooltipFlag tooltipFlag, PacketContext context) {
        ItemStack out = PolymerItem.super.getPolymerItemStack(stack, tooltipFlag, context);
        out.set(DataComponents.JUKEBOX_PLAYABLE,
                new JukeboxPlayable(new EitherHolder<>(
                        ResourceKey.create(Registries.JUKEBOX_SONG,
                                ResourceLocation.withDefaultNamespace("otherside"))
                ))
        );
        return out;
    }

    private static void registerLoot() {
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (key.location().equals(ResourceLocation.withDefaultNamespace("entities/creeper"))) {
                tableBuilder.withPool(LootPool.lootPool()
                        .when(LootItemRandomChanceCondition.randomChance(0.05f))
                        .when(LootItemEntityPropertyCondition.hasProperties(
                                LootContext.EntityTarget.ATTACKER,
                                EntityPredicate.Builder.entity()
                                        .entityType(EntityTypePredicate.of(
                                                registries.lookupOrThrow(Registries.ENTITY_TYPE),
                                                EntityType.SKELETON
                                        ))
                        ))
                        .add(LootItem.lootTableItem(ITEM)));
            }
        });
    }
}