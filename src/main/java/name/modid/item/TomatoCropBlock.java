package name.modid.item;

import eu.pb4.polymer.core.api.block.PolymerBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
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

import java.util.List;

public class TomatoCropBlock extends CropBlock implements PolymerBlock {
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;

    // Масив для зберігання 4-х клієнтських станів (для віку 0, 1, 2, 3)
    private final BlockState[] clientStates = new BlockState[4];

    public TomatoCropBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    // Метод для реєстрації клієнтського стану, який ми викличемо з LastHope
    public void setClientState(int age, BlockState state) {
        if (age >= 0 && age <= 3) {
            this.clientStates[age] = state;
        }
    }

    @Override
    protected @NotNull IntegerProperty getAgeProperty() { return AGE; }

    @Override
    public int getMaxAge() { return 3; }

    @Override
    protected @NotNull ItemLike getBaseSeedId() {
        return LastHope.TOMATO_SEEDS;
    }

    @Override
    public BlockState getPolymerBlockState(BlockState state, PacketContext context) {
        int age = state.getValue(AGE);
        // Якщо ми успішно зареєстрували віртуальний стан — повертаємо його
        if (clientStates[age] != null) {
            return clientStates[age];
        }
        // Запасний варіант (не має траплятися при правильній ініціалізації)
        return Blocks.BEETROOTS.defaultBlockState().setValue(BlockStateProperties.AGE_3, age);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public @NotNull List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        List<ItemStack> drops = new java.util.ArrayList<>();
        int age = state.getValue(AGE);
        if (age >= 3) {
            drops.add(new ItemStack(LastHope.TOMATO, 1 + (int)(Math.random() * 2)));
            drops.add(new ItemStack(LastHope.TOMATO_SEEDS, 3));
        } else {
            drops.add(new ItemStack(LastHope.TOMATO_SEEDS, 1));
        }
        return drops;
    }
}