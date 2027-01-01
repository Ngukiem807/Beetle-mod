package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Habitat;
import com.example.beetle.core.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.Random;

/** Gỗ mục trắng. Khối mọc tự nhiên (natural=true) có thể chứa bọ F0. */
public class RottenWoodBlock extends Block {
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");
    /** Số lần bị ấu trùng gặm: càng cao càng nhiều lỗ, quá 3 thì thành mùn đất. */
    public static final IntegerProperty EATEN = IntegerProperty.create("eaten", 0, 3);

    public static void eat(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof RottenWoodBlock)) return;
        int eaten = state.getValue(EATEN);
        level.setBlock(pos, eaten < 3 ? state.setValue(EATEN, eaten + 1) : Blocks.COARSE_DIRT.defaultBlockState(), 3);
    }

    public RottenWoodBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false).setValue(EATEN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NATURAL, EATEN);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (level.isClientSide || !state.getValue(NATURAL)) return;
        Random rng = new Random();
        float roll = rng.nextFloat();
        if (roll >= 0.35f) return;
        Species s = Habitat.pick(Climate.region(level, pos), x -> true, rng); // đúng loài của biome
        if (s == null) s = Species.KABUTO;
        BeetleData data = roll < 0.07f ? BeetleData.wildAdult(s, rng) : BeetleData.wildLarva(s, rng);
        popResource(level, pos, BeetleContent.beetleStack(data));
    }
}
