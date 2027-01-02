package com.example.beetle.entity;

import com.example.beetle.item.Dissection;
import com.example.beetle.core.Mutation;
import com.example.beetle.item.MutationEffects;
import net.minecraft.world.item.Items;
import com.example.beetle.net.Notify;
import com.example.beetle.BeetleContent;
import com.example.beetle.block.Climate;
import com.example.beetle.block.CorpseBlockEntity;
import com.example.beetle.block.Attractors;
import com.example.beetle.block.TreeSapBlock;
import com.example.beetle.core.Sumo;
import net.minecraft.core.particles.ParticleTypes;
import com.example.beetle.core.BeetleData;
import com.example.beetle.core.BioTime;
import com.example.beetle.core.BiologySimulator;
import com.example.beetle.core.Habitat;
import com.example.beetle.core.Species;
import com.example.beetle.core.Stage;
import com.example.beetle.core.Temper;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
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
import java.util.List;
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
    private static final EntityDataAccessor<Integer> CLING =
            SynchedEntityData.defineId(BeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> CLING_SLOT =
            SynchedEntityData.defineId(BeetleEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> SNAPPING =
            SynchedEntityData.defineId(BeetleEntity.class, EntityDataSerializers.BOOLEAN);
    public static final int MAX_CLINGERS = 3;

    private boolean wantsFlight;    // bị đánh động thì cất cánh ngay
    private final Temper temper = new Temper();
    private int snapTicks, clingAge, sneakTicks;
    private Vec3 carrierPos;
    private Vec3 flightTarget;      // đích bay cố định (nguồn mùi)
    private int fightCooldown;

    private BeetleData data;        // bản gốc, chỉ có ở server
    private BeetleData clientData;  // bản đọc từ dữ liệu đồng bộ
    private boolean released;       // do người chơi thả: không tự biến mất
    private boolean perched;

    public BeetleEntity(EntityType<? extends BeetleEntity> type, Level level) {
        super(type, level);
        xpReward = 3;
    }

    @Override public boolean isAlwaysExperienceDropper() { return true; }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 2.0)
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
        applyHealth();
        entityData.set(DATA, d.save());
    }

    public void setReleased(boolean value) {
        released = value;
        if (value) {
            setPersistenceRequired();
            if (data != null) data.reared = true;
        }
    }

    /** Cá thể F0 hợp khí hậu tại vị trí này. */
    private static BeetleData wildAt(ServerLevelAccessor level, BlockPos pos, Random r) {
        Species s = Habitat.pick(Climate.region(level, pos), x -> true, r);
        if (s == null) s = Species.KABUTO;
        return BeetleData.wildAdult(s, r);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA, new CompoundTag());
        entityData.define(CLIMBING, false);
        entityData.define(FLYING, false);
        entityData.define(CLING, -1);
        entityData.define(CLING_SLOT, 0);
        entityData.define(SNAPPING, false);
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
        if (CLING.equals(key)) clingAge = 0;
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
        // bọ lưu từ bản cũ còn 6 máu
        applyHealth();
    }

    /** Bọ thường 2 máu; dòng Iron có giáp thép nên 12 máu. */
    private void applyHealth() {
        if (level().isClientSide || getAttribute(Attributes.MAX_HEALTH) == null) return;
        double max = data != null && data.mutation == Mutation.IRON ? 12.0 : 2.0;
        boolean full = getHealth() >= getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(max);
        setHealth(full ? (float) max : Math.min(getHealth(), (float) max));
    }

    public boolean isReleased() { return released; }

    @Override
    public boolean fireImmune() {
        BeetleData d = beetle();
        return d != null && d.mutation == Mutation.EMBER || super.fireImmune();
    }

    /** Hạt hiệu ứng riêng của từng dòng đột biến (chỉ ở client). */
    private void sparkle() {
        BeetleData d = beetle();
        if (d == null || d.mutation == Mutation.NONE || random.nextInt(6) != 0) return;
        var particle = switch (d.mutation) {
            case ENERGY -> ParticleTypes.ELECTRIC_SPARK;
            case EMBER -> ParticleTypes.FLAME;
            case FROST -> ParticleTypes.SNOWFLAKE;
            case CRYSTAL -> ParticleTypes.END_ROD;
            case GOLDEN, IRON -> ParticleTypes.WAX_ON;
            default -> ParticleTypes.SMOKE;
        };
        level().addParticle(particle, getX() + (random.nextDouble() - 0.5) * 0.4, getY() + 0.1 + random.nextDouble() * 0.25,
                getZ() + (random.nextDouble() - 0.5) * 0.4, 0, 0.01, 0);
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
        Habitat.Region region = Climate.region(level, pos);
        if (region == null) return false;
        BlockState ground = level.getBlockState(pos.below());
        if (!ground.isSolid() && !ground.is(BlockTags.LEAVES)) return false;
        if (!level.getLevel().isNight() && random.nextInt(8) != 0) return false;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 4, 3))) {
            if (level.getBlockState(p).is(BlockTags.LOGS)) return true;
        }
        // đất trống ít cây: thỉnh thoảng vẫn gặp bọ dưới đất
        boolean open = region == Habitat.Region.PLAINS || region == Habitat.Region.BADLANDS
                || region == Habitat.Region.SNOWY;
        return open && random.nextInt(6) == 0;
    }

    // ---------- Tick ----------

    @Override
    public void tick() {
        super.tick();
        if (isClinging()) {
            clingAge++;
            followCarrier();
        }
        if (level().isClientSide) {
            sparkle();
            return;
        }
        if (isClinging() && tickCount % 40 == 0 && data != null && carrier() != null) {
            MutationEffects.apply(carrier(), data.mutation);
        }
        temper.calm(1);
        if (fightCooldown > 0) fightCooldown--;
        if (snapTicks > 0 && --snapTicks == 0) entityData.set(SNAPPING, false);
        setClimbing((horizontalCollision || perched) && !isFlying() && !isClinging());
        if (data == null) {
            setBeetle(wildAt((ServerLevelAccessor) level(), blockPosition(), new Random(random.nextLong())));
        }
        // bọ hoang không già đi trong tự nhiên (không tự biến mất); đã bắt/nuôi thì vẫn theo vòng đời
        if (tickCount % AGE_INTERVAL != 0 || !data.isAlive() || !data.reared) return;
        Stage before = data.stage;
        BiologySimulator.ageFree(data, AGE_INTERVAL / BioTime.TICKS_PER_BIO_DAY);
        if (!data.isAlive()) {
            entityData.set(DATA, data.save());
            // bọ nuôi chết già: để lại xác thành khối nhỏ, sẽ phân huỷ nếu không ngâm cồn
            if (data.reared && level().getBlockState(blockPosition()).isAir()) {
                level().setBlock(blockPosition(), BeetleContent.CORPSE.get().defaultBlockState(), 3);
                if (level().getBlockEntity(blockPosition()) instanceof CorpseBlockEntity corpse) {
                    corpse.setSpecimen(data);
                }
                ExperienceOrb.award((ServerLevel) level(), position(), 3);
                discard();
                return;
            }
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
        goalSelector.addGoal(2, new ApproachLureGoal(this));
        goalSelector.addGoal(3, new SapFeedGoal(this));
        goalSelector.addGoal(4, new PerchOnTreeGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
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
            if (beetle.isClinging()) return false;
            if (!beetle.wantsFlight) {
                if (cooldown > 0) {
                    cooldown--;
                    return false;
                }
                // hoạt động chủ yếu về đêm
                if (beetle.getRandom().nextInt(beetle.level().isNight() ? 150 : 600) != 0) return false;
            }
            to = beetle.flightTarget != null ? beetle.flightTarget : pickTarget();
            beetle.flightTarget = null;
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
            return !beetle.isClinging() && ticks < duration + 10
                    && !(beetle.horizontalCollision && ticks > duration / 2)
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

    /** Ngửi thấy mồi lure hay thạch trên tay: bò tới rồi trèo lên người. */
    private static final class ApproachLureGoal extends Goal {
        private final BeetleEntity beetle;
        private Player player;
        private int cooldown;

        ApproachLureGoal(BeetleEntity beetle) {
            this.beetle = beetle;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private static boolean tempting(Player p) {
            for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()}) {
                if (s.is(BeetleContent.BEETLE_LURE.get()) || s.is(BeetleContent.BEETLE_JELLY.get())
                        || s.is(BeetleContent.PROTEIN_JELLY.get())) return true;
            }
            return false;
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            cooldown = 10;
            BeetleData d = beetle.data;
            if (d == null || d.stage != Stage.ADULT || beetle.isClinging() || beetle.isFlying()) return false;
            player = beetle.level().getNearestPlayer(beetle, 8);
            return player != null && tempting(player);
        }

        @Override
        public boolean canContinueToUse() {
            return !beetle.isClinging() && player != null && player.isAlive() && tempting(player)
                    && beetle.distanceToSqr(player.getX(), player.getY(), player.getZ()) < 100;
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            if (beetle.distanceToSqr(player.getX(), player.getY(), player.getZ()) > 1.7) {
                if (beetle.tickCount % 10 == 0) beetle.getNavigation().moveTo(player, 1.3);
            } else if (beetle.getRandom().nextInt(20) == 0) {
                beetle.climbOnto(player);
            }
        }

        @Override
        public void stop() {
            beetle.getNavigation().stop();
            player = null;
            cooldown = 100;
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
            if (beetle.isClinging()) return false;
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
            return !beetle.isClinging() && timer < 600 && trunk != null
                    && beetle.level().getBlockState(trunk).is(BlockTags.LOGS);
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

    // ---------- Nhựa cây và đấu vật ngoài tự nhiên ----------

    private boolean canWrestle() {
        return data != null && data.isAlive() && data.stage == Stage.ADULT && data.sex == BeetleData.Sex.MALE
                && data.species.hasWeapon() && fightCooldown == 0 && !isClinging();
    }

    /** Hai con đực gặp nhau ở chỗ ăn thì vật nhau; con thua bị hất văng, không con nào chết. */
    private void wrestle() {
        if (!canWrestle()) return;
        List<BeetleEntity> rivals = level().getEntitiesOfClass(BeetleEntity.class,
                getBoundingBox().inflate(1.2), e -> e != this && e.canWrestle());
        if (rivals.isEmpty()) return;
        BeetleEntity other = rivals.get(0);
        Random rng = new Random(random.nextLong());
        boolean mine = Sumo.winner(data, other.data, rng) == 0;
        BeetleEntity win = mine ? this : other, lose = mine ? other : this;
        win.data.wins++;
        win.entityData.set(DATA, win.data.save());
        win.fightCooldown = lose.fightCooldown = 1200;
        String move = Sumo.technique(win.data, rng);
        for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(8), x -> true)) {
            say(p, "Trên thân cây: " + win.data.species.vi + " " + move + " " + lose.data.species.vi + "!");
        }
        playSound(SoundEvents.WOOD_HIT, 1f, 1.7f);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.CRIT, getX(), getY() + 0.3, getZ(), 6, 0.2, 0.1, 0.2, 0.05);
        }
        lose.knockOff(win.position());
    }

    private void knockOff(Vec3 from) {
        perched = false;
        setNoGravity(false);
        Vec3 away = position().subtract(from);
        away = away.horizontalDistanceSqr() < 1.0E-4 ? new Vec3(0.3, 0, 0) : away.normalize().scale(0.35);
        setDeltaMovement(away.x, 0.28, away.z);
        wantsFlight = true;
    }

    /** Ngửi thấy nhựa cây (hoặc bẫy lắp ghép có mồi): bay tới, bám ăn và giành chỗ. */
    private static final class SapFeedGoal extends Goal {
        private final BeetleEntity beetle;
        private BlockPos food;
        private int timer, cooldown = 60;

        SapFeedGoal(BeetleEntity beetle) {
            this.beetle = beetle;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            BeetleData d = beetle.data;
            if (d == null || !d.isAlive() || d.stage != Stage.ADULT || beetle.isClinging()) return false;
            if (cooldown-- > 0) return false;
            cooldown = 100 + beetle.getRandom().nextInt(100);
            food = Attractors.nearest(beetle.level(), beetle.blockPosition(), 10);
            if (food == null) return false;
            Vec3 center = new Vec3(food.getX() + 0.5, food.getY() + 0.2, food.getZ() + 0.5);
            if (beetle.position().distanceToSqr(center) > 2.5) { // còn xa thì bay tới trước
                beetle.flightTarget = center;
                beetle.wantsFlight = true;
                cooldown = 10;
                return false;
            }
            return true;
        }

        @Override
        public void start() {
            timer = 0;
            beetle.perched = true;
            beetle.setNoGravity(true);
            beetle.getNavigation().stop();
            BlockState s = beetle.level().getBlockState(food);
            if (s.getBlock() instanceof TreeSapBlock) { // quay đầu vào thân cây
                float yaw = s.getValue(TreeSapBlock.FACING).getOpposite().toYRot();
                beetle.setYRot(yaw);
                beetle.yBodyRot = yaw;
            }
        }

        @Override
        public boolean canContinueToUse() {
            return timer < 600 && !beetle.isClinging() && !beetle.wantsFlight
                    && Attractors.attracts(beetle.level(), food);
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void tick() {
            timer++;
            beetle.setDeltaMovement(Vec3.ZERO);
            if (timer % 20 == 0) beetle.wrestle();
            if (timer % 100 == 0 && beetle.data != null) {
                beetle.data.jellyDays = Math.min(7, beetle.data.jellyDays + 0.5);
            }
        }

        @Override
        public void stop() {
            beetle.perched = false;
            beetle.setNoGravity(false);
            cooldown = 600;
        }
    }

    // ---------- Bò trên người ----------

    public boolean isClinging() { return entityData.get(CLING) >= 0; }
    public int clingSlot() { return entityData.get(CLING_SLOT); }
    public float clingAge() { return clingAge; }

    /** Người đang cõng con bọ, null nếu không có. */
    public Player carrier() {
        int id = entityData.get(CLING);
        return id >= 0 && level().getEntity(id) instanceof Player p ? p : null;
    }

    /** Cho bọ bò lên người. @return false nếu người đó đã cõng đủ 3 con */
    public boolean climbOnto(Player player) {
        List<BeetleEntity> others = level().getEntitiesOfClass(BeetleEntity.class,
                player.getBoundingBox().inflate(2.0), e -> e != this && e.carrier() == player);
        if (others.size() >= MAX_CLINGERS) {
            say(player, "Trên người đã có đủ bọ.");
            return false;
        }
        int slot = 0;
        while (slot < MAX_CLINGERS - 1 && taken(others, slot)) slot++;
        entityData.set(CLING, player.getId());
        entityData.set(CLING_SLOT, slot);
        clingAge = 0;
        sneakTicks = 0;
        carrierPos = player.position();
        perched = false;
        noPhysics = true;
        setNoGravity(true);
        getNavigation().stop();
        say(player, data.species.vi + " đang bò lên người bạn. Giữ Shift để gỡ xuống.");
        return true;
    }

    private static boolean taken(List<BeetleEntity> others, int slot) {
        for (BeetleEntity e : others) if (e.clingSlot() == slot) return true;
        return false;
    }

    private void detach(boolean flyOff) {
        entityData.set(CLING, -1);
        noPhysics = false;
        setNoGravity(false);
        wantsFlight = flyOff;
    }

    /**
     * Đường bò trên thân, tính theo hướng người cõng: {phải, cao, trước}: đùi, bụng, ngực, vai, đỉnh đầu.
     */
    private static final double[][] PATH = {
            {0.14, 0.55, 0.15}, {0.08, 0.95, 0.17}, {0.12, 1.25, 0.18}, {0.31, 1.50, 0.04}, {0.05, 2.02, 0.0}};

    /** Vị trí trên người: bò lên rồi bò xuống, mỗi lượt 20 giây. */
    public Vec3 clingOffset(float age, float bodyYaw, float heightScale) {
        float cycle = age % 800;
        double progress = (cycle > 400 ? 800 - cycle : cycle) / 400.0 * (PATH.length - 1);
        int i = Math.min(PATH.length - 2, (int) progress);
        double t = progress - i;
        double right = PATH[i][0] + (PATH[i + 1][0] - PATH[i][0]) * t;
        double up = PATH[i][1] + (PATH[i + 1][1] - PATH[i][1]) * t;
        double front = PATH[i][2] + (PATH[i + 1][2] - PATH[i][2]) * t;
        if (clingSlot() == 1) right = -right - 0.1;
        if (clingSlot() == 2) front = -front - 0.05; // con thứ ba bò sau lưng
        double yaw = bodyYaw * Math.PI / 180;
        double cos = Math.cos(yaw), sin = Math.sin(yaw);
        return new Vec3(-cos * right - sin * front, up * heightScale, -sin * right + cos * front);
    }

    /** Ở đoạn thân (đùi tới ngực) bọ bám thẳng đứng, lên vai và đầu thì nằm ngang. */
    public boolean clingUpright(float age) {
        float cycle = age % 800;
        return (cycle > 400 ? 800 - cycle : cycle) < 250;
    }

    private void followCarrier() {
        Player player = carrier();
        if (player == null) {
            if (!level().isClientSide) detach(false);
            return;
        }
        Vec3 offset = clingOffset(clingAge, player.yBodyRot, player.getBbHeight() / 1.8f);
        setPos(player.getX() + offset.x, player.getY() + offset.y, player.getZ() + offset.z);
        setDeltaMovement(Vec3.ZERO);
        yBodyRot = clingUpright(clingAge) ? player.yBodyRot + 180 : player.yBodyRot;
        if (!level().isClientSide) checkCarrier(player);
    }

    private void checkCarrier(Player player) {
        double moved = carrierPos == null ? 0 : player.position().distanceTo(carrierPos);
        carrierPos = player.position();
        if (!player.isAlive() || player.isSpectator() || moved > 6 || data == null || !data.isAlive()) {
            detach(false);
            return;
        }
        // giữ Shift: bọ nuôi bò về túi đồ, bọ hoang bay đi
        sneakTicks = player.isShiftKeyDown() ? sneakTicks + 1 : 0;
        if (sneakTicks >= 30) {
            if (released) {
                detach(false);
                pickUp(player);
            } else {
                detach(true);
            }
            return;
        }
        if (player.hurtTime > 0 || player.isInWater()) { // rung lắc mạnh: rơi ra
            detach(true);
            return;
        }
        // chạy nhảy làm bọ khó chịu; kẹp kìm có thể vô tình kẹp
        if (moved > 0.22) temper.disturb(0.04);
        if (clingAge % 60 == 0) tryPinch(player);
        if (!released && clingAge > 900) detach(true);
    }

    @Override
    public boolean isPushable() { return !isClinging() && super.isPushable(); }

    @Override
    protected void doPush(Entity other) {
        if (!isClinging()) super.doPush(other);
    }

    // ---------- Tính nóng ----------

    public boolean isSnapping() { return entityData.get(SNAPPING); }

    /** Người chơi vừa động vào bọ. */
    public void annoy(Player player, double amount) {
        temper.disturb(amount);
        tryPinch(player);
    }

    private void tryPinch(Player player) {
        if (data == null || data.stage != Stage.ADULT) return;
        boolean male = data.sex == BeetleData.Sex.MALE;
        if (random.nextDouble() >= temper.pinchChance(data.species, male, data.mandibleTied)) return;
        player.hurt(damageSources().mobAttack(this), Temper.pinchDamage(data.sizeMm, male));
        entityData.set(SNAPPING, true);
        snapTicks = 20;
        temper.calm(300); // kẹp xong thì dịu bớt
        playSound(SoundEvents.SPIDER_HURT, 0.6f, 1.8f);
        say(player, "Á! " + data.species.vi + " kẹp trúng tay bạn. Để yên cho nó nguôi, hoặc buộc kìm.");
    }

    // ---------- Tương tác ----------

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(BeetleContent.MANDIBLE_TIE.get()) && data != null) {
            if (!level().isClientSide) {
                data.mandibleTied = !data.mandibleTied;
                entityData.set(DATA, data.save());
                say(player, data.mandibleTied ? "Đã buộc kìm." : "Đã tháo dây buộc kìm.");
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        boolean protein = stack.is(BeetleContent.PROTEIN_JELLY.get());
        if (protein || stack.is(BeetleContent.BEETLE_JELLY.get())) {
            if (!level().isClientSide && data != null) {
                feed(player, stack, protein);
                annoy(player, 0.5);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND) {
            if (!level().isClientSide && data != null) {
                annoy(player, 1.2); // sờ nắn liên tục thì bọ bực
                if (player.isShiftKeyDown() && !isSnapping()) pickUp(player);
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
        say(player, "Muốn biết chỉ số hãy dùng kính lúp, cân hoặc thước. Shift + tay không để nhặt.");
    }

    private static void say(Player player, String message) {
        Notify.toast(player, message);
    }

    // ---------- Hành vi vật lý ----------

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        spawnAtLocation(new ItemStack(BeetleContent.CHITIN.get(), 1 + random.nextInt(2)));
        if (data == null) return;
        Dissection.extras(data, new java.util.Random()).forEach(this::spawnAtLocation);
        data.kill("Bị giết");
        // bọ nuôi luôn để lại xác làm tiêu bản, bọ hoang chỉ thỉnh thoảng còn nguyên
        if (released || data.reared || random.nextFloat() < 0.3f) spawnAtLocation(BeetleContent.beetleStack(data));
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) { return false; }

    /** Không despawn, giống vật nuôi. */
    @Override
    public boolean requiresCustomPersistence() { return true; }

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
        return d == null ? super.getTypeName() : Component.literal(d.mutation == Mutation.NONE
                ? d.species.vi : "★ " + d.mutation.displayName(d.species));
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
