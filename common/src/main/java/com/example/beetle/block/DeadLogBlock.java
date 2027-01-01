package com.example.beetle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.function.Supplier;

/** Gỗ của cây đã chết: mục dần qua các giai đoạn rồi thành gỗ mục. */
public class DeadLogBlock extends RotatedPillarBlock {
    public static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
    private final Supplier<Block> rotten;

    public DeadLogBlock(Properties props, Supplier<Block> rotten) {
        super(props);
        this.rotten = rotten;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(STAGE);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) != 0) return;
        int stage = state.getValue(STAGE);
        BlockState next = rotten.get().defaultBlockState();
        if (next.hasProperty(RottenWoodBlock.NATURAL)) next = next.setValue(RottenWoodBlock.NATURAL, true); // có ấu trùng
        level.setBlock(pos, stage < 2 ? state.setValue(STAGE, stage + 1) : next, 3);
    }
}
