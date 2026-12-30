package com.example.beetle.block;

import com.example.beetle.client.ClientScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
    /** Hũ nuôi: độ ẩm. Thùng ủ: rỗng/nóng/chín. Tủ mát: tắt/bật. */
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

    /** Đặt lại hũ/khay có dữ liệu thì hiện đúng trạng thái ngay. */
    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BeetleBlockEntity be) be.refresh();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof BeetleBlockEntity be)) return InteractionResult.PASS;
        ItemStack stack = player.getItemInHand(hand);
        // Shift + tay không: nhấc nguyên hũ/khay, giữ trọn dữ liệu bên trong
        if (be.portable() && player.isShiftKeyDown() && stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!level.isClientSide) {
                ItemStack item = be.toItem();
                be.markPickedUp();
                level.removeBlock(pos, false);
                BeetleBlockEntity.give(player, item);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) {
            if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && be instanceof RearingBoxBlockEntity) {
                ClientScreens.openVessel(pos);
            }
            return InteractionResult.SUCCESS;
        }
        if (!stack.isEmpty() && be.useItem(stack, player)) return InteractionResult.CONSUME;
        be.useEmpty(player, player.isShiftKeyDown());
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof BeetleBlockEntity be) {
            if (!be.portable()) {
                be.removeContents().forEach(s -> Block.popResource(level, pos, s));
            } else if (!be.pickedUp()) {
                be.onRoughBreak();
                Block.popResource(level, pos, be.toItem());
            }
        }
        super.onRemove(state, level, pos, newState, moving);
    }
}
