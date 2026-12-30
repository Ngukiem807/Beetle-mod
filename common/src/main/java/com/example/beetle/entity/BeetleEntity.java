package com.example.beetle.entity;

import com.example.beetle.BeetleContent;
import com.example.beetle.block.Climate;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BioTime;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Habitat;
import com.example.beetle.core.Species;
import com.example.beetle.core.Stage;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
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
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Random;

/** Bọ trưởng thành ngoài thế giới: bò, leo và bám thân cây. Dữ liệu sinh học giữ nguyên khi bắt/thả. */
public class BeetleEntity extends PathfinderMob {
    private static final EntityDataAccessor<CompoundTag> DATA =
            SynchedEntityData.defineId(BeetleEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<Boolean> CLIMBING =
            SynchedEntityData.defineId(BeetleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> FLYING =
            SynchedEntityData.defineId(BeetleEntity.class, EntityDataSerializers.BOOLEAN);
    private static final int AGE_INTERVAL = 200;
    private boolean wantsFlight;    // bị đánh động thì cất cánh ngay

    private BeetleData data;        // bản gốc, chỉ có ở server
    private BeetleData clientData;  // bản đọc từ dữ liệu đồng bộ
    private boolean released;       // do người chơi thả: không tự biến mất
    private boolean perched;

    public BeetleEntity(EntityType<? extends BeetleEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.14);
    }

    // ---------- Dữ liệu ----------

    public BeetleData beetle() {
        if (!level().isClientSide) return data;
        if (clientData == null) {
            CompoundTag tag = entityData.get(DATA);
            if (tag.contains("Species")) clientData = BeetleData.load(tag);
        }
        return clientData;
    }

    public void setBeetle(BeetleData d) {
        data = d;
        entityData.set(DATA, d.save());
    }

    public void setReleased(boolean value) {
        released = value;
        if (value) setPersistenceRequired();
    }

    /** Cá thể F0 hợp khí hậu tại vị trí này. */
    private static BeetleData wildAt(ServerLevelAccessor level, BlockPos pos, Random r) {
        Species s = Habitat.pick(Climate.zone(level, pos), x -> true, r);
        if (s == null) s = Species.KABUTO;
        return BeetleData.wildAdult(s, r);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA, new CompoundTag());
        entityData.define(CLIMBING, false);
        entityData.define(FLYING, false);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA.equals(key)) clientData = null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (data != null) tag.put(BeetleContent.NBT_KEY, data.save());
        tag.putBoolean("Released", released);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setNoGravity(false); // phòng khi được lưu lúc đang bám cây
        if (tag.contains(BeetleContent.NBT_KEY)) setBeetle(BeetleData.load(tag.getCompound(BeetleContent.NBT_KEY)));
        // Spawn egg theo loài truyền "SpawnSpecies" qua EntityTag
        if (tag.contains("SpawnSpecies")) {
            for (Species s : Species.values()) {
                if (s.name().equals(tag.getString("SpawnSpecies"))) {
                    setBeetle(BeetleData.wildAdult(s, new Random(random.nextLong())));
                }
            }
        }
        setReleased(tag.getBoolean("Released"));
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType reason, SpawnGroupData spawnData, CompoundTag tag) {
        setBeetle(wildAt(level, blockPosition(), new Random(random.nextLong())));
        return super.finalizeSpawn(level, difficulty, reason, spawnData, tag);
    }

    /** Điều kiện sinh tự nhiên: gần thân cây, chủ yếu vào ban đêm. */
    public static boolean checkSpawn(EntityType<BeetleEntity> type, ServerLevelAccessor level,
                                     MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL && reason != MobSpawnType.CHUNK_GENERATION) return true;
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.isSolid() && !ground.is(BlockTags.LEAVES)) return false;
        if (!level.getLevel().isNight() && random.nextInt(8) != 0) return false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 4, 3))) {
            if (level.getBlockState(p).is(BlockTags.LOGS)) return true;
        }
        return false;
    }

    // ---------- Tick ----------

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        setClimbing((horizontalCollision || perched) && !isFlying());
        if (data == null) {
            setBeetle(wildAt((ServerLevelAccessor) level(), blockPosition(), new Random(random.nextLong())));
        }
        if (tickCount % AGE_INTERVAL != 0 || !data.isAlive()) return;
        Stage before = data.stage;
        BiologySimulator.ageFree(data, AGE_INTERVAL / BioTime.TICKS_PER_BIO_DAY);
        if (!data.isAlive()) {
            entityData.set(DATA, data.save());
            hurt(damageSources().generic(), Float.MAX_VALUE);
        } else if (before != data.stage) {
            entityData.set(DATA, data.save());
        }
    }

    // ---------- AI ----------

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new FlightGoal(this));
        goalSelector.addGoal(2, new PerchOnTreeGoal(this));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean onClimbable() { return isClimbing(); }

    public boolean isClimbing() { return entityData.get(CLIMBING); }

    private void setClimbing(boolean value) { entityData.set(CLIMBING, value); }

    public boolean isFlying() { return entityData.get(FLYING); }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && isAlive()) wantsFlight = true;
        return hurt;
    }

    /** Bay quãng ngắn theo đường vòng cung, tối đa 16 khối, ưu tiên đáp cạnh thân cây. */
    private static final class FlightGoal extends Goal {
        private static final double MIN_RANGE = 5, MAX_RANGE = 16, SPEED = 0.3;
        private final BeetleEntity beetle;
        private Vec3 from, to;
        private int ticks, duration, cooldown = 100;

        FlightGoal(BeetleEntity beetle) {
            this.beetle = beetle;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            BeetleData d = beetle.data;
            if (d == null || !d.isAlive() || d.stage != Stage.ADULT) return false; // bọ non, ngủ đông không bay
            if (!beetle.wantsFlight) {
                if (cooldown > 0) {
                    cooldown--;
                    return false;
                }
                // hoạt động chủ yếu về đêm
                if (beetle.getRandom().nextInt(beetle.level().isNight() ? 150 : 600) != 0) return false;
            }
            to = pickTarget();
            return to != null;
        }

        private Vec3 pickTarget() {
            RandomSource random = beetle.getRandom();
            Vec3 pos = beetle.position();
            Level level = beetle.level();
            for (int i = 0; i < 24; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double range = MIN_RANGE + random.nextDouble() * (MAX_RANGE - MIN_RANGE);
                BlockPos p = BlockPos.containing(pos.x + Math.cos(angle) * range, pos.y + random.nextInt(5) - 2,
                        pos.z + Math.sin(angle) * range);
                if (!level.getBlockState(p).isAir()) continue;
                boolean trunk = level.getBlockState(p.north()).is(BlockTags.LOGS)
                        || level.getBlockState(p.south()).is(BlockTags.LOGS)
                        || level.getBlockState(p.east()).is(BlockTags.LOGS)
                        || level.getBlockState(p.west()).is(BlockTags.LOGS);
                if (trunk || i >= 12 && !level.getBlockState(p.below()).isAir()) {
                    return new Vec3(p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5);
                }
            }
            return null;
        }

        @Override
        public void start() {
            from = beetle.position();
            ticks = 0;
            duration = Math.max(20, (int) (from.distanceTo(to) / SPEED));
            beetle.wantsFlight = false;
            beetle.perched = false;
            beetle.getNavigation().stop();
            beetle.setNoGravity(true);
            beetle.entityData.set(FLYING, true);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < duration + 10 && !(beetle.horizontalCollision && ticks > duration / 2)
                    && beetle.data != null && beetle.data.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            ticks++;
            double t = Math.min(1, (double) ticks / duration);
            double arc = Math.min(2.5, from.distanceTo(to) * 0.18);
            Vec3 point = from.add(to.subtract(from).scale(t)).add(0, Math.sin(Math.PI * t) * arc, 0);
            Vec3 step = point.subtract(beetle.position());
            if (step.length() > 0.5) step = step.normalize().scale(0.5);
            if (beetle.horizontalCollision) step = step.add(0, 0.2, 0); // vượt chướng ngại
            beetle.setDeltaMovement(step);
            if (step.horizontalDistanceSqr() > 1.0E-4) {
                float yaw = (float) (Mth.atan2(step.z, step.x) * 180 / Math.PI) - 90;
                beetle.setYRot(yaw);
                beetle.yBodyRot = yaw;
            }
        }

        @Override
        public void stop() {
            beetle.setNoGravity(false);
            beetle.entityData.set(FLYING, false);
            cooldown = 200 + beetle.getRandom().nextInt(400);
        }
    }

    /** Đi tới một thân cây, leo lên và bám yên một lúc. */
    private static final class PerchOnTreeGoal extends Goal {
        private final BeetleEntity beetle;
        private BlockPos trunk;
        private int timer, cooldown;

        PerchOnTreeGoal(BeetleEntity beetle) {
            this.beetle = beetle;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 100 + beetle.getRandom().nextInt(200);
            trunk = findTrunk();
            return trunk != null;
        }

        private BlockPos findTrunk() {
            BlockPos origin = beetle.blockPosition();
            BlockPos best = null;
            double bestDistance = Double.MAX_VALUE;
            for (BlockPos p : BlockPos.betweenClosed(origin.offset(-4, 0, -4), origin.offset(4, 2, 4))) {
                if (!beetle.level().getBlockState(p).is(BlockTags.LOGS)) continue;
                double d = p.distSqr(origin);
                if (d < bestDistance) {
                    bestDistance = d;
                    best = p.immutable();
                }
            }
            return best;
        }

        @Override
        public boolean canContinueToUse() {
            return timer < 600 && trunk != null && beetle.level().getBlockState(trunk).is(BlockTags.LOGS);
        }

        @Override
        public void start() {
            timer = 0;
            beetle.getNavigation().moveTo(trunk.getX() + 0.5, trunk.getY(), trunk.getZ() + 0.5, 1.0);
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            timer++;
            if (beetle.perched) {
                beetle.setDeltaMovement(Vec3.ZERO);
                return;
            }
            double dx = trunk.getX() + 0.5 - beetle.getX(), dz = trunk.getZ() + 0.5 - beetle.getZ();
            if (dx * dx + dz * dz > 2.0) return; // còn đang đi tới
            beetle.getNavigation().stop();
            beetle.getMoveControl().setWantedPosition(trunk.getX() + 0.5, beetle.getY(), trunk.getZ() + 0.5, 1.0);
            if (beetle.horizontalCollision && beetle.getY() >= trunk.getY() + 0.6) {
                beetle.perched = true;
                beetle.setNoGravity(true);
            }
        }

        @Override
        public void stop() {
            beetle.perched = false;
            beetle.setNoGravity(false);
            beetle.getNavigation().stop();
            trunk = null;
        }
    }

    // ---------- Tương tác ----------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean protein = stack.is(BeetleContent.PROTEIN_JELLY.get());
        if (protein || stack.is(BeetleContent.BEETLE_JELLY.get())) {
            if (!level().isClientSide && data != null) feed(player, stack, protein);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!level().isClientSide && data != null) {
                if (player.isShiftKeyDown()) pickUp(player);
                else describe(player);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand); // vợt bắt bọ xử lý ở InsectNetItem
    }

    private void feed(Player player, ItemStack stack, boolean protein) {
        if (data.stage == Stage.DORMANT) {
            BiologySimulator.disturbDormant(data, new Random());
            say(player, "Bọ đang ngủ đông bị stress!");
        } else if (data.stage == Stage.ADULT) {
            data.jellyStock += 5;
            if (protein) data.proteinFeeds++;
            say(player, "Đã cho ăn.");
        } else {
            say(player, "Vỏ còn mềm, chưa chịu ăn.");
            return;
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        entityData.set(DATA, data.save());
    }

    /** Bọ đã từng được nuôi thì bắt tay được; bọ hoang phải dùng vợt. */
    private void pickUp(Player player) {
        if (!released) {
            say(player, "Bọ hoang rất nhát, hãy dùng vợt bắt côn trùng.");
            return;
        }
        disturbBeforeCatch();
        ItemStack out = BeetleContent.beetleStack(data);
        if (!player.getInventory().add(out)) player.drop(out, false);
        discard();
    }

    /** Bắt bọ non hoặc bọ đang ngủ đông làm chúng bị tổn hại. */
    public void disturbBeforeCatch() {
        if (data == null) return;
        BiologySimulator.disturbTeneral(data, new Random());
        BiologySimulator.disturbDormant(data, new Random());
    }

    private void describe(Player player) {
        say(player, String.format(Locale.ROOT, "%s %s | %.1f mm | %s | %s%s",
                data.species.vi, data.sex == BeetleData.Sex.MALE ? "♂" : "♀", data.sizeMm,
                data.generationLabel(), data.stageLabel(),
                data.deformed ? " | " + data.deformity.label : ""));
    }

    private static void say(Player player, String message) {
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.YELLOW));
    }

    // ---------- Hành vi vật lý ----------

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (data == null) return;
        data.kill("Bị giết");
        spawnAtLocation(BeetleContent.beetleStack(data));
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) { return !released; }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override
    public MobType getMobType() { return MobType.ARTHROPOD; }

    @Override
    public int getMaxSpawnClusterSize() { return 2; }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions dimensions) { return 0.15f; }

    @Override
    protected Component getTypeName() {
        BeetleData d = beetle();
        return d == null ? super.getTypeName() : Component.literal(d.species.vi);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.SPIDER_STEP, 0.05f, 1.6f);
    }
}
