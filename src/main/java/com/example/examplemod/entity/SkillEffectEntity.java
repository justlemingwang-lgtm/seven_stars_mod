package com.example.examplemod.entity;

import com.example.examplemod.Config;
import com.example.examplemod.block.AzureSealChainBlock;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModEntities;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

import java.util.HashSet;
import java.util.Set;

/** A stationary cast frame. The server and renderer use the same tip positions and launch times. */
public final class SkillEffectEntity extends Entity implements IEntityAdditionalSpawnData {
    public static final int COUNT = 6, INTERVAL = 2, FLIGHT = 4;
    public enum Art {
        GOLD(13), LIGHT(7), SWORDS((COUNT - 1) * INTERVAL + FLIGHT + 1), CHOP(10), DASH(8), SHATTER(7), CLAW(9), SUNBURST(12), HEX(6),
        STARS(14), REFILL(15), HORN_CAST(9), HORN_BREAK(7), FACET_CAST(9), FACET_BREAK(8), LAMP(14),
        LEAP(12), SKY(16), SPRAY(7), BLIZZARD(9), CLAWS(7), ECLIPSE(8), MOON(37),
        ORBIT(11), NOVA(15), CUT(9), RAIN(8), GILD(13), CROWN(14), CLEAVE(8), MINE(12),
        RAM(10), SPIRES(10), FAN(8), STORM(9), FROST_LOCK(15), SWORD_DROP(7), IMPACT(7),
        RAY(8), SUN(18), SUN_WIND(6), AIM(5), FIST(11), PARRY(12), SCALE(13), BREAK(7), BOWL(15),
        ECHO(14), REAP(11), WARNING(3), CHAIN_CUT(7), CHAIN_FIRE(12), MIRAGE(14),
        WISP(10), RUSH(5), FOCUS(8), STONE_CHIPS(6),
        CINDER(10), MAW(10), SCORCH(14), RING(24), POUNCE(12), EMBER_MARK(8), RED_SLAM(15), JAWS(9), EMBER_QUILL(3),
        FISSURE(7), FAULT(12), EARTHQUAKE(14);
        public final int duration;
        Art(int duration) { this.duration = duration; }
    }

    private Art art = Art.GOLD;
    private float reach, yaw, pitch;
    private ServerPlayer caster;
    private int beat;
    private int spent;
    private boolean drained;
    private int refundableQi;
    private final Set<Integer> struck = new HashSet<>();

    public SkillEffectEntity(EntityType<? extends SkillEffectEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    public static void spawn(LivingEntity source, Art art, Vec3 point, double reach) {
        cue(source, art, point, reach, 0);
    }

    public static void cue(LivingEntity source, Art art, Vec3 point, double reach, int beat) {
        show(source.level(), art, point, reach, source.getYRot(), art == Art.CHOP ? 0 : source.getXRot(), beat, source);
    }

    public static void at(Level level, Art art, Vec3 point, double reach, int beat) {
        show(level, art, point, reach, 0, 0, beat, null);
    }

    public static void groundWave(Level level, Art art, Vec3 point, double width, float yaw, int step) {
        show(level, art, point, width, yaw, 0, step, null);
    }

    private static void show(Level level, Art art, Vec3 point, double reach, float yaw, float pitch, int beat, LivingEntity source) {
        if (level.isClientSide) return;
        SkillEffectEntity effect = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), level);
        effect.setPos(point);
        effect.beat = beat;
        effect.art = art;
        if (art == Art.SWORDS) effect.refundableQi = Config.sixMeridianSwordQiCost;
        effect.reach = (float) reach;
        effect.yaw = yaw;
        effect.pitch = pitch;
        if (source instanceof ServerPlayer player) effect.caster = player;
        level.addFreshEntity(effect);
    }

    public static void beam(LivingEntity source, Art art, Vec3 start, Vec3 end) {
        path(source.level(), art, start, end);
    }

    public static void path(Level level, Art art, Vec3 start, Vec3 end) {
        Vec3 delta = end.subtract(start);
        show(level, art, start, delta.length(), (float)Math.toDegrees(Math.atan2(-delta.x, delta.z)),
                (float)-Math.toDegrees(Math.atan2(delta.y, delta.horizontalDistance())), 0, null);
    }

    public static void dash(LivingEntity source, Vec3 start, Vec3 path) {
        SkillEffectEntity effect = new SkillEffectEntity(ModEntities.SKILL_EFFECT.get(), source.level());
        effect.setPos(start.add(0, source.getBbHeight() * 0.5, 0));
        effect.art = Art.DASH;
        effect.reach = (float) path.length();
        effect.yaw = (float) Math.toDegrees(Math.atan2(-path.x, path.z));
        effect.pitch = (float) -Math.toDegrees(Math.atan2(path.y, path.horizontalDistance()));
        source.level().addFreshEntity(effect);
    }

    public static void swords(ServerPlayer player) {
        Vec3 origin = player.getEyePosition();
        Vec3 end = origin.add(player.getLookAngle().scale(Config.sixMeridianSwordRange));
        BlockHitResult block = blockHit(player, origin, end);
        spawn(player, Art.SWORDS, origin, block.getLocation().distanceTo(origin));
    }

    public static BlockHitResult blockHit(Entity source, Vec3 a, Vec3 b) {
        return source.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
    }

    /** Clip against the nearest living hit box before the first solid block. */
    public static HitResult trace(LivingEntity source, Vec3 start, Vec3 end, double padding) {
        HitResult best = blockHit(source, start, end);
        Vec3 stop = best.getLocation();
        double limit = start.distanceToSqr(stop);
        for (LivingEntity target : source.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(start, stop).inflate(padding + 0.01),
                e -> e != source && e.isAlive() && !e.isSpectator() && e.isPickable())) {
            AABB box = target.getBoundingBox().inflate(padding);
            Vec3 point = box.contains(start) ? start : box.clip(start, stop).orElse(null);
            if (point != null && start.distanceToSqr(point) <= limit && source.hasLineOfSight(target)) {
                best = new EntityHitResult(target, point);
                limit = start.distanceToSqr(point);
            }
        }
        return best;
    }

    @Override
    public void tick() {
        try (var attack = com.example.examplemod.relic.TrialAttack.resume(this)) {
            tickCast();
        }
    }

    private void tickCast() {
        super.tick();
        if (level().isClientSide) return;
        if (art == Art.SWORDS && caster != null && caster.isAlive() && caster.level() == level()) {
            for (int i = 0; i < COUNT; i++) {
                int step = tickCount - i * INTERVAL;
                if (step > 0 && step <= FLIGHT && (spent & (1 << i)) == 0) fly(i, step);
            }
        }
        if (tickCount >= art.duration) discard();
    }

    private void fly(int index, int step) {
        Vec3 forward = Vec3.directionFromRotation(pitch, yaw);
        Vec3 from = position().add(forward.scale(reach * (step - 1) / FLIGHT));
        Vec3 to = position().add(forward.scale(reach * step / FLIGHT));
        // Include the terminal block face, even after rounding the synced reach to float.
        if (step == FLIGHT && reach < Config.sixMeridianSwordRange) to = to.add(forward.scale(0.001));
        HitResult hit = trace(caster, from, to, 0.13);
        if (hit.getType() == HitResult.Type.MISS) return;
        spent |= 1 << index;
        if (hit instanceof BlockHitResult block) {
            if (AzureSealChainBlock.breakBySixMeridian(caster.serverLevel(), block.getBlockPos())) {
                QiManager.addQi(caster, refundableQi);
                refundableQi = 0;
            }
        } else if (hit instanceof EntityHitResult entity && entity.getEntity() instanceof LivingEntity target) {
            // Only follow-up cuts of this volley may pass the vanilla hurt cooldown.
            int previous = target.invulnerableTime;
            boolean followUp = struck.contains(target.getId());
            if (followUp) target.invulnerableTime = 0;
            boolean damaged;
            try {
                damaged = SkillManager.applySkillDamage(caster, target, (float) Config.sixMeridianSwordDamage / COUNT);
            } finally {
                if (followUp) target.invulnerableTime = previous;
            }
            if (damaged) struck.add(target.getId());
            if (damaged && !drained) {
                var result = SkillManager.resolveDrain(caster, target, Config.sixMeridianSwordDrainQi, 0);
                drained = result.applied();
                if (result.qi() > 0) {
                    int refund = (int) Math.floor(result.qi() * Config.sixMeridianSwordSelfRecoverRatio);
                    refundableQi -= QiManager.addQi(caster, Math.min(refundableQi, refund));
                }
            }
        }
    }

    // The tiny tracking box would otherwise cull a golden spike just 6.4 blocks away.
    @Override public boolean shouldRenderAtSqrDistance(double distance) { return distance < 80 * 80; }

    public Art art() { return art; }
    public float reach() { return reach; }
    public float yaw() { return yaw; }
    public int beat() { return beat; }
    public float pitch() { return pitch; }

    @Override public void writeSpawnData(FriendlyByteBuf buf) {
        buf.writeEnum(art).writeFloat(reach).writeFloat(yaw).writeFloat(pitch);
        buf.writeVarInt(tickCount).writeVarInt(beat);
    }
    @Override public void readSpawnData(FriendlyByteBuf buf) {
        art = buf.readEnum(Art.class);
        reach = buf.readFloat();
        yaw = buf.readFloat();
        pitch = buf.readFloat();
        tickCount = buf.readVarInt();
        beat = buf.readVarInt();
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }
    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
