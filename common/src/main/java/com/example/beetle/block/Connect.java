package com.example.beetle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/** Nối khối cùng loại, cùng hướng thành một hệ (kệ dài, tủ mát khổng lồ). Trái/phải tính theo người đứng trước. */
public final class Connect {
    private Connect() {}

    public static final int MAX_HEIGHT = 4;
    public static final BooleanProperty LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right"),
            UP = BooleanProperty.create("up"), DOWN = BooleanProperty.create("down");

    public static BlockState update(BlockState state, BlockGetter level, BlockPos pos, DirectionProperty facing) {
        Direction f = state.getValue(facing);
        return state.setValue(LEFT, links(state, level.getBlockState(pos.relative(f.getClockWise())), facing))
                .setValue(RIGHT, links(state, level.getBlockState(pos.relative(f.getCounterClockWise())), facing))
                .setValue(UP, links(state, level.getBlockState(pos.above()), facing))
                .setValue(DOWN, links(state, level.getBlockState(pos.below()), facing));
    }

    private static boolean links(BlockState me, BlockState other, DirectionProperty facing) {
        return other.getBlock() == me.getBlock() && other.getValue(facing) == me.getValue(facing);
    }

    /** Chiều cao cột nếu đặt thêm khối này vào đây. */
    public static int column(BlockGetter level, BlockPos pos, Block block) {
        int height = 1;
        for (BlockPos p = pos.below(); level.getBlockState(p).getBlock() == block; p = p.below()) height++;
        for (BlockPos p = pos.above(); level.getBlockState(p).getBlock() == block; p = p.above()) height++;
        return height;
    }
}
