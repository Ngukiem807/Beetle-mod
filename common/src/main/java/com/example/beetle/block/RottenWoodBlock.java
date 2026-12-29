package com.example.beetle.block;

import com.example.beetle.BeetleContent;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Gỗ mục trắng. Khối mọc tự nhiên (natural=true) có thể chứa bọ F0. */
public class RottenWoodBlock extends Block {
    public static final BooleanProperty NATURAL = BooleanProperty.create("natural");

    public RottenWoodBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(NATURAL, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NATURAL);
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              BlockEntity blockEntity, ItemStack tool) {
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
        if (level.isClientSide || !state.getValue(NATURAL)) return;
        Random rng = new Random();
        float roll = rng.nextFloat();
        if (roll >= 0.35f) return;
        boolean jungle = level.getBiome(pos).is(BiomeTags.IS_JUNGLE);
        List<Species> pool = Arrays.stream(Species.values()).filter(x -> x.jungle == jungle).toList();
        Species s = pool.get(rng.nextInt(pool.size()));
        BeetleData data = roll < 0.07f ? BeetleData.wildAdult(s, rng) : BeetleData.wildLarva(s, rng);
        popResource(level, pos, BeetleContent.beetleStack(data));
    }
}
