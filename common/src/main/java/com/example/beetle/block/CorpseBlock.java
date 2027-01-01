package com.example.beetle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Khối nhỏ chứa xác; không cản đường. */
public class CorpseBlock extends BeetleBlock {
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 3, 13);

    public CorpseBlock(Properties props) { super(props, CorpseBlockEntity::new); }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
