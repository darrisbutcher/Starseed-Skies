package net.starseed.boss;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.starseed.ModContent;

/** A rock of the titan's, thrown or falling. It hurts whoever is near where it lands, and breaks nothing. */
public class TitanBoulder extends Entity {
    private static final double GRAVITY = 0.05;
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(TitanBoulder.class, EntityDataSerializers.FLOAT);

    private TitanEntity thrower;

    public TitanBoulder(EntityType<? extends TitanBoulder> type, Level level) {
        super(type, level);
    }

    /** Throws one so that it comes down where {@code at} is now. */
    public static void launch(ServerLevel level, TitanEntity thrower, Vec3 from, Vec3 at, float size) {
        Vec3 way = at.subtract(from);
        double ticks = Math.max(12, Math.min(40, Math.hypot(way.x, way.z) / 0.9));
        make(level, thrower, from, new Vec3(way.x / ticks, way.y / ticks + GRAVITY * (ticks - 1) / 2, way.z / ticks), size);
    }

    /** Lets one fall. */
    public static void drop(ServerLevel level, TitanEntity thrower, Vec3 from, float size) {
        make(level, thrower, from, Vec3.ZERO, size);
    }

    private static void make(ServerLevel level, TitanEntity thrower, Vec3 from, Vec3 speed, float size) {
        TitanBoulder boulder = new TitanBoulder(ModContent.BOULDER, level);
        boulder.thrower = thrower;
        boulder.entityData.set(SIZE, size);
        boulder.snapTo(from);
        boulder.setDeltaMovement(speed);
        level.addFreshEntity(boulder);
    }

    /** 1 for a thrown boulder; smaller for the falling rocks. */
    public float size() {
        return entityData.get(SIZE);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SIZE, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 from = position(), to = from.add(getDeltaMovement());
        if (level() instanceof ServerLevel level) {
            HitResult wall = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    CollisionContext.empty()));
            boolean hit = wall.getType() != HitResult.Type.MISS;
            if (hit) to = wall.getLocation();
            for (ServerPlayer player : TitanEntity.fighters(level)) {
                if (player.getBoundingBox().inflate(size() * 0.6).clip(from, to).isPresent()
                        || player.getBoundingBox().inflate(size() * 0.6).contains(to)) {
                    hit = true;
                }
            }
            if (hit || tickCount > 200 || to.y < level.getMinY()) {
                burst(level, to);
                return;
            }
        }
        setPos(to);
        setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
    }

    private void burst(ServerLevel level, Vec3 at) {
        double reach = 3.0 * size();
        for (ServerPlayer player : TitanEntity.fighters(level)) {
            double away = player.position().distanceTo(at);
            if (away > reach) continue;
            DamageSource source = damageSources().mobProjectile(this, thrower);
            if (player.hurtServer(level, source, 18.0F * size())) {
                Vec3 out = player.position().subtract(at).normalize();
                player.push(out.x * 0.6, 0.4, out.z * 0.6);
                player.syncVelocity = true;
            }
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ModContent.ARENA_WALL.defaultBlockState()), at.x, at.y, at.z,
                (int) (80 * size()), size(), 0.3, size(), 0.2);
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 2, 0.5, 0.3, 0.5, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 1.5F * size(), 0.8F);
        discard();
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    /** A rock in the air is not saved with the world. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
