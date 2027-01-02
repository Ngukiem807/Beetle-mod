package com.example.beetle.block;

import com.example.beetle.power.PowerNode;
import com.example.beetle.power.Wire;
import net.minecraft.world.item.BlockItem;
import com.example.beetle.BeetleContent;
import com.example.beetle.client.ClientScreens;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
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
public class BeetleBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    /** Đặt trong nước thì nước vẫn tràn quanh khối, như bậc đá. */
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    /** Hũ nuôi: độ ẩm. Thùng ủ: rỗng/nóng/chín. Tủ mát: tắt/bật. */
    public static final IntegerProperty LOOK = IntegerProperty.create("look", 0, 3);

    private final BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory;

    public BeetleBlock(Properties props, BiFunction<BlockPos, BlockState, ? extends BeetleBlockEntity> factory) {
        super(props);
        this.factory = factory;
        registerDefaultState(stateDefinition.any().setValue(LOOK, 0).setValue(WATERLOGGED, false));
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LOOK, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean water = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;
        return defaultBlockState().setValue(WATERLOGGED, water);
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, direction, neighbor, level, pos, neighborPos);
    }

    /** Máy cấp ẩm đang chạy thì phun sương. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getBlock() == BeetleContent.HUMIDIFIER.get() && state.getValue(LOOK) == 1) {
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                    (random.nextDouble() - 0.5) * 0.02, 0.03, (random.nextDouble() - 0.5) * 0.02);
        }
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
        // cầm dây điện bấm vào máy hoặc tường luồn dây: nhường cho việc đặt dây
        if (this instanceof PowerNode && stack.getItem() instanceof BlockItem item && item.getBlock() instanceof Wire) {
            return InteractionResult.PASS;
        }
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
        // Đồng hồ thử nghiệm: tua 10 ngày Minecraft cho riêng khối được bấm
        if (stack.is(BeetleContent.DEBUG_CLOCK.get()) && player.getAbilities().instabuild) {
            if (!level.isClientSide) {
                be.skip(BeetleBlockEntity.SKIP_DAYS, true);
                BeetleBlockEntity.say(player, "Đã tua 10 ngày Minecraft (tự giữ ẩm, thay mùn). Shift để tua mà không chăm.");
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level.isClientSide) {
            if (be instanceof BeetleContainerBlockEntity && (stack.isEmpty() && hand == InteractionHand.MAIN_HAND
                    || stack.is(BeetleContent.MAGNIFIER.get()))) {
                ClientScreens.openVessel(pos);
            }
            return InteractionResult.SUCCESS;
        }
        if (be instanceof BeetleContainerBlockEntity && stack.is(BeetleContent.MAGNIFIER.get())) {
            return InteractionResult.CONSUME; // client đã mở bảng soi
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
