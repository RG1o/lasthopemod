package name.modid.block;

import eu.pb4.polymer.blocks.api.BlockModelType;
import eu.pb4.polymer.blocks.api.PolymerBlockModel;
import eu.pb4.polymer.blocks.api.PolymerBlockResourceUtils;
import eu.pb4.polymer.blocks.api.PolymerTexturedBlock;
import name.modid.LastHope;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.LootParams;
import org.jetbrains.annotations.NotNull;
import xyz.nucleoid.packettweaker.PacketContext;

import java.util.ArrayList;
import java.util.List;

public class RiceCropBlock extends CropBlock implements PolymerTexturedBlock {

    public static final IntegerProperty AGE = BlockStateProperties.AGE_7;
    private static BlockState[] POLYMER_STATES;

    public RiceCropBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    public static RiceCropBlock register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "rice_crop");
        ResourceKey<Block> key = ResourceKey.create(BuiltInRegistries.BLOCK.key(), id);

        RiceCropBlock block = new RiceCropBlock(
                BlockBehaviour.Properties.of()
                        .mapColor(MapColor.PLANT)
                        .noCollision()
                        .randomTicks()
                        .instabreak()
                        .sound(SoundType.CROP)
                        .pushReaction(PushReaction.DESTROY)
                        .noOcclusion()
                        .setId(key)
        );

        RiceCropBlock registered = Registry.register(BuiltInRegistries.BLOCK, key, block);

        // ПІСЛЯ реєстрації
        BlockModelType[] types = {
                BlockModelType.BIOME_PLANT_BLOCK,
                BlockModelType.BIOME_PLANT_BLOCK,
                BlockModelType.BIOME_PLANT_BLOCK,
                BlockModelType.PLANT_BLOCK,
                BlockModelType.PLANT_BLOCK,
                BlockModelType.PLANT_BLOCK,
                BlockModelType.VINES_BLOCK,
                BlockModelType.VINES_BLOCK
        };

        POLYMER_STATES = new BlockState[8];
        for (int i = 0; i < 8; i++) {
            POLYMER_STATES[i] = PolymerBlockResourceUtils.requestBlock(
                    types[i],
                    PolymerBlockModel.of(ResourceLocation.fromNamespaceAndPath("lasthope", "block/rice_stage" + i))
            );
        }

        return registered;
    }

    @Override
    public void randomTick(BlockState state, net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, net.minecraft.util.RandomSource random) {
        if (level.getRawBrightness(pos, 0) >= 9) {
            int age = state.getValue(AGE);
            if (age < getMaxAge() && random.nextFloat() < 0.3f) {
                level.setBlock(pos, state.setValue(AGE, age + 1), 2);
            }
        }
    }

    @Override
    public @NotNull List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        int age = state.getValue(AGE);
        List<ItemStack> drops = new ArrayList<>();
        drops.add(new ItemStack(this.getBaseSeedId()));
        if (age >= getMaxAge()) {
            drops.add(new ItemStack(LastHope.RICE_PANICLE_ITEM, 1 + (int)(Math.random() * 2)));
        }
        return drops;
    }

    @Override
    protected @NotNull Item getBaseSeedId() {
        return (Item) LastHope.RICE_ITEM;
    }

    @Override
    public @NotNull IntegerProperty getAgeProperty() { return AGE; }

    @Override
    public int getMaxAge() { return 7; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        if (POLYMER_STATES == null) return Blocks.WHEAT.defaultBlockState();
        int age = state.getValue(AGE);
        if (age >= POLYMER_STATES.length || POLYMER_STATES[age] == null) {
            return Blocks.WHEAT.defaultBlockState();
        }
        return POLYMER_STATES[age];
    }
}