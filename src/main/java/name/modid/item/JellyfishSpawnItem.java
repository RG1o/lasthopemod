package name.modid.item;

import eu.pb4.polymer.core.api.item.PolymerItem;
import name.modid.LastHope;
import name.modid.entity.passive.JellyfishEntity;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.List;

public class JellyfishSpawnItem extends Item implements PolymerItem {

    public static Item INSTANCE;

    public static Item register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "jellyfish_spawn_egg");
        ResourceKey<Item> key = ResourceKey.create(BuiltInRegistries.ITEM.key(), id);
        INSTANCE = Registry.register(BuiltInRegistries.ITEM, key,
                new JellyfishSpawnItem(new Item.Properties().setId(key).stacksTo(16)));
        return INSTANCE;
    }

    public JellyfishSpawnItem(Properties properties) { super(properties); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        ServerLevel serverLevel = (ServerLevel) level;

        JellyfishEntity jelly = new JellyfishEntity(LastHope.JELLYFISH, serverLevel);
        jelly.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0f);
        jelly.finalizeSpawn(serverLevel,
                serverLevel.getCurrentDifficultyAt(jelly.blockPosition()),
                EntitySpawnReason.SPAWN_ITEM_USE, null);
        serverLevel.addFreshEntity(jelly);

        // offsetY: 0.1f — медуза трохи вище (з датапаку: translation:[0, 0.1, 0])
        CrabSpawnItem.spawnDisplayPassenger(serverLevel, jelly, jelly.getVariant().model, 0.1f);

        if (!player.isCreative()) player.getItemInHand(hand).shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public @NotNull Item getPolymerItem(ItemStack stack, @Nullable PacketContext ctx) {
        return Items.SILVERFISH_SPAWN_EGG;
    }
}