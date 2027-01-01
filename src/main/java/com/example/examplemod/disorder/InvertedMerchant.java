package com.example.examplemod.disorder;

import com.example.examplemod.workshop.Workshop;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.*;
import net.minecraft.network.syncher.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** Feet are attached to the underside of the market street. Never change player gravity. */
public final class InvertedMerchant extends WanderingTrader implements VillagerDataHolder {
    private static final EntityDataAccessor<VillagerData> APPEARANCE=SynchedEntityData.defineId(
            InvertedMerchant.class,EntityDataSerializers.VILLAGER_DATA);
    private static VillagerData outfit(int stall){
        return new VillagerData(VillagerType.PLAINS,switch(stall){
            case 1->VillagerProfession.TOOLSMITH;
            case 2->VillagerProfession.LIBRARIAN;
            default->VillagerProfession.FARMER;
        },3);
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();entityData.define(APPEARANCE,outfit(0));
    }
    @Override public VillagerData getVillagerData(){return entityData.get(APPEARANCE);}
    @Override public void setVillagerData(VillagerData data){entityData.set(APPEARANCE,data);}
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"sevenstars");
    public static final RegistryObject<EntityType<InvertedMerchant>> TYPE=TYPES.register("inverted_merchant",()->
            EntityType.Builder.of(InvertedMerchant::new,MobCategory.MISC).sized(.6F,1.95F).clientTrackingRange(10).build("sevenstars:inverted_merchant"));
    private BlockPos home;
    private Direction along=Direction.EAST;
    private int stall,target,pause,called;
    private long stocked;
    static void register(IEventBus bus){
        TYPES.register(bus);bus.addListener(InvertedMerchant::attributes);
    }
    private static void attributes(EntityAttributeCreationEvent e){e.put(TYPE.get(),Mob.createMobAttributes().build());}
    public InvertedMerchant(EntityType<? extends WanderingTrader> type,Level level){
        super(type,level);setNoGravity(true);setPersistenceRequired();
    }
    @Override protected void registerGoals() {}
    @Override public boolean isPushable(){return false;}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    void setMarket(BlockPos p,Direction axis,int i){
        setVillagerData(outfit(i));
        home=p;along=axis;stall=i;pause=20+i*35;target=i%2==0?2:-2;
        moveTo(p.getX()+.5,feetY(),p.getZ()+.5,axis.getClockWise().toYRot(),0);
    }
    // Keep the bounding box below the collision plane even at high world Y.
    // Subtracting a float directly from an int can round up into the ceiling.
    private double feetY(){return home.getY()-.001D-getBbHeight();}
    @Override protected void updateTrades(){
        var offers=getOffers();
        offers.add(new MerchantOffer(new ItemStack(stall==0?Items.WHEAT:stall==1?Items.CHAIN:Items.HONEY_BOTTLE,stall==0?12:3),
                new ItemStack(Items.EMERALD),12,2,.04F));
        offers.add(new MerchantOffer(new ItemStack(Items.EMERALD,3),new ItemStack(
                stall==0?Items.GLOW_BERRIES:stall==1?Items.CHERRY_SAPLING:Items.SPORE_BLOSSOM,4),10,4,.04F));
        offers.add(new MerchantOffer(new ItemStack(Items.EMERALD,10),new ItemStack(Workshop.STEEL.get(),2),6,5,.05F));
        if(stall==0)offers.add(new MerchantOffer(new ItemStack(Items.EMERALD,9),new ItemStack(IslandGoods.HOPPER.get()),8,6,.05F));
        addIslandStock();
    }
    private void offer(Item input,int cost,net.minecraft.world.level.ItemLike result,int count,int stock) {
        getOffers().add(new MerchantOffer(new ItemStack(input,cost),new ItemStack(result,count),stock,4,.03F));
    }
    private void addIslandStock(){
        var emerald=Items.EMERALD;
        var magicSteel=Workshop.STEEL.get();
        var core=com.example.examplemod.hunt.Hunt.CORE.get();
        if(stall==0){
            offer(Items.GLOW_BERRIES,16,emerald,2,12);
            offer(emerald,5,com.example.examplemod.hunt.Hunt.FRUIT.get(),2,5);
            offer(emerald,7,Items.BEE_NEST,1,3);
            offer(emerald,5,Items.MOSS_BLOCK,8,6);
        }else if(stall==1){
            offer(Items.COPPER_INGOT,12,emerald,3,8);
            offer(emerald,7,Items.POWERED_RAIL,8,6);
            offer(emerald,9,Items.PHANTOM_MEMBRANE,3,5);
            offer(emerald,9,IslandGoods.HOPPER.get(),1,6);
        }else{
            offer(com.example.examplemod.registry.ModItems.STAR_RUNE_SHARD.get(),2,emerald,5,8);
            offer(emerald,6,Items.AMETHYST_SHARD,12,8);
            offer(emerald,9,Items.EXPERIENCE_BOTTLE,6,6);
            offer(emerald,18,Items.ECHO_SHARD,1,4);
        }
        if(stall!=0)getOffers().add(new MerchantOffer(new ItemStack(emerald,24),new ItemStack(magicSteel,2),new ItemStack(core),4,8,0));
        if(stall!=1)getOffers().add(new MerchantOffer(new ItemStack(emerald,40),new ItemStack(Items.ECHO_SHARD,2),
                new ItemStack(com.example.examplemod.hunt.Hunt.PAGE_II.get()),2,10,0));
    }
    @Override public void aiStep(){
        super.aiStep();
        if(level().isClientSide||home==null||isPassenger()||!isAlive())return;
        if(!level().isLoaded(home))return;
        if(level().getGameTime()-stocked>=12000&&!isTrading()){
            getOffers().forEach(o->o.resetUses());stocked=level().getGameTime();
        }
        if(position().distanceToSqr(home.getX()+.5,feetY(),home.getZ()+.5)>64){
            home=null;setNoGravity(false);return;
        }
        setDeltaMovement(0,0,0);
        if(isTrading()){
            if(getTradingPlayer()!=null)getLookControl().setLookAt(getTradingPlayer(),30,20);
            return;
        }
        if(tickCount%20==0){
            var bell=home.relative(along,-HangingVillage.MARKETS[stall]).relative(along.getCounterClockWise(),5)
                    .above(HangingVillage.street(HangingVillage.MARKETS[stall])-3);
            if(level().isLoaded(bell)&&level().getBlockEntity(bell) instanceof net.minecraft.world.level.block.entity.BellBlockEntity tile&&tile.shaking)
                called=400;
        }
        if(called>0){called--;target=0;pause=0;}
        else if(pause>0){pause--;return;}
        var dst=home.relative(along,target);
        double dx=dst.getX()+.5-getX(),dz=dst.getZ()+.5-getZ(),len=Math.hypot(dx,dz);
        if(len<.045){
            if(called==0){target=getRandom().nextInt(5)-2;pause=30+getRandom().nextInt(55);}
            setYRot(along.getClockWise().toYRot());return;
        }
        double nx=getX()+.044*dx/len,nz=getZ()+.044*dz/len;
        var ceiling=BlockPos.containing(nx,home.getY(),nz);
        if(!level().isLoaded(ceiling)||!level().getBlockState(ceiling).isFaceSturdy(level(),ceiling,Direction.DOWN)
                ||!level().noCollision(this,getBoundingBox().move(nx-getX(),0,nz-getZ()))){
            target=0;pause=40;return;
        }
        setYRot((float)Math.toDegrees(Math.atan2(-dx,dz)));
        setPos(nx,feetY(),nz);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        if(home!=null)tag.putLong("Market",home.asLong());
        tag.putInt("Aisle",along.get2DDataValue());tag.putInt("Stall",stall);tag.putLong("StockTime",stocked);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        if(tag.contains("Market"))home=BlockPos.of(tag.getLong("Market"));
        along=Direction.from2DDataValue(tag.getInt("Aisle"));stall=Math.max(0,Math.min(2,tag.getInt("Stall")));
        setVillagerData(outfit(stall));
        stocked=tag.getLong("StockTime");setNoGravity(home!=null);
        if(!level().isClientSide&&tag.contains("Offers")&&getOffers().stream().noneMatch(o->
                o.getResult().is(com.example.examplemod.hunt.Hunt.PAGE_II.get())||o.getResult().is(com.example.examplemod.hunt.Hunt.CORE.get())))
            addIslandStock();
    }
}
