package com.example.examplemod.relic;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.Config;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.entity.AzureDragonEntity;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.network.ChainPacket;
import com.example.examplemod.network.ModNetwork;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

public final class ChainLinks {
    static boolean canWhip(ServerPlayer p, LivingEntity target) {
        if (target == null || !target.isAlive() || target == p || target.isAlliedTo(p) || target.isSpectator()
                || target instanceof Player other && (!p.canHarmPlayer(other) || !p.serverLevel().getServer().isPvpAllowed())
                || !p.hasLineOfSight(target)) {
            return false;
        }
        return true;
    }

    static boolean whip(ServerPlayer p, LivingEntity target) {
        if (!canWhip(p, target)) return false;
        draw(p.serverLevel(), p, target);
        p.level().playSound(null, p.blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 1, 1);
        if (SkillManager.applySkillDamage(p, target, 7)) {
            SkillManager.applySkillQiDrain(p, target, 12);
            if (target instanceof ChainWarden warden) warden.breakRing();
            seal(target);
        }
        return true;
    }

    private static final TagKey<EntityType<?>> BOSSES = tag("chain_bosses"), NORMAL = tag("chain_ordinary");
    private static final String FIRST = "sevenstars_first_target";
    private static final int BOND_DRAIN = 48;
    private static final int PULSE_TICKS = 10, PULSES = 16;
    private static final float PULSE_DAMAGE = 24F / PULSES;
    private record Link(ServerPlayer owner, LivingEntity a, LivingEntity b, long start) {}
    private static final Map<ServerLevel, List<Link>> LINKS = new WeakHashMap<>();

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, name));
    }

    static LivingEntity root(Entity e) {
        if (e instanceof PartEntity<?> part) e = part.getParent();
        return e instanceof LivingEntity living ? living : null;
    }

    static LivingEntity aim(ServerPlayer p, double range) {
        Vec3 from = p.getEyePosition(), to = from.add(p.getLookAngle().scale(range));
        Vec3 end = SkillEffectEntity.blockHit(p, from, to).getLocation();
        double best = from.distanceToSqr(end);
        LivingEntity hit = null;
        for (Entity candidate : p.level().getEntities(p, new AABB(from, end).inflate(0.25),
                e -> !e.isSpectator() && e.isPickable())) {
            LivingEntity mob = root(candidate);
            if (mob == null || !mob.isAlive()) continue;
            AABB box = candidate.getBoundingBox().inflate(0.12);
            Vec3 point = box.contains(from) ? from : box.clip(from, end).orElse(null);
            if (point != null && from.distanceToSqr(point) <= best) {
                best = from.distanceToSqr(point);
                hit = mob;
            }
        }
        return hit;
    }

    public static boolean boss(LivingEntity e) {
        return e instanceof WitherBoss || e instanceof EnderDragon || e instanceof AzureDragonEntity
                || e.getType().is(BOSSES);
    }

    private static boolean blacklisted(LivingEntity e) {
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return id != null && Config.ironChainBlacklist.contains(id);
    }

    private static boolean targetType(LivingEntity e) {
        if (boss(e) || e instanceof Enemy || e.getType().is(NORMAL)) return true;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(e.getType());
        return id != null && !id.getNamespace().equals("minecraft") && !id.getNamespace().equals(ExampleMod.MODID);
    }

    private static boolean valid(ServerPlayer p, LivingEntity e) {
        if (e == null || e instanceof Player || !e.isAlive() || e.isRemoved() || e.isAlliedTo(p)
                || e instanceof OwnableEntity pet && pet.getOwnerUUID() != null || e.isSpectator()
                || blacklisted(e) || !targetType(e)
                || e.level() != p.level() || !p.hasLineOfSight(e)
                || e.getBoundingBox().distanceToSqr(p.getEyePosition()) > 100
                || e.getPersistentData().contains(ShipTrial.SITE)) return false;
        for (Link link : LINKS.getOrDefault(p.serverLevel(), List.of()))
            if (link.a == e || link.b == e || link.owner == p) return false;
        return true;
    }

    private static LivingEntity first(ServerPlayer p) {
        var tag = p.getPersistentData();
        if (tag.hasUUID(FIRST))
            return root(p.serverLevel().getEntity(tag.getUUID(FIRST)));
        return null;
    }

    // Called before SkillManager charges Qi. Only the second valid selection commits the cast.
    static boolean select(ServerPlayer p) {
        var tag = p.getPersistentData();
        LivingEntity a = first(p), b = aim(p, 10);
        if (p.isShiftKeyDown() || a != null && a == b) {
            tag.remove(FIRST);
            p.displayClientMessage(Component.translatable("message.sevenstars.unhook"), true);
            return false;
        }
        if (b != null && blacklisted(b)) {
            p.displayClientMessage(Component.translatable("message.sevenstars.link_blacklisted"), true);
            return false;
        }
        if (!valid(p, b)) {
            p.displayClientMessage(Component.translatable("message.sevenstars.invalid_link"), true);
            return false;
        }
        if (!valid(p, a)) {
            tag.putUUID(FIRST, b.getUUID());
            p.displayClientMessage(Component.translatable("message.sevenstars.hooked", b.getDisplayName()), true);
            draw(p.serverLevel(), p, b);
            return false;
        }
        if (a.distanceToSqr(b) <= 144) return true;
        p.displayClientMessage(Component.translatable("message.sevenstars.invalid_link"), true);
        return false;
    }

    static boolean bind(ServerPlayer p) {
        LivingEntity a = first(p), b = aim(p, 10);
        if (a == b || !valid(p, a) || !valid(p, b) || a.distanceToSqr(b) > 144) return false;
        p.getPersistentData().remove(FIRST);
        LINKS.computeIfAbsent(p.serverLevel(), l -> new ArrayList<>()).add(new Link(p, a, b, p.level().getGameTime()));
        SkillManager.applySkillQiDrain(p, a, BOND_DRAIN);
        SkillManager.applySkillQiDrain(p, b, BOND_DRAIN);
        seal(a);
        seal(b);
        mark(p.serverLevel(), a, b);
        p.level().playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1, 0.7F);
        return true;
    }

    public static void seal(LivingEntity target) {
        if (target instanceof ServerPlayer player) BowlItem.disable(player, true);
    }

    static void draw(ServerLevel level, LivingEntity a, LivingEntity b) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> a),
                new ChainPacket(a.getId(), b.getId()));
    }

    static void mark(ServerLevel level, LivingEntity a, LivingEntity b) {
        draw(level, a, b);
        for (LivingEntity e : List.of(a,b)) {
            var glow = e.getEffect(MobEffects.GLOWING);
            if (glow == null || !glow.isInfiniteDuration() && glow.getDuration() <= 5) {
                var outline = new MobEffectInstance(MobEffects.GLOWING, 7, 0, false, false, false);
                // Withers reject addEffect even for outlines. Keep the marker short-lived on disconnect.
                if (e instanceof WitherBoss || e instanceof EnderDragon) e.forceAddEffect(outline, null);
                else e.addEffect(outline);
            }
        }
    }

    static void unload(ServerLevel level) { LINKS.remove(level); }

    static void tick(ServerLevel level) {
        List<Link> list = LINKS.get(level);
        if (list == null) return;
        long now = level.getGameTime();
        for (Iterator<Link> it = list.iterator(); it.hasNext();) {
            Link link = it.next();
            LivingEntity a = link.a, b = link.b;
            if (a.level() != level || b.level() != level || link.owner.level() != level
                    || !link.owner.isAlive() || link.owner.isRemoved() || a.isRemoved() || b.isRemoved()) {
                it.remove();
                continue;
            }
            if (blacklisted(a) || blacklisted(b)) {
                it.remove();
                continue;
            }
            if (a.isAlive() && b.isAlive() && a.distanceToSqr(b) <= 16 * 16) {
                // The damage budget ends after 16 checks. The bond itself does not expire.
                long elapsed = now - link.start;
                if (elapsed > 0 && elapsed <= PULSES * PULSE_TICKS && elapsed % PULSE_TICKS == 0) {
                    if (boss(a)) hitBoss(link.owner, a);
                    if (boss(b)) hitBoss(link.owner, b);
                }
                if (a.isAlive() && b.isAlive()) {
                    if (now % 4 == 0) mark(level, a, b);
                    continue;
                }
            }
            it.remove(); // Detach before dealing damage, including lethal callbacks.
            level.playSound(null, a.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 1, 1);
            if (a.isAlive() != b.isAlive() && a.distanceToSqr(b) <= 16 * 16) {
                LivingEntity remaining = a.isAlive() ? a : b;
                LivingEntity fallen = a.isAlive() ? b : a;
                if (!boss(remaining)) lethal(remaining, link.owner);
                else if (!boss(fallen)) SkillManager.applySkillQiDrain(link.owner, remaining, 30);
            }
        }
    }

    private static void hitBoss(ServerPlayer owner, LivingEntity e) {
        var source = owner.damageSources().playerAttack(owner);
        if (e instanceof EnderDragon dragon) dragon.hurt(dragon.head, source, PULSE_DAMAGE);
        else e.hurt(source, PULSE_DAMAGE);
    }

    // Never bypass the vanilla totem check, including for a trial backlash.
    static void lethal(LivingEntity e, ServerPlayer owner) {
        if (!e.isAlive()) return;
        e.invulnerableTime = 0;
        // Shared death is internal backlash. Preserve attribution without an incoming strike.
        e.hurt(owner == null ? e.damageSources().magic() : e.damageSources().indirectMagic(e, owner),
                Math.max(1000, (e.getMaxHealth() + e.getAbsorptionAmount()) * 100));
    }
}
