package com.example.examplemod.disorder;

import com.example.examplemod.balance.BalanceArt;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.relic.BowlItem;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.stage2.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class DisorderCombat {
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"sevenstars");
    public static final RegistryObject<EntityType<Warform>> SENTINEL=mob("fourfold_armor",1.46f,3.2f);
    // The helm owns the encounter save. The other three hitboxes are restored from it.
    public static final RegistryObject<EntityType<Warform>> FRAGMENT=TYPES.register("armor_fragment",()->
            EntityType.Builder.of(Warform::new,MobCategory.MONSTER).sized(1.46f,1.9f).fireImmune()
                    .clientTrackingRange(10).updateInterval(1).noSave().noSummon().build("sevenstars:armor_fragment"));
    public static final RegistryObject<EntityType<Warform>> ECHO=mob("armor_double",1.12f,2.45f);
    public static final RegistryObject<EntityType<Warform>> FLAME=mob("flame_incarnate",.95f,2.72f);
    public static final RegistryObject<EntityType<Rift>> RIFT=TYPES.register("disorder_cast",()->
            EntityType.Builder.<Rift>of(Rift::new,MobCategory.MISC).sized(.36f,.36f).fireImmune()
                    .clientTrackingRange(9).updateInterval(2).noSave().noSummon().build("sevenstars:disorder_cast"));
    public static RegistryObject<Item> ARMOR,FIRE_ICON;
    public static RegistryObject<Block> ANVIL;
    private static RegistryObject<EntityType<Warform>> mob(String id,float w,float h){
        return TYPES.register(id,()->EntityType.Builder.of(Warform::new,MobCategory.MONSTER)
                .sized(w,h).fireImmune().clientTrackingRange(10).build("sevenstars:"+id));
    }
    static void register(IEventBus bus,DeferredRegister<Block> blocks,DeferredRegister<Item> items){
        ANVIL=blocks.register("sealed_anvil",ForgeSeal::new);
        ARMOR=items.register("fourfold_armor",FourfoldArmor::new);
        FIRE_ICON=items.register("witchfire_icon",()->new Item(new Item.Properties()));
        items.register("fourfold_armor_spawn_egg",()->new ForgeSpawnEggItem(SENTINEL,0x39435a,0x94d2cf,new Item.Properties()));
        items.register("flame_incarnate_spawn_egg",()->new ForgeSpawnEggItem(FLAME,0x53253f,0xffac64,new Item.Properties()));
        TYPES.register(bus);bus.addListener(DisorderCombat::attributes);
    }
    static void attributes(EntityAttributeCreationEvent e){
        e.put(SENTINEL.get(),Warform.stats(420,12));
        e.put(FRAGMENT.get(),Warform.stats(ArmorFormation.HP,10));
        e.put(ECHO.get(),Warform.stats(28,7));
        e.put(FLAME.get(),Warform.stats(186,10));
    }
    public static void seal(ServerPlayer p){seal(p,true);}
    static void seal(ServerPlayer p,boolean notify){
        if(!p.isAlive()||p.isSpectator()||p.isCreative())return;
        for(String id:new String[]{SkillIds.GOAT_HORN,SkillIds.TRIANGLE,BalanceArt.GUARD.id(),FourfoldArmor.ID})
            if(SkillDisableManager.getDisabledTicks(p,id)<300)SkillDisableManager.disableSkill(p,id,300,false);
        BowlItem.disable(p,notify);
        FourfoldArmor.stop(p);
    }
    static boolean unblockable(DamageSource s){
        return s.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
    }
    private static final ThreadLocal<Boolean> REFLECTING=ThreadLocal.withInitial(()->false);
    public static boolean reflecting(){return REFLECTING.get();}
    @SubscribeEvent(priority=EventPriority.LOW)
    public static void amplify(LivingHurtEvent event){
        if(event.getEntity().hasEffect(ModEffects.FRAGILE.get())&&!unblockable(event.getSource()))
            event.setAmount(event.getAmount()*1.25F);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void hit(LivingDamageEvent event){
        var target=event.getEntity();
        if(target.level().isClientSide||event.getAmount()<=0)return;
        var src=event.getSource();
        if(target instanceof ServerPlayer p){
            if(!unblockable(src)&&FourfoldArmor.active(p,FourfoldArmor.Form.BELL)){
                event.setAmount(0);return;
            }
            Witchfire.interrupt(p);
        }
        if(REFLECTING.get()||unblockable(src)||!(src.getEntity() instanceof LivingEntity attacker)||attacker==target)return;
        if(target instanceof Warform form&&form.reflecting() ||
                target instanceof ServerPlayer player&&FourfoldArmor.active(player,FourfoldArmor.Form.SPIN)){
            try{
                REFLECTING.set(true);
                Rift.show(target,Rift.Kind.RETURN,target.getBoundingBox().getCenter(),attacker.getBoundingBox().getCenter(),7);
                int previous=attacker.invulnerableTime;
                attacker.invulnerableTime=0;
                try{
                    SkillManager.hurtWithExplicitQi(attacker,target.damageSources().indirectMagic(target,target),event.getAmount());
                }finally{
                    attacker.invulnerableTime=Math.max(attacker.invulnerableTime,previous);
                }
            }finally{REFLECTING.remove();}
        }
    }
}
