package com.example.examplemod.skill;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.relic.TrialAttack;
import com.example.examplemod.workshop.Fieldwork;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;
import static com.example.examplemod.skill.SkillRank.*;
import static com.example.examplemod.skill.SkillRegistry.*;

/** Extra ranks share the learned base and its scroll slot, even on existing saves. */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public enum EarlyArt implements Skill {
    LEAP(PEGASUS_STEP, PEGASUS_LEAP, MEDIUM, 18, 70, 1, 4, 9, 14),
    SKY(PEGASUS_STEP, PEGASUS_STARFALL, ULTIMATE, 36, 240, 3, 5, 6, 8),
    SPRAY(ICE_DIPPER_SHOT, ICE_DIPPER_CHAIN, MEDIUM, 14, 85, 5, 7, 2, 3),
    BLIZZARD(ICE_DIPPER_SHOT, FROZEN_DIPPER_SEAL, ULTIMATE, 32, 200, 6, 6, 3, 5),
    CLAWS(HOUND_CLAW, HOUND_COMBO_CLAW, MEDIUM, 18, 70, 3, 4, 4, 5),
    ECLIPSE(HOUND_CLAW, HOUND_PACK_REND, ULTIMATE, 42, 240, 7, 5, 4, 4),
    ORBIT(SEVEN_STAR, "star_orbit", MEDIUM, 16, 90, 2, 4, 5, 7),
    NOVA(SEVEN_STAR, "star_nova", ULTIMATE, 35, 200, 1, 7, 17, 25),
    CUT(SIX_MERIDIAN_SWORD, "sword_cross", MEDIUM, 18, 80, 2, 7, 6, 8),
    RAIN(SIX_MERIDIAN_SWORD, "sword_rain", ULTIMATE, 40, 200, 6, 10, 4, 5),
    GILD(GOLDEN_FINGER, "gold_ridge", MEDIUM, 18, 80, 1, 8, 12, 16),
    CROWN(GOLDEN_FINGER, "gold_crown", ULTIMATE, 34, 180, 1, 6, 18, 24),
    CLEAVE(CHOP, "chop_double", MEDIUM, 21, 90, 2, 4, 8, 9),
    MINE(CHOP, "iron_shear", ULTIMATE, 8, 2, 1, 6, 0, 0),
    RAM(GOAT_HORN, "horn_bash", MEDIUM, 20, 95, 1, 5, 14, 18),
    SPIRES(GOAT_HORN, "horn_rampart", ULTIMATE, 38, 210, 3, 6, 7, 10),
    FAN(SEVEN_SCATTERED_STRIKES, "shard_fan", MEDIUM, 19, 85, 2, 8, 6, 8),
    STORM(SEVEN_SCATTERED_STRIKES, "shard_storm", ULTIMATE, 36, 180, 4, 6, 5, 7);

    private final String base, key;
    private final SkillRank rank;
    private final int cost, cooldown, pulses, range, damage, drain;
    EarlyArt(String base, String key, SkillRank rank, int cost, int cooldown, int pulses, int range, int damage, int drain) {
        this.base = base;
        this.key = key;
        this.rank = rank;
        this.cost = cost;
        this.cooldown = cooldown;
        this.pulses = pulses;
        this.range = range;
        this.damage = damage;
        this.drain = drain;
    }

    public static EarlyArt find(String base, SkillRank rank) {
        if (rank != NORMAL) for (var art : values()) if (art.base.equals(base) && art.rank == rank) return art;
        return null;
    }
    private Skill normal() { return SkillRegistry.get(base).orElseThrow(); }
    public String id() { return key; }
    public int tier() { return normal().tier(); }
    public SkillSeries series() { return normal().series(); }
    public SkillRank rank() { return rank; }
    public Component displayName() { return Component.translatable("skill.sevenstars." + key); }
    public Component description() { return Component.translatable("skill.sevenstars." + key + ".desc"); }
    public ItemStack icon() { return normal().icon(); }
    public List<ItemStack> unlockCost() { return normal().unlockCost(); }
    public int qiCost() { return cost; }
    public int cooldownTicks() { return cooldown; }
    public boolean canCast(ServerPlayer p) { return normal().canCast(p); }

    private record Sequence(EarlyArt art, long start, UUID attack, double height, Set<Integer> struck) {}
    private static final Map<ServerPlayer, Sequence> ACTIVE = new WeakHashMap<>();
    public static boolean busy(ServerPlayer p) { return ACTIVE.containsKey(p); }

    public boolean cast(ServerPlayer p) {
        switch (this) {
            case LEAP, SKY -> {
                var aim = p.getLookAngle().multiply(1,0,1).normalize().add(0, this == SKY ? 1.3 : .45, 0);
                PegasusDash.move(p, aim, this == SKY ? 5 : 4, false);
                AdvancedSkillStateManager.addFallProtection(p, 120);
                if (this == SKY) {
                    p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90, 0, false, false, true));
                }
            }
            case ECLIPSE -> {
                p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 70, 1, false, false, true));
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 70, 1, false, false, true));
            }
            case MINE -> { return Fieldwork.mine(p); }
            case FAN, STORM -> Fieldwork.harvest(p);
        }
        var seq = new Sequence(this, p.level().getGameTime(), TrialAttack.currentOrNew(), p.getY(), new HashSet<>());
        if (pulses > 1) ACTIVE.put(p, seq);
        pulse(p, 0, seq.struck);
        return true;
    }

    @SubscribeEvent public static void update(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        var seq = ACTIVE.get(p);
        if (seq == null) return;
        int age = (int)(p.level().getGameTime() - seq.start);
        int interval = seq.art == SKY ? 14 : 5;
        if (!p.isAlive() || p.isSpectator() || com.example.examplemod.qi.QiManager.collapsed(p) || p.hasEffect(ModEffects.TREMBLING.get())
                || p.isUsingItem() && p.getUseItem().canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK)
                || age < 0 || age > (seq.art.pulses - 1) * interval) {
            ACTIVE.remove(p);
            return;
        }
        if (seq.art == SKY && !p.isPassenger()) {
            // Correct only the vertical velocity. Retain horizontal control and normal collision.
            var motion = p.getDeltaMovement();
            double lift = net.minecraft.util.Mth.clamp((seq.height - p.getY()) * .4, -.22, .22);
            p.setDeltaMovement(motion.x, lift, motion.z);
            p.hurtMarked = true;
            p.fallDistance = 0;
        }
        if (age == 0 || age % interval != 0) return;
        if (age / interval == seq.art.pulses - 1) ACTIVE.remove(p);
        try (var attack = TrialAttack.resume(seq.attack)) { seq.art.pulse(p, age / interval, seq.struck); }
    }

    private boolean radial() {
        return switch (this) {
            case LEAP, SKY, BLIZZARD, ECLIPSE, ORBIT, NOVA, CROWN, SPIRES, STORM -> true;
            default -> false;
        };
    }

    private void pulse(ServerPlayer p, int step, Set<Integer> struck) {
        var level = p.serverLevel();
        Vec3 eye = p.getEyePosition(), aim = p.getLookAngle();
        boolean ring = radial();
        boolean frost = this == SPRAY || this == BLIZZARD;
        var art = SkillEffectEntity.Art.valueOf(name());
        SkillEffectEntity.cue(p, art, p.position(), range, step);
        if (this == ECLIPSE && step == 0)
            SkillEffectEntity.spawn(p, SkillEffectEntity.Art.MOON, p.position(), range);
        level.playSound(null, p.blockPosition(), frost ? SoundEvents.GLASS_BREAK : ring ? SoundEvents.TRIDENT_RIPTIDE_1 :
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, .55f, .95f + step*.09f);
        for (var e : level.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(range))) {
            if (e == p || !e.isAlive() || e.isSpectator() || !e.isPickable() || p.isAlliedTo(e)
                    || e instanceof Player target && (!p.canHarmPlayer(target) || target.isCreative())
                    || e instanceof net.minecraft.world.entity.TamableAnimal pet && pet.isOwnedBy(p)
                    || !p.hasLineOfSight(e)) continue;
            Vec3 delta = e.getBoundingBox().getCenter().subtract(eye);
            if (delta.lengthSqr() > range*range || !ring && delta.normalize().dot(aim) < (this == GILD ? .92 : .64)) continue;
            int saved = e.invulnerableTime;
            boolean followUp = struck.contains(e.getId());
            if (followUp) e.invulnerableTime = 0;
            try {
                if (!SkillManager.applySkillDamage(p, e, damage)) continue;
            } finally {
                if (followUp) e.invulnerableTime = saved;
            }
            struck.add(e.getId());
            SkillManager.applySkillQiDrain(p, e, drain);
            if (frost) {
                e.setTicksFrozen(e.getTicksRequiredToFreeze() + 35);
                e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 35, 6, false, false, true));
            }
            if (this == ECLIPSE) {
                e.addEffect(new MobEffectInstance(ModEffects.TREMBLING.get(), 14, 0, false, false, true));
                e.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false, true));
            }
            if (this == RAM || this == NOVA) e.knockback(1.1, -delta.x, -delta.z);
            if (this == CLAWS) AdvancedSkillStateManager.markHoundTarget(p,e,80);
            if (this == RAIN) SkillEffectEntity.cue(p, SkillEffectEntity.Art.SWORD_DROP, e.position(), e.getBbHeight(), step);
            if (frost && step % 3 == 0) SkillEffectEntity.cue(p, SkillEffectEntity.Art.FROST_LOCK, e.position(), e.getBbWidth(), step);
        }
    }
}
