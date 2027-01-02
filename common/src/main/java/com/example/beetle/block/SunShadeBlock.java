package com.example.beetle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Màn chắn nắng: đặt phía trên (cách tối đa 8 khối) để che nắng cho chỗ nuôi. */
public class SunShadeBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0, 13, 0, 16, 16, 16);

    public SunShadeBlock(Properties props) { super(props); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
