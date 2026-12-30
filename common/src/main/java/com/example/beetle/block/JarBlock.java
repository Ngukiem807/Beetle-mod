package com.example.beetle.block;

import com.example.beetle.core.BeetleData;
import com.example.beetle.core.Vessel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Hũ nuôi 500/800/1400/3200 ml và chai nấm Kinshi 800/1400 ml. */
public class JarBlock extends BeetleBlock implements VesselHolder {
    private final Vessel.Kind kind;
    private final int volumeMl;
    private final float[] inner; // x0, z0, x1, z1, chiều cao (pixel)
    private final VoxelShape shape;

    public JarBlock(Properties props, Vessel.Kind kind, int volumeMl, float[] inner) {
        super(props, RearingBoxBlockEntity::new);
        this.kind = kind;
        this.volumeMl = volumeMl;
        this.inner = inner;
        this.shape = Block.box(inner[0] - 1, 0, inner[1] - 1, inner[2] + 1, inner[4] + 2, inner[3] + 1);
    }

    @Override public Vessel.Kind kind() { return kind; }
    @Override public int volumeMl() { return volumeMl; }
    public float[] inner() { return inner; }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    /** Vụn mùn văng ra khi ấu trùng gặm. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof RearingBoxBlockEntity jar) || random.nextInt(3) != 0) return;
        BlockState soil = jar.soilState();
        if (soil == null) return;
        for (BeetleData b : jar.beetles()) {
            if (!b.isEating()) continue;
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, soil),
                    pos.getX() + 0.4 + random.nextDouble() * 0.2, pos.getY() + jar.soilHeight() + 0.05,
                    pos.getZ() + 0.4 + random.nextDouble() * 0.2, 0, 0.02, 0);
        }
    }
}
