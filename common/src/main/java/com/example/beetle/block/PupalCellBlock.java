package com.example.beetle.block;

import com.example.beetle.core.Vessel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Khay kén nhân tạo. CARVE: 0 trống, 1 mút nguyên, 2-3 đang khoét, 4 khoét xong khô, 5 đã cấp ẩm. */
public class PupalCellBlock extends BeetleBlock implements VesselHolder {
    public static final IntegerProperty CARVE = IntegerProperty.create("carve", 0, 5);
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 7, 15);

    public PupalCellBlock(Properties props) {
        super(props, PupalCellBlockEntity::new);
    }

    @Override public Vessel.Kind kind() { return Vessel.Kind.CELL; }
    @Override public int volumeMl() { return 0; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CARVE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
