package name.modid.block;

import eu.pb4.polymer.core.api.block.PolymerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NoteBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import org.jetbrains.annotations.Nullable;
import xyz.nucleoid.packettweaker.PacketContext;

public class RadioBlock extends Block implements PolymerBlock {

    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty BROKEN = BooleanProperty.create("broken");

    // Два конкретних стани NOTE_BLOCK — один для нормального радіо, один для зламаного.
    // У своєму ресурспаку ти переоверайдиш саме ці стани через blockstates JSON.
    // Можеш взяти будь-які вільні NOTE_BLOCK стани які ти ще не використовуєш.
    private static final BlockState POLYMER_STATE_NORMAL = Blocks.NOTE_BLOCK.defaultBlockState()
            .setValue(NoteBlock.INSTRUMENT, NoteBlockInstrument.HARP)
            .setValue(NoteBlock.NOTE, 0)
            .setValue(NoteBlock.POWERED, false);

    private static final BlockState POLYMER_STATE_BROKEN = Blocks.NOTE_BLOCK.defaultBlockState()
            .setValue(NoteBlock.INSTRUMENT, NoteBlockInstrument.BASS)
            .setValue(NoteBlock.NOTE, 0)
            .setValue(NoteBlock.POWERED, false);

    public static Block register() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("lasthope", "radio_block");
        ResourceKey<Block> key = ResourceKey.create(BuiltInRegistries.BLOCK.key(), id);
        return Registry.register(
                BuiltInRegistries.BLOCK, key,
                new RadioBlock(Block.Properties.ofFullCopy(Blocks.JUKEBOX).setId(key))
        );
    }

    public RadioBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(BROKEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BROKEN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                .setValue(BROKEN, false);
    }

    // Що клієнт бачить замість нашого блоку.
    // NOTE_BLOCK — найкращий варіант для polymer-core без додаткових модулів:
    // 800 унікальних станів, кожен можна переозначити у ресурспаку.
    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        return state.getValue(BROKEN) ? POLYMER_STATE_BROKEN : POLYMER_STATE_NORMAL;
    }

    // Зробити радіо зламаним. Виклич де потрібно (вибух, атака тощо):
    //   RadioBlock.breakRadio(level, pos);
    public static void breakRadio(Level level, BlockPos pos) {
        BlockState current = level.getBlockState(pos);
        if (current.getBlock() instanceof RadioBlock && !current.getValue(BROKEN)) {
            level.setBlockAndUpdate(pos, current.setValue(BROKEN, true));
        }
    }
}