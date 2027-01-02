package com.example.beetle.block;

import com.example.beetle.power.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiFunction;

/** Máy có hình khối riêng (không phải khối đặc), dây điện nối vào được. */
public class MachineBlock extends BeetleBlock implements PowerNode {
    private final VoxelShape shape;

    public MachineBlock(Properties props, BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory,
                        VoxelShape shape) {
        super(props, factory);
        this.shape = shape;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
}
