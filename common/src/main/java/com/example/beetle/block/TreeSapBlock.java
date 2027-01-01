package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Nhựa cây rỉ trên thân gỗ, dụ bọ tới ăn và tranh chỗ. FACING = hướng quay ra, thân cây ở phía sau. */
public class TreeSapBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public TreeSapBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Làm thân cây rỉ nhựa ở một mặt bên. @return false nếu không phải thân cây hoặc mặt đó bị che */
    public static boolean bleed(Level level, BlockPos log, Direction side) {
        if (side == Direction.UP || side == Direction.DOWN || !level.getBlockState(log).is(BlockTags.LOGS)) return false;
        BlockPos at = log.relative(side);
        if (!level.getBlockState(at).isAir()) return false;
        level.setBlock(at, BeetleContent.TREE_SAP.get().defaultBlockState().setValue(FACING, side), 3);
        return true;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(4, 3, 0, 12, 13, 1);
            case EAST -> Block.box(0, 3, 4, 1, 13, 12);
            case WEST -> Block.box(15, 3, 4, 16, 13, 12);
            default -> Block.box(4, 3, 15, 12, 13, 16);
        };
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())).is(BlockTags.LOGS);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        return canSurvive(state, level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    /** Nhựa khô dần. */
    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(12) == 0) level.removeBlock(pos, false);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            level.removeBlock(pos, false);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            ItemStack sap = new ItemStack(BeetleContent.SAP_BOTTLE.get());
            if (!player.getInventory().add(sap)) player.drop(sap, false);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1f, 0.8f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
