package name.modid.trim;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ProvidesTrimMaterial;

public class TrimRegistry {


    private static final String MAT_NS = "more_armor_trim";

    private static ProvidesTrimMaterial mat(String name) {
        return new ProvidesTrimMaterial(ResourceKey.create(Registries.TRIM_MATERIAL,
                ResourceLocation.fromNamespaceAndPath(MAT_NS, name)));
    }

    public static void register() {
        DefaultItemComponentEvents.MODIFY.register(context -> {

            // ── custom_trims namespace ────────────────────────────────────
            context.modify(Items.COAL,               b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("coal")));
            context.modify(Items.ENDER_PEARL,        b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("ender_pearl")));
            context.modify(Items.ECHO_SHARD,         b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("echo_shard")));
            context.modify(Items.PRISMARINE_SHARD,   b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("prismarine")));
            context.modify(Items.POISONOUS_POTATO,   b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("poisonous_potato")));
            context.modify(Items.ARMADILLO_SCUTE,    b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("armadillo_scute")));
            context.modify(Items.BLAZE_ROD,          b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("blaze_rod")));
            context.modify(Items.BONE,               b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("bone")));
            context.modify(Items.BREEZE_ROD,         b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("breeze_rod")));
            context.modify(Items.DRAGON_BREATH,      b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("dragon_breath")));
            context.modify(Items.END_CRYSTAL,        b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("end_crystal")));
            context.modify(Items.EXPERIENCE_BOTTLE,  b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("experience_bottle")));
            context.modify(Items.FIRE_CHARGE,        b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("fire_charge")));
            context.modify(Items.GLOW_INK_SAC,       b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("glow_ink")));
            context.modify(Items.GLOWSTONE_DUST,     b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("glowstone")));
            context.modify(Items.GUNPOWDER,          b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("gunpowder")));
            context.modify(Items.HEART_OF_THE_SEA,   b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("heart_of_the_sea")));
            context.modify(Items.HONEYCOMB,          b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("honeycomb")));
            context.modify(Items.LEATHER,            b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("leather")));
            context.modify(Items.NAUTILUS_SHELL,     b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("nautilus")));
            context.modify(Items.NETHER_BRICK,       b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("nether_brick")));
            context.modify(Items.NETHER_STAR,        b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("nether_star")));
            context.modify(Items.NETHERITE_SCRAP,    b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("netherite_scrap")));
            context.modify(Items.PHANTOM_MEMBRANE,   b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("phantom_membrane")));
            context.modify(Items.POPPED_CHORUS_FRUIT,b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("purpur")));
            context.modify(Items.PRISMARINE_CRYSTALS,b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("prismarine_crystals")));
            context.modify(Items.RABBIT_HIDE,        b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("rabbit_hide")));
            context.modify(Items.SLIME_BALL,         b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("slime")));
            context.modify(Items.TURTLE_SCUTE,       b -> b.set(DataComponents.PROVIDES_TRIM_MATERIAL, mat("turtle_scute")));
        });
    }
}