package net.starseed.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The star titan. It walks after whoever is nearest, slams a ring of light out along the ground when they are close (jump it), lifts and
 * throws a boulder when they are far, and below half its health is angry: quicker, and rocks fall around it.
 */
public class TitanEntity extends Monster {
    /** What it is in the middle of. */
    public static final int WALK = 0, SLAM = 1, THROW = 2;
    /** The ticks into a move at which it strikes, and at which it is over. */
    public static final int SLAM_HITS = 30, SLAM_OVER = 52, THROW_LETS_GO = 28, THROW_OVER = 46;
    public static final float HEALTH = 600;
    /** How far the slam's ring runs, and how far it goes each tick. */
    private static final double RING_FROM = 2.0, RING_TO = 12.0, RING_STEP = 0.55;

    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(TitanEntity.class, EntityDataSerializers.INT);

    private final ServerBossEvent bar;
    private final Set<UUID> struck = new HashSet<>();
    /** Ticks into the move: the server's count decides what happens, the client's what is drawn. */
    private int moveTicks;
    private int slamWait = 60, throwWait = 100, meleeWait, fallWait = 60;

    public TitanEntity(EntityType<? extends TitanEntity> type, Level level) {
        super(type, level);
        xpReward = 0; // Arena gives the experience to everyone who fought
        bar = new ServerBossEvent(UUID.randomUUID(), getDisplayName(), BossEvent.BossBarColor.PURPLE,
                BossEvent.BossBarOverlay.NOTCHED_10);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ATTACK_DAMAGE, 16)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1)
                .add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.ARMOR, 8)
                .add(Attributes.ARMOR_TOUGHNESS, 4)
                .add(Attributes.STEP_HEIGHT, 1.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOVE, WALK);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
        super.onSyncedDataUpdated(accessor);
        if (MOVE.equals(accessor) && level() != null && level().isClientSide()) moveTicks = 0;
    }

    public int move() {
        return entityData.get(MOVE);
    }

    public int moveTicks() {
        return moveTicks;
    }

    public boolean angry() {
        return getHealth() <= getMaxHealth() / 2;
    }

    /** Starts a move. The game's tests use this too. */
    public void begin(int move) {
        entityData.set(MOVE, move);
        moveTicks = 0;
        struck.clear();
        if (move != WALK) playSound(SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, move == SLAM ? 0.7F : 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && move() != WALK) moveTicks++;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (level.dimension().equals(Arena.LEVEL) && !Arena.current(level, this)) {
            discard();
            return;
        }
        bar.setProgress(getHealth() / getMaxHealth());
        bar.setColor(angry() ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.PURPLE);
        ServerPlayer target = nearest(level);
        setTarget(target);
        if (slamWait > 0) slamWait--;
        if (throwWait > 0) throwWait--;
        if (meleeWait > 0) meleeWait--;
        if (angry() && target != null && --fallWait <= 0) {
            rockFall(level, target);
            fallWait = 45;
        }
        if (move() == WALK) walk(level, target);
        else strike(level, target);
    }

    private void walk(ServerLevel level, ServerPlayer target) {
        if (target == null) {
            getNavigation().stop();
            return;
        }
        getLookControl().setLookAt(target, 30.0F, 30.0F);
        double away = Math.hypot(target.getX() - getX(), target.getZ() - getZ());
        // Whoever has built up out of the ring's way is thrown at, near or far
        boolean high = target.getY() > getY() + 3;
        if (slamWait == 0 && away < 7 && !high) {
            begin(SLAM);
        } else if (throwWait == 0 && (away > 6 || high)) {
            begin(THROW);
        } else if (away > 3.0) {
            if (tickCount % 10 == 0) getNavigation().moveTo(target, angry() ? 1.35 : 1.0);
        } else if (meleeWait == 0 && Math.abs(target.getY() - getY()) < 4) {
            doHurtTarget(level, target);
            meleeWait = angry() ? 20 : 30;
        }
    }

    private void strike(ServerLevel level, ServerPlayer target) {
        getNavigation().stop();
        boolean slam = move() == SLAM;
        moveTicks++;
        // It turns after its target until it strikes
        if (target != null && moveTicks < (slam ? SLAM_HITS : THROW_LETS_GO)) face(target);
        if (slam) {
            if (moveTicks == SLAM_HITS) playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
            if (moveTicks >= SLAM_HITS) ring(level, RING_FROM + (moveTicks - SLAM_HITS) * RING_STEP);
            if (moveTicks >= SLAM_OVER) {
                slamWait = angry() ? 70 : 110;
                begin(WALK);
            }
        } else {
            if (moveTicks == THROW_LETS_GO && target != null) throwAt(level, target);
            if (moveTicks >= THROW_OVER) {
                throwWait = angry() ? 60 : 110;
                begin(WALK);
            }
        }
    }

    private void face(ServerPlayer target) {
        float yaw = (float) Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90.0F;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    /** One step of the slam's ring: it catches whoever is standing where it passes, once. */
    private void ring(ServerLevel level, double radius) {
        if (radius > RING_TO) return;
        int colour = angry() ? 0xFF6A3A : 0x2FD6CF;
        int points = (int) (radius * 10);
        for (int i = 0; i < points; i++) {
            double turn = i * Math.PI * 2 / points;
            double x = getX() + Math.cos(turn) * radius, z = getZ() + Math.sin(turn) * radius;
            // Sparks last a moment, so the edge to be jumped stays sharp; the colour trails behind it, thinly
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, getY() + 0.2, z, 1, 0, 0, 0, 0);
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, x, getY() + 0.45, z, 1, 0, 0, 0, 0);
            if (i % 3 == 0) level.sendParticles(new DustParticleOptions(colour, 0.9F), x, getY() + 0.15, z, 1, 0, 0, 0, 0);
        }
        for (ServerPlayer player : fighters(level)) {
            double away = Math.hypot(player.getX() - getX(), player.getZ() - getZ());
            // Whoever is off the ground as it passes is over it
            if (Math.abs(away - radius) > RING_STEP + 0.3 || player.getY() > getY() + 0.6 || struck.contains(player.getUUID())) {
                continue;
            }
            struck.add(player.getUUID());
            if (player.hurtServer(level, damageSources().mobAttack(this), 14.0F)) {
                Vec3 out = new Vec3(player.getX() - getX(), 0, player.getZ() - getZ()).normalize();
                player.push(out.x * 0.8, 0.7, out.z * 0.8);
                player.syncVelocity = true;
            }
        }
    }

    private void throwAt(ServerLevel level, ServerPlayer target) {
        double side = Math.toRadians(getYRot());
        // from above its left shoulder, where the arm holds it
        Vec3 from = position().add(Math.cos(side) * 2.6, 6.8, Math.sin(side) * 2.6);
        TitanBoulder.launch(level, this, from, target.position().add(0, 0.5, 0), 1.0F);
        playSound(SoundEvents.TRIDENT_THROW.value(), 2.0F, 0.5F);
    }

    /** A few rocks, aimed by the floor where they will land. */
    private void rockFall(ServerLevel level, ServerPlayer target) {
        for (int i = 0; i < 3; i++) {
            double spread = i == 0 ? 0 : 6;
            Vec3 at = target.position().add((random.nextDouble() - 0.5) * 2 * spread, 0, (random.nextDouble() - 0.5) * 2 * spread);
            TitanBoulder.drop(level, this, at.add(0, 16 + i * 3, 0), 0.55F);
            level.sendParticles(ParticleTypes.FLAME, at.x, getY() + 0.1, at.z, 24, 0.6, 0.02, 0.6, 0);
        }
    }

    private ServerPlayer nearest(ServerLevel level) {
        ServerPlayer best = null;
        for (ServerPlayer player : fighters(level)) {
            if (distanceToSqr(player) < 64 * 64 && (best == null || distanceToSqr(player) < distanceToSqr(best))) best = player;
        }
        return best;
    }

    static List<ServerPlayer> fighters(ServerLevel level) {
        return level.players().stream().filter(player -> player.isAlive() && !player.isCreative() && !player.isSpectator()).toList();
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) Arena.won(level, this);
    }

    @Override
    public boolean causeFallDamage(double distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean ignorePassenger) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.DEEPSLATE_BREAK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    protected float getSoundVolume() {
        return 2.0F;
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }
}
