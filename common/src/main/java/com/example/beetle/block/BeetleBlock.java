package com.example.beetle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.BiFunction;

/** Block chung cho hộp nuôi, hộp ghép đôi, hộp đẻ, thùng ủ và tủ mát. */
public class BeetleBlock extends BaseEntityBlock {
    /** Hộp nuôi: độ ẩm. Thùng ủ: rỗng/nóng/chín. Tủ mát: tắt/bật. */
    public static final IntegerProperty LOOK = IntegerProperty.create("look", 0, 3);

    private final BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory;

    public BeetleBlock(Properties props, BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory) {
        super(props);
        this.factory = factory;
        registerDefaultState(stateDefinition.any().setValue(LOOK, 0));
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOOK);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof BeetleBlockEntity beetleEntity) beetleEntity.serverTick();
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof BeetleBlockEntity be) {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.isEmpty() && be.useItem(stack, player)) return InteractionResult.CONSUME;
            be.useEmpty(player, player.isShiftKeyDown());
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BeetleBlockEntity be) {
            be.removeContents().forEach(s -> Block.popResource(level, pos, s));
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
