package com.example.beetle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiFunction;

/** Tủ mát điều nhiệt, cửa kính quay về phía người đặt. */
public class IncubatorBlock extends BeetleBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public enum Tier {
        MINI(4, 1, 800, 4), STANDARD(9, 1, 1400, 5), LARGE(18, 2, 3200, 5);

        public final int jarSlots, humidSlots, maxVolume, columns;
        Tier(int jarSlots, int humidSlots, int maxVolume, int columns) {
            this.jarSlots = jarSlots;
            this.humidSlots = humidSlots;
            this.maxVolume = maxVolume;
            this.columns = columns;
        }
        public int size() { return jarSlots + humidSlots; }
        public int rows() { return (jarSlots + columns - 1) / columns; }
    }

    public final Tier tier;
    private final VoxelShape shape;

    public IncubatorBlock(Properties props, Tier tier,
                          BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory) {
        super(props, factory);
        this.tier = tier;
        this.shape = tier == Tier.MINI ? Block.box(3, 0, 3, 13, 10, 13)
                : tier == Tier.STANDARD ? Block.box(1, 0, 1, 15, 15, 15) : Block.box(0, 0, 0, 16, 16, 16);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
}
