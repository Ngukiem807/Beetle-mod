package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/** Kệ nuôi 2 tầng x 3 ô, ghép ngang dọc thành kệ dài, cao tối đa 4 khối. */
public class RackBlock extends BeetleBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public RackBlock(Properties props) {
        super(props, RackBlockEntity::new);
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
        if (Connect.column(context.getLevel(), context.getClickedPos(), this) > Connect.MAX_HEIGHT) return null;
        BlockState state = super.getStateForPlacement(context)
                .setValue(FACING, context.getHorizontalDirection().getOpposite());
        return Connect.update(state, context.getLevel(), context.getClickedPos(), FACING);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        return Connect.update(super.updateShape(state, direction, neighbor, level, pos, neighborPos),
                level, pos, FACING);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (player.getItemInHand(hand).is(BeetleContent.DEBUG_CLOCK.get())) {
            return super.use(state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof RackBlockEntity rack) {
            rack.click(player, hand, hit, state.getValue(FACING));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
