package com.example.examplemod.disorder;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.EarlyArt;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** The same survivor stays in the survey office throughout rescue and trade. */
public final class Geologist extends WanderingTrader implements VillagerDataHolder {
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"sevenstars");
    public static final RegistryObject<EntityType<Geologist>> TYPE=TYPES.register("geologist",()->
            EntityType.Builder.of(Geologist::new,MobCategory.MISC).sized(.72F,1.95F).clientTrackingRange(10).build("sevenstars:geologist"));
    private static final EntityDataAccessor<Integer> RESCUE=SynchedEntityData.defineId(Geologist.class,EntityDataSerializers.INT);
    private static final int TRAPPED=0, INJURED=1, RESCUED=2;
    private VillagerData outfit=new VillagerData(VillagerType.PLAINS,VillagerProfession.LEATHERWORKER,3);
    private long restock;

    static void register(IEventBus bus){
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e)->e.put(TYPE.get(),Mob.createMobAttributes().build()));
    }
    public Geologist(EntityType<? extends WanderingTrader> type,Level level){
        super(type,level);
        setPersistenceRequired();
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(1,new TradeWithPlayerGoal(this));
        goalSelector.addGoal(2,new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(3,new LookAtPlayerGoal(this,Player.class,7));
    }
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(RESCUE,TRAPPED);}
    @Override public VillagerData getVillagerData(){return outfit;}
    @Override public void setVillagerData(VillagerData data){outfit=data;}
    @Override public boolean isPushable(){return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    public boolean trapped(){return entityData.get(RESCUE)==TRAPPED;}
    public boolean rescued(){return entityData.get(RESCUE)==RESCUED;}
    @Override public boolean isInvulnerableTo(DamageSource source){
        return !rescued()&&!source.is(DamageTypes.GENERIC_KILL)&&!source.is(DamageTypes.FELL_OUT_OF_WORLD)||super.isInvulnerableTo(source);
    }
    @Override protected Component getTypeName(){
        return rescued()?super.getTypeName():Component.translatable("entity.sevenstars.geologist."+(trapped()?"trapped":"injured"));
    }
    @Override public boolean shouldShowName(){return !rescued()||super.shouldShowName();}

    public boolean clearRubble(ServerPlayer player){
        if(!trapped()||player.isSpectator()||!player.mayBuild())return false;
        var level=player.serverLevel();
        var feet=blockPosition();
        var debris=BlockPos.betweenClosedStream(feet.offset(-2,0,-2),feet.offset(2,1,2))
                .filter(p->p.distManhattan(feet)<=3&&level.getBlockState(p).is(Disorder.RUBBLE.get()))
                .map(BlockPos::immutable).toList();
        // Check the entire apron first. Never mine a support block or a player's replacement.
        for(var pos:debris)if(!level.mayInteract(player,pos)||net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(
                level,player.gameMode.getGameModeForPlayer(),player,pos)<0)return false;
        if(!QiManager.consumeQi(player,EarlyArt.MINE.qiCost()))return false;
        for(var pos:debris)if(level.getBlockState(pos).is(Disorder.RUBBLE.get()))level.destroyBlock(pos,false,player);
        entityData.set(RESCUE,INJURED);
        setHealth(getMaxHealth()*.35F);
        SkillEffectEntity.spawn(player,SkillEffectEntity.Art.MINE,player.position(),6);
        SkillEffectEntity.at(level(),SkillEffectEntity.Art.STONE_CHIPS,position().add(0,.66,0),1.3,0);
        playSound(SoundEvents.DEEPSLATE_BREAK,1.3F,.79F);
        return true;
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
        if(rescued())return super.mobInteract(player,hand);
        var stack=player.getItemInHand(hand);
        var potion=PotionUtils.getPotion(stack);
        if(!trapped()&&stack.getItem() instanceof PotionItem&&(potion==Potions.HEALING||potion==Potions.STRONG_HEALING)){
            if(!level().isClientSide){
                entityData.set(RESCUE,RESCUED);
                setHealth(getMaxHealth());
                restock=level().getGameTime()+24000;
                if(!player.getAbilities().instabuild){
                    stack.shrink(1);
                    player.getInventory().placeItemBackInInventory(new ItemStack(Items.GLASS_BOTTLE));
                }
                playSound(SoundEvents.VILLAGER_YES,1,1);
                level().broadcastEntityEvent(this,(byte)14);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(hand==InteractionHand.MAIN_HAND&&!level().isClientSide)
            player.displayClientMessage(Component.translatable("message.sevenstars.geologist."+(trapped()?"trapped":"injured")),true);
        return InteractionResult.PASS;
    }
    private void sell(int price,Item item,int count,int limit){
        getOffers().add(new MerchantOffer(new ItemStack(Items.EMERALD,price),new ItemStack(item,count),limit,6,.04F));
    }
    @Override protected void updateTrades(){
        sell(18,Disorder.SEISMIC_CORE.get(),1,4);
        sell(12,Disorder.SURVEYOR.get(),1,3);
        getOffers().add(new MerchantOffer(new ItemStack(Items.AMETHYST_SHARD,12),new ItemStack(Items.EMERALD,2),12,3,.04F));
        getOffers().add(new MerchantOffer(new ItemStack(Items.RAW_GOLD,4),new ItemStack(Items.EMERALD,3),10,4,.04F));
        sell(8,Items.ECHO_SHARD,1,3);
        sell(12,Items.DIAMOND,1,3);
        sell(22,Items.ANCIENT_DEBRIS,1,1);
    }
    @Override public void aiStep(){
        super.aiStep();
        if(!level().isClientSide&&rescued()&&!isTrading()&&level().getGameTime()>=restock){
            getOffers().forEach(MerchantOffer::resetUses);
            restock=level().getGameTime()+24000;
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag n){
        super.addAdditionalSaveData(n);
        n.putInt("Rescue",entityData.get(RESCUE));
        n.putLong("NextStock",restock);
    }
    @Override public void readAdditionalSaveData(CompoundTag n){
        super.readAdditionalSaveData(n);
        entityData.set(RESCUE,n.getInt("Rescue"));
        restock=n.getLong("NextStock");
    }
}
