package com.example.beetle.entity;

import com.example.beetle.core.Mutation;
import com.example.beetle.net.Notify;
import com.example.beetle.BeetleContent;
import com.example.beetle.block.DugSoilBlock;
import net.minecraft.world.level.GameRules;
import com.example.beetle.block.Climate;
import com.example.beetle.block.DeadLogBlock;
import com.example.beetle.block.RottenWoodBlock;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BioTime;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Environment;
import com.example.beetle.core.Habitat;
import com.example.beetle.core.Species;
import com.example.beetle.core.Stage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Random;

/**
 * Ấu trùng sống ngoài tự nhiên: bò chậm, đào xuống đất/gỗ mục, gặm gỗ, lớn dần rồi hoá thành bọ.
 * Chỉ sinh ở biome của loài, rất mong manh (1 máu).
 */
public class LarvaEntity extends PathfinderMob {
    private static final EntityDataAccessor<CompoundTag> DATA =
            SynchedEntityData.defineId(LarvaEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> BURROWED =
            SynchedEntityData.defineId(LarvaEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int AGE_INTERVAL = 200;

    private BeetleData data;
    private BeetleData clientData;
    private int surfaceTicks = 100; // thời gian trên mặt đất trước khi lại đào xuống

    public LarvaEntity(EntityType<? extends LarvaEntity> type, Level level) {
        super(type, level);
        xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 1.0)
                .add(Attributes.MOVEMENT_SPEED, 0.06);
    }

    public BeetleData larva() {
        if (!level().isClientSide) return data;
        if (clientData == null) {
            CompoundTag tag = entityData.get(DATA);
            if (tag.contains("Species")) clientData = BeetleData.load(tag);
        }
        return clientData;
    }

    public void setLarva(BeetleData d) {
        data = d;
        entityData.set(DATA, d.save());
    }

    public boolean burrowed() { return entityData.get(BURROWED); }

    private static BeetleData wildAt(ServerLevelAccessor level, BlockPos pos, Random r) {
        Species s = Habitat.pick(Climate.region(level, pos), x -> true, r);
        return BeetleData.wildLarva(s == null ? Species.KABUTO : s, r);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA, new CompoundTag());
        entityData.define(BURROWED, false);
    }

    /** Thời điểm client nhận dữ liệu gần nhất, để hoạt ảnh chuyển giai đoạn chạy tiếp. */
    private int dataTick;

    public float daysSinceSync() { return (float) ((tickCount - dataTick) / BioTime.TICKS_PER_BIO_DAY); }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA.equals(key)) {
            clientData = null;
            dataTick = tickCount;
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (data != null) tag.put(BeetleContent.NBT_KEY, data.save());
        tag.putBoolean("Burrowed", burrowed());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains(BeetleContent.NBT_KEY)) setLarva(BeetleData.load(tag.getCompound(BeetleContent.NBT_KEY)));
        entityData.set(BURROWED, tag.getBoolean("Burrowed"));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, SpawnGroupData spawnData, CompoundTag tag) {
        setLarva(wildAt(level, blockPosition(), new Random(random.nextLong())));
        return super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
    }

    private static boolean diggable(BlockState s) {
        return s.is(BlockTags.DIRT) || s.getBlock() instanceof RottenWoodBlock || s.getBlock() instanceof DeadLogBlock;
    }

    /** Sinh trên đất hoặc gỗ mục gần thân cây, đúng biome của loài. */
    public static boolean checkSpawn(EntityType<LarvaEntity> type, ServerLevelAccessor level,
                                     MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return true;
        if (Climate.region(level, pos) == null || !diggable(level.getBlockState(pos.below()))
                || random.nextInt(3) != 0) return false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 2, 3))) {
            BlockState s = level.getBlockState(p);
            if (s.is(BlockTags.LOGS) || s.getBlock() instanceof RottenWoodBlock
                    || s.getBlock() instanceof DeadLogBlock) return true;
        }
        return false;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (burrowed() && random.nextInt(25) == 0) { // đất đùn lên quanh miệng hang
                level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK,
                                level().getBlockState(blockPosition().below())),
                        getX(), getY() + 0.05, getZ(), 0, 0.04, 0);
            }
            return;
        }
        if (data == null) setLarva(wildAt((ServerLevelAccessor) level(), blockPosition(), new Random(random.nextLong())));
        dig();
        if (tickCount % AGE_INTERVAL == 0) grow();
    }

    /** Đào xuống, nằm dưới gặm gỗ, thỉnh thoảng lại trồi lên (nhất là đêm, mưa). */
    private void dig() {
        BlockPos below = blockPosition().below();
        if (burrowed()) {
            getNavigation().stop();
            setDeltaMovement(getDeltaMovement().multiply(0, 1, 0));
            if (tickCount % 100 == 0 && random.nextInt(12) == 0) {
                for (BlockPos p : BlockPos.betweenClosed(below.offset(-1, 0, -1), below.offset(1, 1, 1))) {
                    if (level().getBlockState(p).getBlock() instanceof RottenWoodBlock) {
                        RottenWoodBlock.eat(level(), p.immutable());
                        break;
                    }
                }
            }
            boolean restless = level().isNight() || level().isRainingAt(blockPosition());
            if (!diggable(level().getBlockState(below)) || random.nextInt(restless ? 1200 : 4000) == 0) {
                entityData.set(BURROWED, false);
                surfaceTicks = 200 + random.nextInt(400);
            }
        } else if (surfaceTicks-- <= 0 && onGround() && diggable(level().getBlockState(below))) {
            entityData.set(BURROWED, true);
            if (level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) DugSoilBlock.dig(level(), below);
            playSound(SoundEvents.GRAVEL_PLACE, 0.3f, 1.4f);
        }
    }

    private void grow() {
        Species s = data.species;
        double temp = (s.tempLo + s.tempHi) / 2; // dưới đất tự tìm chỗ nhiệt vừa phải
        double humidity = (s.humidLo + s.humidHi) / 2;
        Stage before = data.stage;
        BiologySimulator.onBiologicalTick(data, new Environment(temp, temp, humidity, 0.8, false),
                AGE_INTERVAL / BioTime.TICKS_PER_BIO_DAY, new Random(random.nextLong()));
        data.cellBroken = false;
        if (!data.isAlive()) {
            hurt(damageSources().generic(), Float.MAX_VALUE);
        } else if (data.stage == Stage.TENERAL) { // chui lên thành bọ
            BeetleEntity beetle = BeetleContent.BEETLE_ENTITY.get().create(level());
            if (beetle == null) return;
            beetle.moveTo(getX(), getY(), getZ(), getYRot(), 0);
            beetle.setBeetle(data);
            level().addFreshEntity(beetle);
            discard();
        } else if (before != data.stage) {
            entityData.set(DATA, data.save());
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean scoop = stack.is(BeetleContent.SOIL_SCOOP.get());
        if (scoop || stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!level().isClientSide && data != null) {
                if (scoop || player.isShiftKeyDown()) {
                    collect(player);
                } else {
                    Notify.toast(player, "Dùng kính lúp, cân hoặc thước để xem chỉ số. Shift hoặc xẻng để bắt.");
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** Bắt thành item (tay, xẻng hoặc vợt). */
    public void collect(Player player) {
        if (data == null || !isAlive()) return;
        ItemStack out = BeetleContent.beetleStack(data);
        if (!player.getInventory().add(out)) player.drop(out, false);
        discard();
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(BeetleContent.FRASS.get(), 1 + random.nextInt(2)));
        if (data == null) return;
        data.kill("Bị giết");
        if (data.reared || random.nextFloat() < 0.3f) spawnAtLocation(BeetleContent.beetleStack(data));
    }

    @Override public boolean isAlwaysExperienceDropper() { return true; }
    @Override public boolean removeWhenFarAway(double distanceSquared) { return false; }
    @Override public boolean requiresCustomPersistence() { return true; }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }
    @Override public MobType getMobType() { return MobType.ARTHROPOD; }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) { return 0.1f; }

    @Override
    protected Component getTypeName() {
        BeetleData d = larva();
        return d == null ? super.getTypeName() : Component.literal("Ấu trùng " + (d.mutation == Mutation.NONE
                ? d.species.vi : "★ " + d.mutation.displayName(d.species)));
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SLIME_SQUISH_SMALL; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SLIME_SQUISH_SMALL; }
}
