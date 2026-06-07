package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class MethItem extends Item implements PolymerItem {

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "meth");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        return Registry.register(BuiltInRegistries.ITEM, key,
                new MethItem(new Item.Properties()
                        .setId(key)
                        .stacksTo(16)
                        .component(DataComponents.ITEM_MODEL, id)
                )
        );
    }

    public MethItem(Properties properties) { super(properties); }

    @Override
    public @NotNull InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        if (player instanceof ServerPlayer sp) {
            sp.addEffect(new MobEffectInstance(MobEffects.SPEED,    20 * 120, 2, false, true));
            sp.addEffect(new MobEffectInstance(MobEffects.HASTE,    20 * 120, 2, false, true));
            sp.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 20 * 90,  1, false, true));
            // Відходняк
            sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,       20 * 120, 1, false, true));
            sp.addEffect(new MobEffectInstance(MobEffects.HUNGER,         20 * 120, 2, false, true));
            sp.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 20 * 60,  0, false, true));

            if (!sp.isCreative()) player.getItemInHand(hand).shrink(1);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public @NotNull Item getPolymerItem(ItemStack stack, @Nullable PacketContext context) {
        return Items.QUARTZ;
    }
}