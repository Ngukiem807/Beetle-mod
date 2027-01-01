package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.item.FloralFoamItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Mút xốp cắm hoa: chạm nước thì hút như bọt biển và sũng ướt; để nơi khô lâu thì ráo dần. */
public class FloralFoamBlock extends Block {
    public static final BooleanProperty WET = BooleanProperty.create("wet");

    public FloralFoamBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(WET, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(WET);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        soak(state, level, pos);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from,
                                boolean moving) {
        soak(state, level, pos);
    }

    /** Hút nguồn nước kề bên (tối đa 6 khối, kể cả nước trong khối ngập). */
    private void soak(BlockState state, Level level, BlockPos pos) {
        if (level.isClientSide || state.getValue(WET)) return;
        boolean touched = false;
        for (Direction d : Direction.values()) {
            BlockPos p = pos.relative(d);
            BlockState n = level.getBlockState(p);
            if (!n.getFluidState().is(FluidTags.WATER)) continue;
            touched = true;
            if (n.getBlock() == Blocks.WATER) level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            else if (n.hasProperty(BlockStateProperties.WATERLOGGED)) {
                level.setBlock(p, n.setValue(BlockStateProperties.WATERLOGGED, false), 3);
            }
        }
        if (touched) {
            level.setBlock(pos, state.setValue(WET, true), 3);
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 0.8f, 0.7f);
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(WET) && random.nextInt(12) == 0) {
            for (Direction d : Direction.values()) {
                if (level.getFluidState(pos.relative(d)).is(FluidTags.WATER)) return;
            }
            level.setBlock(pos, state.setValue(WET, false), 3);
        }
    }

    /** Rơi ra kèm đúng lượng nước đang ngậm. */
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock())) {
            ItemStack item = new ItemStack(BeetleContent.FLORAL_FOAM.get());
            if (!state.getValue(WET)) FloralFoamItem.setWater(item, 0);
            Block.popResource(level, pos, item);
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
