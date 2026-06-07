package name.modid;

import eu.pb4.polymer.core.api.item.PolymerItemGroupUtils;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class LastHopeItemGroup {

    public static void register() {
        CreativeModeTab tab = FabricItemGroup.builder()
                .icon(() -> new ItemStack(Items.COMPASS))
                .title(Component.translatable("itemGroup.lasthope.main_tab"))
                .displayItems((params, output) -> {
                    // === Їжа та рослини ===
                    accept(output, LastHope.TOMATO);
                    accept(output, LastHope.TOMATO_SEEDS);
                    accept(output, LastHope.TOMATO_SOUP);
                    accept(output, LastHope.CABBAGE);
                    accept(output, LastHope.CABBAGE_SEEDS);
                    accept(output, LastHope.CABBAGE_LEAF);
                    accept(output, LastHope.CABBAGE_ROLLS);
                    accept(output, LastHope.RICE_ITEM);
                    accept(output, LastHope.RICE_PANICLE_ITEM);
                    accept(output, LastHope.SHAWARMA);
                    accept(output, LastHope.HONNEY);
                    accept(output, LastHope.FRIED_SLIME);
                    accept(output, LastHope.WHEAT_DOUGH);
                    // === Матеріали та крафт ===
                    accept(output, LastHope.COIN);
                    accept(output, LastHope.MOLD);
                    accept(output, LastHope.MOLTEN_GOLD);
                    accept(output, LastHope.LUMEN);
                    accept(output, LastHope.LATEX);
                    accept(output, LastHope.ROPE);
                    accept(output, LastHope.LATEX_ROPE);
                    accept(output, LastHope.CUTTER);
                    accept(output, LastHope.BAKED_PAPER);
                    accept(output, LastHope.COMPRESSED_PAPER);
                    accept(output, LastHope.COMPOSITE);
                    accept(output, LastHope.GREEN_CONCENTRATED_DYE);
                    accept(output, LastHope.DARK_CONCENTRATED_DYE);
                    // === Інструменти ===
                    accept(output, LastHope.INSPECT_STICK);
                    accept(output, LastHope.WARDEN_STAFF);
                    accept(output, LastHope.RADIO_ITEM);
                    accept(output, LastHope.BOXWITHRADIOITEM);
                    accept(output, LastHope.PLANSHET);
                    // === Блоки ===
                    accept(output, LastHope.OLD_CAMERA_ITEM);
                    accept(output, LastHope.OLD_COMPUTER_ITEM);
                    accept(output, LastHope.PAPER_STACK_ITEM);
                    accept(output, LastHope.BEER_CUP_ITEM);
                    accept(output, LastHope.COOKIE_JAR_ITEM);
                    accept(output, LastHope.FIRE_PLATE_ITEM);
                    // === Природа / Моби ===
                    accept(output, LastHope.LEAGULL_FEATHER);
                    accept(output, LastHope.ROYAL_BUTTERFLY_WING);
                    accept(output, LastHope.ROYAL_BUTTERFLY_SPAWN);

                  // === Крафт / Матеріали ===
                    accept(output, LastHope.EMPEROR_WING_PATTERN);
                    accept(output, LastHope.PRISMARINE_IGOT_ITEM);

                    // === Тютюн / Наркотики ===
                    accept(output, LastHope.TOBACCO_SEEDS);
                    accept(output, LastHope.TOBACCO);
                    accept(output, LastHope.TOBACCO_LEAVES);
                    accept(output, LastHope.CIGARETTE);
                    accept(output, LastHope.STANDARD_CIGAR);
                    accept(output, LastHope.FINE_CIGAR);
                    accept(output, LastHope.PREMIUM_CIGAR);
                    accept(output, LastHope.WEED_SEEDS);
                    accept(output, LastHope.WEED);
                    accept(output, LastHope.MAGIC_MUSHROOMS);
                    accept(output, LastHope.SPORE_SYRINGE);
                    accept(output, LastHope.COCAINE);
                    accept(output, LastHope.HEROIN);
                    accept(output, LastHope.METH);

                    // Кальцитові блоки (через Filament)
                    acceptById(output, "lasthope:calcite_slab");
                    acceptById(output, "lasthope:calcite_stairs");
                    acceptById(output, "lasthope:polished_calcite");
                    acceptById(output, "lasthope:polished_calcite_slab");
                    acceptById(output, "lasthope:polished_calcite_stairs");
                    acceptById(output, "lasthope:calcite_bricks");
                    acceptById(output, "lasthope:calcite_bricks_slab");
                    acceptById(output, "lasthope:calcite_bricks_stairs");
                    acceptById(output, "lasthope:calcite_button");
                    acceptById(output, "lasthope:calcite_pressure_plate");
                    acceptById(output, "lasthope:chiseled_calcite");
                    acceptById(output, "lasthope:chiseled_calcite_bricks");
                    acceptById(output, "lasthope:cracked_calcite_bricks");
                    acceptById(output, "lasthope:polished_end_stone");
                    acceptById(output, "lasthope:end_tiles");
                    acceptById(output, "lasthope:small_end_stone_bricks");
                    acceptById(output, "lasthope:chiseled_end_stone_bricks");
                    // === Музичні диски ===
                    accept(output, LastHope.DUET_MUSIC_DISK);
                    accept(output, LastHope.TRIM_MUSIC_DISK);
                    // === Спони (spawn eggs) ===
                    accept(output, LastHope.BUTTERFLY_SPAWN);
                    acceptById(output, "lasthope:dragonfly_spawn_egg");
                    // === Спонсорські ===
                    accept(output, LastHope.MOB_TRAP_ITEM);
                    accept(output, LastHope.ENDER_POUCH);
                })
                .build();

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "main_tab");
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, tab);
        PolymerItemGroupUtils.registerPolymerItemGroup(id, tab);
    }

    private static void accept(CreativeModeTab.Output output, Item item) {
        if (item != null && item != Items.AIR) {
            output.accept(item);
        }
    }

    private static void acceptById(CreativeModeTab.Output output, String resourceId) {
        try {
            ResourceLocation loc = ResourceLocation.parse(resourceId);
            BuiltInRegistries.ITEM.getOptional(loc).ifPresent(output::accept);
        } catch (Exception e) {
            LastHope.LOGGER.warn("[LastHope] Could not find item for creative tab: {}", resourceId);
        }
    }
}
