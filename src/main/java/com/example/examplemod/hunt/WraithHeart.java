package com.example.examplemod.hunt;

import com.example.examplemod.entity.TormentedWraithEntity;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.stage2.QiDamageRules;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class WraithHeart extends Item {
    private static final String FORM="SevenStarsGhost", NEXT="SevenStarsHeartCooldown";
    public WraithHeart(){super(new Properties().stacksTo(1).rarity(Rarity.RARE));}

    private static void stop(ServerPlayer p) {
        var tag=p.getPersistentData();
        tag.remove(FORM);
        tag.putLong(NEXT,p.level().getGameTime()+1200);
        p.getCooldowns().addCooldown(Hunt.HEART.get(),1200);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
        ItemStack stack=player.getItemInHand(hand);
        if(player instanceof ServerPlayer p) {
            var tag=p.getPersistentData();
            if(tag.contains(FORM)) stop(p);
            else {
                if(tag.getLong(NEXT)>level.getGameTime() || p.getHealth()<=1) return InteractionResultHolder.fail(stack);
                tag.putLong(FORM,level.getGameTime()+80);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide());
    }

    @SubscribeEvent(priority=EventPriority.HIGHEST)
    public static void evade(LivingAttackEvent e) {
        if(e.getEntity() instanceof ServerPlayer p && p.getPersistentData().contains(FORM)
                && !e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !TormentedWraithEntity.inLampLight(p)) e.setCanceled(true);
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if(e.getEntity() instanceof ServerPlayer p && p.getPersistentData().contains(FORM)) stop(p);
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if(e.getEntity() instanceof ServerPlayer p) {
            long left=p.getPersistentData().getLong(NEXT)-p.level().getGameTime();
            if(left>0) p.getCooldowns().addCooldown(Hunt.HEART.get(),(int)Math.min(left,1200));
        }
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !p.isAlive()) return;
        if(p.tickCount%10==0 && p.isUnderWater() && QiDamageRules.wears(p,ModItems.TRIANGLE_ARMOR.get())
                && QiDamageRules.blocksRegularQiDrain(p)) {
            for(var effect:java.util.List.of(MobEffects.WATER_BREATHING,MobEffects.NIGHT_VISION,MobEffects.MOVEMENT_SPEED))
                p.addEffect(new MobEffectInstance(effect,effect==MobEffects.NIGHT_VISION?230:30,0,true,false));
        }
        var tag=p.getPersistentData();
        if(!tag.contains(FORM)) return;
        if(p.getHealth()<=1 || p.getInventory().countItem(Hunt.HEART.get())==0) {stop(p);return;}
        if(p.tickCount%5==0) {
            boolean lit=TormentedWraithEntity.inLampLight(p);
            if(lit) p.addEffect(new MobEffectInstance(MobEffects.GLOWING,7,0,true,false));
            p.serverLevel().sendParticles(lit?ParticleTypes.SOUL:ParticleTypes.SOUL_FIRE_FLAME,
                    p.getX(),p.getY()+1,p.getZ(),5,.35,.5,.35,.01);
        }
        long now=p.level().getGameTime();
        if(now>=tag.getLong(FORM)) {
            p.setHealth(Math.max(1,p.getHealth()-2));
            tag.putLong(FORM,now+80);
            if(p.getHealth()<=1) stop(p);
        }
    }
}
