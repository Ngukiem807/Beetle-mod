package com.example.beetle.block;

import com.example.beetle.power.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiFunction;

/**
 * Tủ mát điều nhiệt. Bản tiêu chuẩn ghép được với nhau (cao tối đa 4) thành một hệ làm mát dùng chung.
 * Bản mini và công nghiệp chỉ còn để đọc thế giới cũ.
 */
public class IncubatorBlock extends BeetleBlock implements PowerNode {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public enum Tier {
        MINI(4, 1, 800, 4), STANDARD(9, 1, 1400, 3), LARGE(18, 2, 3200, 5);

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
        this.shape = tier == Tier.MINI ? Block.box(3, 0, 3, 13, 10, 13) : Block.box(0, 0, 0, 16, 16, 16);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(Connect.LEFT, false)
                .setValue(Connect.RIGHT, false).setValue(Connect.UP, false).setValue(Connect.DOWN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING, Connect.LEFT, Connect.RIGHT, Connect.UP, Connect.DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context)
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
        if (tier != Tier.STANDARD) return state;
        if (Connect.column(context.getLevel(), context.getClickedPos(), this) > Connect.MAX_HEIGHT) return null;
        return Connect.update(state, context.getLevel(), context.getClickedPos(), FACING);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        BlockState next = super.updateShape(state, direction, neighbor, level, pos, neighborPos);
        return tier == Tier.STANDARD ? Connect.update(next, level, pos, FACING) : next;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }
}
