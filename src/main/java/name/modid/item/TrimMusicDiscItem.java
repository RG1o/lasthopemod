package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.function.Consumer;

public class TrimMusicDiscItem extends Item implements PolymerItem {

    public static final String TAG_RECEIVED = "trim_disc_received";
    private static final Logger LOGGER = LoggerFactory.getLogger("lasthope");


    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("lasthope", "trim_musik_disc");
    public static Item ITEM;

    public static Item register() {
        ResourceKey<Item> itemKey = ResourceKey.create(BuiltInRegistries.ITEM.key(), ID);

        ResourceKey<JukeboxSong> songKey = ResourceKey.create(
                Registries.JUKEBOX_SONG,
                ID
        );

        ITEM = new TrimMusicDiscItem(new Item.Properties()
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

    public TrimMusicDiscItem(Properties properties) {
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
            String path = key.location().getPath();
            if (path.equals("chests/stronghold_library")) {
                tableBuilder.withPool(LootPool.lootPool()
                        .when(LootItemRandomChanceCondition.randomChance(0.15f))
                        .add(LootItem.lootTableItem(ITEM)));
            }
        });
    }

    public static void tryGiveToPlayer(Player player) {
        if (!player.level().isClientSide()) {
            // 1. Перевіряємо, чи була у гравця вже спроба (тег)
            if (player.getTags().contains(TAG_RECEIVED)) {
                return; // Спроба вже була використана, виходимо
            }

            // 2. ВІДРАЗУ додаємо тег. Спроба вважається використаною зараз.
            player.addTag(TAG_RECEIVED);
            LOGGER.info("Гравець {} використав свою єдину спробу на отримання пластинки.", player.getName().getString());

            // 3. Вираховуємо шанс 25%
            if (player.getRandom().nextFloat() <= 0.15f) {
                ItemStack disc = new ItemStack(ITEM);

                if (!player.getInventory().add(disc)) {
                    player.drop(disc, false);
                }

                // Логування успіху
                LOGGER.info("УСПІХ: Гравець {} вибив пластинку з шансом 25%!", player.getName().getString());

                player.displayClientMessage(
                        Component.literal("§dВи відчули натхнення і знайшли секретну мелодію!"),
                        true
                );
            } else {
                // Логування невдачі
                LOGGER.info("НЕВДАЧА: Гравець {} не вибив пластинку. Шанс втрачено.", player.getName().getString());

                player.displayClientMessage(
                        Component.literal("§cЦього разу нічого не вийшло..."),
                        true
                );
            }
        }
    }
}