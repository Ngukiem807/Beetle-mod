package com.example.beetle.block;

import com.example.beetle.power.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiFunction;

/** Bẫy trái cây và bẫy đèn: thân trụ hẹp hơn một khối. */
public class TrapBlock extends BeetleBlock implements PowerNode {
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 16, 14);

    public TrapBlock(Properties props, BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory) {
        super(props, factory);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
