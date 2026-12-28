package com.example.examplemod.light;

import com.example.examplemod.qi.QiManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import static com.example.examplemod.light.Radiance.*;

import com.example.examplemod.skill.SkillManager;
import java.util.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.tags.DamageTypeTags;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class Arsenal {

    static class Blade extends SwordItem {
        Blade(){this(4,-2.4f,2250);}
        Blade(int attack,float speed,int durability){super(Tiers.NETHERITE,attack,speed,new Properties().durability(durability).fireResistant());}
        public boolean isValidRepairItem(ItemStack stack,ItemStack material){return material.is(INGOT.get());}
        public boolean isFoil(ItemStack stack){
            return super.isFoil(stack)||stack.hasTag()&&stack.getTag().contains("SunEdge");
        }
        public void inventoryTick(ItemStack s,Level l,Entity owner,int slot,boolean selected){
            if(!l.isClientSide&&s.hasTag()&&s.getTag().contains("SunEdge")&&
                (owner.getPersistentData().getLong("SunEdge")<=l.getGameTime()||s.getTag().getLong("SunEdge")<=l.getGameTime()))
                s.removeTagKey("SunEdge");
        }
        public boolean hurtEnemy(ItemStack stack,LivingEntity victim,LivingEntity attacker){
            if(stack.is(SWORD.get())&&attacker.getPersistentData().getLong("SunSwing")==attacker.level().getGameTime()+1){
                attacker.getPersistentData().putLong("SunEdge",attacker.level().getGameTime()+80);
                stack.getOrCreateTag().putLong("SunEdge",attacker.level().getGameTime()+80);
            }
            return super.hurtEnemy(stack,victim,attacker);
        }
    }
    @SubscribeEvent public static void swing(AttackEntityEvent e){
        var p=e.getEntity();
        if(p.getMainHandItem().is(SWORD.get())&&p.getAttackStrengthScale(.5f)>.99f)
            p.getPersistentData().putLong("SunSwing",p.level().getGameTime()+1);
    }
    public static void extend(ServerPlayer p,LivingEntity first,float damage){
        if(p.getPersistentData().getLong("SunEdge")<=p.level().getGameTime())return;
        p.getPersistentData().remove("SunEdge");
        var from=first.getBoundingBox().getCenter();
        var end=SunArt.clip(p,from,from.add(p.getLookAngle().scale(5)));
        SunArt.line(p.serverLevel(),from,end,true);
        for(var hit:SunArt.along(p,from,end,.15))if(hit!=first){
            SkillManager.applySkillDamage(p,hit,damage*.5f);break;
        }
    }
    static final class Flight {
        final ServerLevel level;
        final Set<UUID> struck=new HashSet<>();
        final Vec3 end;
        Vec3 pos;
        boolean back;
        int time;
        Flight(ServerPlayer p){
            level=p.serverLevel();pos=p.getEyePosition();
            end=SunArt.clip(p,pos,pos.add(p.getLookAngle().scale(24)));
        }
        void recall(){if(!back){back=true;struck.clear();}}
        boolean tick(ServerPlayer p){
            if(p.level()!=level||!p.isAlive()||++time>160)return true;
            Vec3 goal=back?p.getEyePosition():end;
            var next=pos.lerp(goal,Math.min(1,1.7/Math.max(.001,pos.distanceTo(goal))));
            SunArt.line(level,pos,next,true);
            for(var e:SunArt.along(p,pos,next,.42))if(struck.add(e.getUUID()))e.hurt(p.damageSources().playerAttack(p),back?6:12);
            pos=next;
            if(time>=65)recall();
            return back&&pos.distanceToSqr(p.getEyePosition())<.2;
        }
    }
    private static final Map<ServerPlayer,Flight> FLIGHTS=new WeakHashMap<>();
    @SubscribeEvent public static void flight(TickEvent.PlayerTickEvent e){
        if(e.phase==TickEvent.Phase.END&&e.player instanceof ServerPlayer p){
            var f=FLIGHTS.get(p);
            if(f!=null&&f.tick(p))FLIGHTS.remove(p);
        }
    }
    static class Lance extends Blade{
        static final UUID RANGE=UUID.fromString("e0b88a1b-a69e-46ba-8e50-78d9f40f56c8");
        Lance(){this(true);}
        Lance(boolean solar){super(solar?5:3,-2.9f,solar?2400:1100);}
        public com.google.common.collect.Multimap<Attribute,AttributeModifier> getAttributeModifiers(EquipmentSlot slot,ItemStack stack){
            var map=com.google.common.collect.HashMultimap.create(super.getAttributeModifiers(slot,stack));
            if(slot==EquipmentSlot.MAINHAND)map.put(ForgeMod.ENTITY_REACH.get(),new AttributeModifier(RANGE,"Spear",1.25,AttributeModifier.Operation.ADDITION));
            return map;
        }
        public UseAnim getUseAnimation(ItemStack stack){return UseAnim.SPEAR;}
        public int getUseDuration(ItemStack stack){return 72000;}
        public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
            if(this!=SPEAR.get())return InteractionResultHolder.pass(p.getItemInHand(h));
            if(p instanceof ServerPlayer sp&&FLIGHTS.containsKey(sp))FLIGHTS.get(sp).recall();
            else p.startUsingItem(h);
            return InteractionResultHolder.consume(p.getItemInHand(h));
        }
        public void releaseUsing(ItemStack s,Level l,LivingEntity e,int left){
            if(e instanceof ServerPlayer p&&72000-left>=16&&!FLIGHTS.containsKey(p)){
                FLIGHTS.put(p,new Flight(p));s.hurtAndBreak(1,p,x->x.broadcastBreakEvent(x.getUsedItemHand()));
            }
        }
    }
    static final class Shortbow extends BowItem{
        Shortbow(){super(new Properties().durability(1050).fireResistant());}
        public void releaseUsing(ItemStack s,Level l,LivingEntity owner,int left){
            super.releaseUsing(s,l,owner, getUseDuration(s)-(getUseDuration(s)-left)*5/4);
        }
        public AbstractArrow customArrow(AbstractArrow arrow){
            if(arrow.getOwner() instanceof ServerPlayer p&&p.isShiftKeyDown()&&p.getTicksUsingItem()>=16
                    &&p.getProjectile(p.getUseItem()).is(Items.ARROW)&&QiManager.consumeQi(p,6)){
                arrow.getPersistentData().putBoolean("LightArrow",true);arrow.setGlowingTag(true);
            }
            return arrow;
        }
        public boolean isValidRepairItem(ItemStack stack,ItemStack material){return material.is(INGOT.get());}
    }
    @SubscribeEvent public static void impact(ProjectileImpactEvent e){
        var a=e.getProjectile();
        if(!(a.level() instanceof ServerLevel l)||!a.getPersistentData().getBoolean("LightArrow"))return;
        a.getPersistentData().remove("LightArrow");
        var pos=e.getRayTraceResult().getLocation();
        for(var mob:l.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class,new AABB(pos,pos).inflate(8)))
            if(mob.distanceToSqr(pos)<=64)mob.addEffect(new MobEffectInstance(MobEffects.GLOWING,120));
        if(e.getRayTraceResult() instanceof BlockHitResult b&&a.getOwner() instanceof ServerPlayer p){
            var q=b.getBlockPos().relative(b.getDirection());
            if(l.isEmptyBlock(q)&&p.mayUseItemAt(q,b.getDirection(),p.getMainHandItem())){
                l.setBlockAndUpdate(q,FLARE.get().defaultBlockState());l.scheduleTick(q,FLARE.get(),120);
            }
        }
    }
    static final class Vesper extends ShieldItem{
        Vesper(){super(new Properties().durability(780).fireResistant());}
        public boolean isFoil(ItemStack s){return charged(s)||super.isFoil(s);}
        boolean charged(ItemStack s){return s.hasTag()&&s.getTag().getBoolean("Light");}
        public boolean isValidRepairItem(ItemStack stack,ItemStack material){return material.is(INGOT.get());}
        public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
            var stack=p.getItemInHand(h);
            if(!p.isShiftKeyDown()||!charged(stack))return super.use(l,p,h);
            if(l instanceof ServerLevel level){
                stack.getOrCreateTag().remove("Light");
                for(var mob:l.getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(8))){
                    Vec3 dir=mob.position().subtract(p.position());
                    if(mob==p||dir.length()>8||p.isAlliedTo(mob)||!p.hasLineOfSight(mob)||dir.normalize().dot(p.getLookAngle())<.45)continue;
                    mob.knockback(1,-dir.x,-dir.z);mob.addEffect(new MobEffectInstance(MobEffects.GLOWING,80));
                }
                SunArt.ring(level,p.getEyePosition().add(p.getLookAngle().scale(3)),3);
            }
            return InteractionResultHolder.sidedSuccess(stack,l.isClientSide);
        }
    }
    @SubscribeEvent public static void blocked(ShieldBlockEvent e){
        var s=e.getEntity().getUseItem();
        if(s.is(SHIELD.get())&&e.getBlockedDamage()>0&&e.getDamageSource().is(DamageTypeTags.IS_PROJECTILE))
            s.getOrCreateTag().putBoolean("Light",true);
    }
}
