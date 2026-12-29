package com.example.examplemod.balance;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.*;
import com.example.examplemod.stage2.*;
import com.example.examplemod.stage3.ArmorDisableManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import java.util.*;
import static com.example.examplemod.balance.BalanceArt.*;

@Mod.EventBusSubscriber(modid=ExampleMod.MODID)
public final class Balance {
    private static final String KEY="sevenstars_balance";
    private static final Map<ServerPlayer,Integer> LAST=new WeakHashMap<>();
    private static final Map<ServerPlayer,Hit> HITS=new WeakHashMap<>();
    private record Hit(int target,long time) {}
    public record State(int bits) {}
    public record Miss() {}
    public record ToggleLevel(int slot) {}
    public static final int RESERVE_MODE = 1 << 15;
    public static final int SHIELD_CAPACITY = 60;
    public static int client;
    public static CompoundTag state(LivingEntity e) {
        var tag=e.getPersistentData();
        if (!tag.contains(KEY)) tag.put(KEY,new CompoundTag());
        return tag.getCompound(KEY);
    }
    private static long now(LivingEntity e) { return e.level().getGameTime(); }
    public static boolean wears(Player p) { return QiDamageRules.wears(p,Road.LEVEL.get()); }
    public static boolean reserveMode(Player p) {
        return p.getPersistentData().getCompound(KEY).getBoolean("reserveMode") && wears(p);
    }

    // Both forms keep the reserve and qualify for Twin Fist. Only guard mode grants immunity.
    public static boolean active(Player p) {
        return p instanceof ServerPlayer sp && wears(p)
                && (reserveMode(p) || !ArmorDisableManager.isArmorDisabled(p))
                && !SkillDisableManager.isSkillDisabled(p,GUARD.id())
                && SkillManager.getData(sp).map(d->d.isUnlocked(GUARD.id())).orElse(false);
    }

    public static boolean canGuard(Player p) {
        return !reserveMode(p) && active(p);
    }

    public static void toggleLevel(ServerPlayer p, int slot) {
        if (p == null || !p.isAlive() || p.isSpectator() || !wears(p)) return;
        learn(p);
        var s = state(p);
        if (!active(p)) {
            Road.msg(p, ArmorDisableManager.isArmorDisabled(p) || SkillDisableManager.isSkillDisabled(p,GUARD.id())
                    ? "level_locked" : "need_chain");
            return;
        }
        // R then X can arrive in one tick, before the client has received the combo bit.
        if (slot >= 0 && s.getBoolean("combo") && s.getLong("ready") > now(p)
                && "series:balance".equals(SevenStarScrollHelper.getSkill(SkillManager.findUsableScroll(p),slot))) {
            SkillManager.castSlot(p,slot,SkillRank.ULTIMATE);
            return;
        }
        if (ArmorDisableManager.isArmorDisabled(p)) {
            Road.msg(p, "level_locked");
            return;
        }
        boolean reserve = !reserveMode(p);
        s.putBoolean("reserveMode",reserve);
        s.remove("guard");
        s.remove("strong");
        Road.msg(p,reserve ? "level_reserve" : "level_guard");
        p.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .8f, reserve ? .8f : 1.5f);
    }
    public static void learn(ServerPlayer p) {
        if (wears(p) && SkillManager.getData(p).map(d->!d.isUnlocked(GUARD.id()) &&
                (p.isCreative() || d.isSeriesUnlocked(SkillSeries.IRON_CHAIN))).orElse(false))
            SkillManager.grantSkillDirect(p,GUARD.id());
    }
    public static void clearGuard(LivingEntity p) {
        var s=state(p);
        for(String k:List.of("shield","charges","guard","strong","combo","reserveMode")) s.remove(k);
    }
    public static void seal(LivingEntity e) {
        if (e instanceof ServerPlayer p && wears(p)) {
            boolean notify=!SkillDisableManager.isSkillDisabled(p,GUARD.id());
            SkillDisableManager.disableSkill(p,GUARD.id(),300,notify);
        } else if (e instanceof Arbiter) {
            clearGuard(e);
            state(e).putLong("sealed",now(e)+300);
        }
    }
    // A fully shielded drain still spends a multi-hit spell's one drain attempt.
    public record DrainResult(int reserve, int qi) {
        public static final DrainResult NONE = new DrainResult(0, 0);
        public boolean applied() { return reserve > 0 || qi > 0; }
    }

    public static DrainResult absorb(LivingEntity e,int amount,int penetration) {
        boolean guarded=e instanceof Player p ? QiDamageRules.blocksRegularQiDrain(p)
                : e instanceof Arbiter && state(e).getLong("sealed")<=now(e);
        int through = guarded ? (int)((long)amount*Math.min(100,Math.max(0,penetration))/100) : amount;
        if (through <= 0) return DrainResult.NONE;
        if (!(e instanceof Arbiter && guarded || e instanceof Player p && active(p)))
            return new DrainResult(0, through);
        int remaining = absorbReserve(e,through);
        return new DrainResult(through - remaining, remaining);
    }

    // Direct drains (absorber, traps, non-collapse hurt) bypass SkillManager.drain.
    public static int directDrain(LivingEntity e, int amount) {
        return amount > 0 && e instanceof Player p && reserveMode(p) && active(p)
                ? absorbReserve(e,amount) : amount;
    }

    private static int absorbReserve(LivingEntity e, int through) {
        var s=state(e);
        int used=Math.min(through,s.getInt("shield"));
        if (used>0) {
            s.putInt("shield",s.getInt("shield")-used);
            particles(e,ParticleTypes.SPLASH,12);
        }
        return through-used;
    }
    public record Strike(int cost,float multiplier,int drain) {}
    public static Strike strike(int self,int other) {
        int base=SCALE.qiCost();
        int extra=self>other ? Math.min(base/2,Math.max(0,self-base)) : 0;
        return new Strike(base+extra,1.25f*(1+extra/(float)base),other>self ? 39 : 30);
    }
    private static void particles(LivingEntity e,net.minecraft.core.particles.SimpleParticleType type,int n) {
        if(e.level() instanceof ServerLevel l) l.sendParticles(type,e.getX(),e.getY()+1,e.getZ(),n,.38,.55,.38,.035);
    }
    public static void guard(LivingEntity e,boolean strong) {
        if (e instanceof Player p && !canGuard(p)) return;
        var s=state(e);
        s.putLong("guard",now(e)+(strong?20:16));
        s.putBoolean("strong",strong);
        if(strong) {
            s.putInt("charges",0);
            s.putInt("shield",SHIELD_CAPACITY);
            if(e.getAbsorptionAmount() < 8 && (!e.hasEffect(MobEffects.ABSORPTION) || e.getEffect(MobEffects.ABSORPTION).getAmplifier()<1))
                e.addEffect(new MobEffectInstance(MobEffects.ABSORPTION,160,1));
        }
        e.playSound(SoundEvents.AMETHYST_BLOCK_CHIME,1,strong?.7f:1.4f);
        particles(e,ParticleTypes.GLOW,strong?38:10);
    }
    private static boolean scroll(ServerPlayer p) {
        return SevenStarScrollHelper.containsSkill(SkillManager.findUsableScroll(p),"series:balance");
    }
    public static void cast(ServerPlayer p,PlayerSkillData data,BalanceArt art,boolean override) {
        var s=state(p);
        if(art==GUARD) {
            if (reserveMode(p)) {
                Road.msg(p,"level_passive");
                return;
            }
            if(!canGuard(p) || s.getLong("guard")>now(p)) return;
            boolean strong=s.getInt("charges")>=2;
            guard(p,strong);
            if(!override) cooldown(p,data,GUARD,strong?120:60);
        } else if(art==SCALE) {
            if(s.getLong("ready")>now(p) || !scroll(p)) return;
            s.putLong("ready",now(p)+100);
            s.putBoolean("combo",active(p) && s.getInt("shield")>0);
            p.playSound(SoundEvents.AMETHYST_BLOCK_RESONATE,1,1);
            particles(p,ParticleTypes.WAX_ON,16);
        } else {
            if(!s.getBoolean("combo") || !active(p) || s.getLong("ready")<=now(p) || !scroll(p)) {
                p.displayClientMessage(Component.translatable("message.sevenstars.fist_requires"),true);
                return;
            }
            if(!QiManager.consumeQi(p,FIST.qiCost())) return;
            spend(p);
            fist(p);
        }
    }
    private static void cooldown(ServerPlayer p,PlayerSkillData d,BalanceArt art,int ticks) {
        d.setCooldown(art.id(),now(p)+ticks);
        SkillDisableManager.setCooldown(p,art.id(),ticks);
    }
    private static void spend(ServerPlayer p) {
        var s=state(p);
        s.remove("ready"); s.remove("combo");
        if(!SkillManager.hasCooldownOverride(p)) SkillManager.getData(p).ifPresent(d->{
            cooldown(p,d,SCALE,120);
            cooldown(p,d,FIST,120);
        });
    }
    public static void miss(ServerPlayer p) {
        if(p!=null && state(p).getLong("ready")>now(p)) spend(p);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void attack(AttackEntityEvent ev) {
        if(!(ev.getEntity() instanceof ServerPlayer p) || state(p).getLong("ready")<=now(p)) return;
        spend(p);
        if(scroll(p) && ev.getTarget() instanceof LivingEntity target) HITS.put(p,new Hit(target.getId(),now(p)));
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void strike(LivingHurtEvent ev) {
        if(!(ev.getSource().getEntity() instanceof ServerPlayer p) || !ev.getSource().is(DamageTypes.PLAYER_ATTACK)
                || ev.getAmount()<=0) return;
        var mark=HITS.remove(p);
        LivingEntity target=ev.getEntity();
        if(mark==null || mark.target!=target.getId() || mark.time!=now(p)) return;
        var hit=strike(QiManager.getQi(p),QiManager.getQi(target));
        if(!QiManager.consumeQi(p,hit.cost)) return;
        ev.setAmount(ev.getAmount()*hit.multiplier);
        EXPLICIT.put(ev.getSource(),target.getId());
        seal(target);
        SkillManager.applyCombatQiDrain(target,hit.drain);
        particles(target,ParticleTypes.CRIT,19);
        target.playSound(SoundEvents.ANVIL_LAND,.35f,1.6f);
    }
    private static final Map<DamageSource,Integer> EXPLICIT=new WeakHashMap<>();
    public static boolean explicit(LivingEntity e, DamageSource src) {return EXPLICIT.getOrDefault(src,-1)==e.getId();}
    public static void fist(LivingEntity caster) {
        if(!(caster.level() instanceof ServerLevel l)) return;
        caster.swing(net.minecraft.world.InteractionHand.MAIN_HAND,true);
        Vec3 dir=caster.getLookAngle(), start=caster.getEyePosition();
        caster.playSound(SoundEvents.IRON_GOLEM_ATTACK,1,.75f);
        for(int i=1;i<=22;i++) {
            Vec3 v=start.add(dir.scale(i*.25));
            l.sendParticles(i%2==0 ? ParticleTypes.GLOW : ParticleTypes.WAX_ON,v.x,v.y,v.z,4,.28,.24,.28,.02);
        }
        for(var t:l.getEntitiesOfClass(LivingEntity.class,caster.getBoundingBox().inflate(6),e->e!=caster && e.isAlive()
                && !e.isSpectator() && !caster.isAlliedTo(e) && caster.hasLineOfSight(e))) {
            if(caster instanceof Arbiter && !(t instanceof Player)) continue;
            if(caster instanceof Player p && t instanceof Player q && !p.canHarmPlayer(q)) continue;
            Vec3 delta=t.getBoundingBox().getCenter().subtract(start);
            if(delta.length()>6 || delta.normalize().dot(dir)<.62) continue;
            DamageSource src=caster instanceof Player p ? caster.damageSources().playerAttack(p) : caster.damageSources().mobAttack(caster);
            if(SkillManager.hurtWithExplicitQi(t,src,caster instanceof Player ? 20 : 12)) {
                SkillManager.drain(null,t,50,50);
                seal(t);
                t.knockback(.85,-dir.x,-dir.z);
            }
        }
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public static void parry(LivingAttackEvent ev) {
        var e=ev.getEntity();
        if(!(e.level() instanceof ServerLevel) || !(e instanceof Arbiter || e instanceof ServerPlayer)
                || !e.getPersistentData().contains(KEY) || ev.getAmount()<=0) return;
        var s=state(e);
        var src=ev.getSource();
        boolean sentry=src.is(DamageTypes.ARROW)&&src.getDirectEntity()==null&&src.getSourcePosition()!=null
                &&e.level().getBlockState(net.minecraft.core.BlockPos.containing(src.getSourcePosition())).is(Road.SENTRY.get());
        if(s.getLong("guard")<=now(e) || e instanceof Player p && !canGuard(p)
                || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || src.is(DamageTypeTags.IS_FIRE)
                || src.getEntity()==e || !sentry && (!(src.getEntity() instanceof LivingEntity attacker)
                || attacker.isAlliedTo(e) || attacker instanceof TamableAnimal pet && pet.isOwnedBy(e)) || src.getSourcePosition()==null) return;
        Vec3 direction=src.getSourcePosition().subtract(e.position()).multiply(1,0,1).normalize();
        boolean strong=s.getBoolean("strong");
        if(direction.dot(e.getLookAngle().multiply(1,0,1).normalize())<(strong ? -.001 : .499)) return;
        ev.setCanceled(true);
        if(!strong) {
            s.remove("guard");
            s.putInt("charges",Math.min(2,s.getInt("charges")+1));
        }
        e.playSound(SoundEvents.SHIELD_BLOCK,1,1.3f);
        particles(e,ParticleTypes.ELECTRIC_SPARK,14);
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if(event.phase!=TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        HITS.remove(p);
        var s=state(p);
        if(wears(p)) learn(p);
        if(!p.isAlive() || !active(p)) clearGuard(p);
        if(s.contains("ready") && (!p.isAlive() || !scroll(p) || s.getLong("ready")<=now(p))) {
            s.remove("ready"); s.remove("combo");
            if(!SkillManager.hasCooldownOverride(p))SkillManager.getData(p).ifPresent(d->cooldown(p,d,SCALE,20));
        }
        int bits=s.getInt("shield") | s.getInt("charges")<<6 | (s.contains("ready")?256:0)
                | (s.getBoolean("combo")?512:0) | (s.getLong("guard")>now(p)?1024:0)
                | ((SkillDisableManager.getDisabledTicks(p,GUARD.id())+19)/20)<<11
                | (s.getBoolean("reserveMode") ? RESERVE_MODE : 0);
        if(!Objects.equals(LAST.put(p,bits),bits))
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(()->p),new State(bits));
    }
    @SubscribeEvent public static void change(PlayerEvent.PlayerChangedDimensionEvent ev) {
        state(ev.getEntity()).remove("ready");
        state(ev.getEntity()).remove("combo");
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent ev) {
        state(ev.getEntity()).remove("guard");
        state(ev.getEntity()).remove("ready");
        state(ev.getEntity()).remove("combo");
    }
}
