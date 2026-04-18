package name.modid.block;

import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import xyz.nucleoid.packettweaker.PacketContext;
import name.modid.LastHope;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

public class TomatoCropBlock extends CropBlock implements PolymerTexturedBlock {

    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    private static BlockState[] POLYMER_STATES;

    public static Block register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "tomato_crop");
        ResourceKey<Block> key = ResourceKey.create(BuiltInRegistries.BLOCK.key(), id);

        // ← спочатку заповнюємо стани
        POLYMER_STATES = new BlockState[4];
        for (int i = 0; i < 4; i++) {
            POLYMER_STATES[i] = PolymerBlockResourceUtils.requestBlock(
                    BlockModelType.PLANT_BLOCK,
                    PolymerBlockModel.of(ResourceLocation.fromNamespaceAndPath("lasthope", "block/tomato_age" + i))
            );
        }

        // ← потім реєструємо блок
        TomatoCropBlock block = new TomatoCropBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS).noOcclusion().setId(key)
        );
        return Registry.register(BuiltInRegistries.BLOCK, key, block);
    }

    public TomatoCropBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return 3;
    }

    @Override
    protected @NotNull Item getBaseSeedId() {
        return (Item) LastHope.TOMATO_SEEDS;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public @NotNull List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = new ArrayList<>();
        int age = state.getValue(AGE);

        if (age >= getMaxAge()) {
            drops.add(new ItemStack(LastHope.TOMATO, 1 + (int)(Math.random() * 2)));
            drops.add(new ItemStack(LastHope.TOMATO_SEEDS, 1));
        } else {
            drops.add(new ItemStack(LastHope.TOMATO_SEEDS, 1));
        }

        return drops;
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        if (POLYMER_STATES == null) return Blocks.WHEAT.defaultBlockState();
        return POLYMER_STATES[state.getValue(AGE)];
    }
}