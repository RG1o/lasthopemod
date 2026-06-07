package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import name.modid.LastHope;
import name.modid.entity.passive.CrabEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display.ItemDisplay;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.List;

public class CrabSpawnItem extends Item implements PolymerItem {

    public static Item INSTANCE;

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "crab_spawn_egg");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        INSTANCE = Registry.register(BuiltInRegistries.ITEM, key,
                new CrabSpawnItem(new Item.Properties().setId(key).stacksTo(16)));
        return INSTANCE;
    }

    public CrabSpawnItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ServerLevel serverLevel = (ServerLevel) level;

        CrabEntity crab = new CrabEntity(LastHope.CRAB, serverLevel);
        crab.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0f);
        crab.finalizeSpawn(serverLevel,
                serverLevel.getCurrentDifficultyAt(crab.blockPosition()),
                EntitySpawnReason.SPAWN_ITEM_USE, null);
        serverLevel.addFreshEntity(crab);

        spawnDisplayPassenger(serverLevel, crab, crab.getVariant().model, -0.23f);

        if (!player.isCreative()) player.getItemInHand(hand).shrink(1);
        return InteractionResult.CONSUME;
    }

    /**
     * Створює ItemDisplay пасажира.
     * @param modelId  ResourceLocation моделі ("prisma:mobs/crab/crab3/move")
     * @param offsetY  зміщення по Y (краб: -0.23f, медуза: 0.1f)
     */
    public static void spawnDisplayPassenger(ServerLevel level, Entity host,
                                             String modelId, float offsetY) {
        // ItemStack: potion + item_model + custom_model_data floats:[1.0] (білий tint)
        ItemStack displayStack = new ItemStack(Items.POTION);
        displayStack.set(DataComponents.ITEM_MODEL, ResourceLocation.parse(modelId));
        displayStack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(List.of(1f), List.of(), List.of(), List.of()));

        ItemDisplay display = new ItemDisplay(EntityType.ITEM_DISPLAY, level);
        display.setPos(host.getX(), host.getY() + offsetY, host.getZ());
        display.setItemStack(displayStack);
        display.setItemTransform(ItemDisplayContext.FIXED);
        display.setShadowRadius(0.5f);
        display.setShadowStrength(1.0f);
        display.setBrightnessOverride(new Brightness(15, 0)); // sky:15, block:0

        level.addFreshEntity(display);
        display.startRiding(host);
    }

    @Override
    public @NotNull Item getPolymerItem(ItemStack stack, @Nullable PacketContext ctx) {
        return Items.SILVERFISH_SPAWN_EGG;
    }
}