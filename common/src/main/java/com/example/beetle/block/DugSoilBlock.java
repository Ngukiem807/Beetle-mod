package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Đất vừa bị đào (ấu trùng chui xuống hoặc người chơi xúc): đổi texture, một lúc sau tự lấp lại như cũ. */
public class DugSoilBlock extends Block {
    /** Đất gốc: 0 đất, 1 đất cỏ, 2 podzol. */
    public static final IntegerProperty ORIGIN = IntegerProperty.create("origin", 0, 2);

    public DugSoilBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(ORIGIN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ORIGIN);
    }

    private static int originOf(BlockState s) {
        if (s.is(Blocks.GRASS_BLOCK)) return 1;
        if (s.is(Blocks.PODZOL)) return 2;
        return s.is(Blocks.DIRT) || s.is(Blocks.COARSE_DIRT) ? 0 : -1;
    }

    public static boolean diggable(BlockState s) { return originOf(s) >= 0; }

    public static boolean dig(Level level, BlockPos pos) {
        int origin = originOf(level.getBlockState(pos));
        if (origin < 0) return false;
        level.setBlock(pos, BeetleContent.DUG_SOIL.get().defaultBlockState().setValue(ORIGIN, origin), 3);
        return true;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(5) != 0) return;
        Block back = switch (state.getValue(ORIGIN)) {
            case 1 -> Blocks.GRASS_BLOCK;
            case 2 -> Blocks.PODZOL;
            default -> Blocks.DIRT;
        };
        level.setBlock(pos, back.defaultBlockState(), 3);
    }
}
