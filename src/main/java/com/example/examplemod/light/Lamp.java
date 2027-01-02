package com.example.examplemod.light;

import com.example.examplemod.event.BossRewards;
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

import java.util.UUID;
import com.example.examplemod.balance.Balance;
import com.example.examplemod.stage2.QiDamageRules;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.*;

public final class Lamp extends BaseEntityBlock {
    final boolean natural;
    Lamp(boolean natural){
        super(Properties.copy(Blocks.SEA_LANTERN).lightLevel(s->s.getValue(LIT)?15:0).strength(-1,3600000).noLootTable().pushReaction(PushReaction.BLOCK));
        this.natural=natural;registerDefaultState(defaultBlockState().setValue(LIT,true));
    }
    static final net.minecraft.world.level.block.state.properties.BooleanProperty LIT=net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> builder){builder.add(LIT);}
    public boolean hasAnalogOutputSignal(BlockState state){return !natural;}
    public int getAnalogOutputSignal(BlockState state,Level l,BlockPos p){
        return l.getBlockEntity(p) instanceof Heart h?h.signal:0;
    }
    public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Heart(p,s);}
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
        return l.isClientSide?null:createTickerHelper(t,HEART.get(),Heart::tick);
    }
    public static void hit(ServerPlayer player,BlockPos p){
        var l=player.serverLevel();
        Garden.Window.pulse(l,p);
        if(l.getBlockEntity(p) instanceof Heart h && h.natural())h.start(l,player);
    }
    public InteractionResult use(BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
        if(!natural||!(l.getBlockEntity(pos) instanceof Heart heart))return InteractionResult.PASS;
        if(p instanceof ServerPlayer sp){
            if(heart.claim(sp))return InteractionResult.SUCCESS;
            if(heart.won&&p.getItemInHand(hand).is(INGOT.get())){
                if(heart.sealed(sp))return InteractionResult.SUCCESS;
                heart.sponsor=p.getUUID();heart.setChanged();
                sp.displayClientMessage(Component.translatable("message.sevenstars.offer_sun"),true);
            }else heart.report(sp);
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    static final class Heart extends BlockEntity{
        int countdown,absent,signal;
        long arrival;
        @Override public CompoundTag getUpdateTag(){
            var tag=new CompoundTag();
            if(countdown>0&&level!=null)tag.putLong("Arrival",level.getGameTime()+countdown);
            return tag;
        }
        @Override public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket(){
            return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
        }
        boolean rematch;
        UUID boss,sponsor;
        boolean won;
        final java.util.Set<UUID> unclaimed=new java.util.HashSet<>();
        Heart(BlockPos p,BlockState s){super(HEART.get(),p,s);}
        boolean natural(){return getBlockState().is(ALTAR.get());}
        AABB hall(){return new AABB(worldPosition).inflate(52,14,36).expandTowards(0,49,0);}
        java.util.List<LightMob> enemies(){
            return level.getEntitiesOfClass(LightMob.class,hall(),e->e.isAlive()&&worldPosition.equals(e.origin)&&e.post!=null);
        }
        int cages(){
            int total=0;
            for(var a:Cathedral.CAGES)if(level.getBlockState(worldPosition.offset(a[0],a[1],a[2])).is(Blocks.SPAWNER))total++;
            return total;
        }
        void report(ServerPlayer sp){
            for(var mob:enemies())mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING,80));
            sp.displayClientMessage(Component.translatable("message.sevenstars.sun_hall",cages(),enemies().size()),true);
        }
        boolean sealed(ServerPlayer p) {
            if (p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("sevenstars_azure_dragon_reward")) return false;
            p.displayClientMessage(Component.translatable("message.sevenstars.sanctuary_sealed"),true);
            return true;
        }
        void start(ServerLevel l,ServerPlayer p){
            if(sealed(p)) return;
            if(boss!=null||countdown>0)return;
            if(cages()!=0||!enemies().isEmpty()){report(p);return;}
            if(won){
                if(!p.getUUID().equals(sponsor)){report(p);return;}
                int slot=p.getInventory().findSlotMatchingItem(new ItemStack(INGOT.get()));
                if(slot<0&&!p.isCreative())return;
                if(!p.isCreative())p.getInventory().removeItem(slot,1);
                sponsor=null;won=false;rematch=true;
                RematchBeacon.clear(l, worldPosition);
            }
            countdown=100;
            l.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
            setChanged();
        }
        boolean claim(ServerPlayer sp){
            if(!unclaimed.remove(sp.getUUID()))return false;
            var chest=new BossRewards(sp.serverLevel(),worldPosition);
            SunArt.reward(sp,chest::add);
            chest.deposit();
            setChanged();return true;
        }
        void victory(LightMob mob){
            if(!mob.getUUID().equals(boss))return;
            won=true;boss=null;
            RematchBeacon.show(level, worldPosition);
            unclaimed.addAll(mob.fighters);
            var l=(ServerLevel)level;
            var chest=new BossRewards(l,worldPosition);
            for(var p:l.players())if(unclaimed.remove(p.getUUID()))SunArt.reward(p,chest::add);
            if(rematch)chest.add(new ItemStack(CORE.get()));
            chest.add(new ItemStack(SHARD.get(),8+l.random.nextInt(5)));
            chest.add(new ItemStack(com.example.examplemod.workshop.Workshop.STEEL.get(),2+l.random.nextInt(3)));
            chest.add(new ItemStack(INGOT.get(),3+l.random.nextInt(3)));
            chest.victory();
            setChanged();
        }
        void summon(ServerLevel l){
            var b=BOSS.get().create(l);
            if(b==null)return;
            b.moveTo(worldPosition.getX()+.5,worldPosition.getY(),worldPosition.getZ()+3.5,180,0);
            b.origin=worldPosition;
            int n=(int)l.players().stream().filter(p->!p.isSpectator()&&hall().contains(p.position())).count();
            double hp=480+216*Math.max(0,n-1);
            b.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(hp);
            b.setHealth((float)hp);
            b.setPersistenceRequired();
            if(l.addFreshEntity(b)){
                boss=b.getUUID();absent=0;
                b.playSound(SoundEvents.TRIDENT_HIT_GROUND,1.5f,.65f);
            }
            setChanged();
        }
        static void tick(Level level,BlockPos pos,BlockState s,Heart h){
            ServerLevel l=(ServerLevel)level;
            long t=l.getGameTime();
            if(t%5==0){
                boolean on=h.natural()||!l.hasNeighborSignal(pos);
                if(s.getValue(LIT)!=on)l.setBlockAndUpdate(pos,s.setValue(LIT,on));
                int minimum=16;
                Vec3 center=Vec3.atCenterOf(pos);
                for(var e:l.getEntitiesOfClass(LivingEntity.class,new AABB(pos).inflate(16))){
                    if(!e.isAlive()||e.isSpectator()||e instanceof net.minecraft.world.entity.decoration.ArmorStand
                        ||e.getBoundingBox().getCenter().distanceToSqr(center)>256)continue;
                    minimum=Math.min(minimum,15*QiManager.getQi(e)/Math.max(1,QiManager.getMaxQi(e)));
                    if(!on)continue;
                    var tag=e.getPersistentData();
                    if(tag.getLong("SevenStarsLightPulse")==t+1)continue;
                    tag.putLong("SevenStarsLightPulse",t+1);
                    boolean half=e instanceof Player p&&!QiDamageRules.equipped(p).isEmpty()&&!Balance.reserveMode(p);
                    QiManager.addQi(e,half?(t%10==0?2:1):3);
                }
                if(minimum==16)minimum=0;
                if(!h.natural()&&h.signal!=minimum){
                    h.signal=minimum;l.updateNeighbourForOutputSignal(pos,s.getBlock());
                }
            }
            if(!h.natural())return;
            if(h.won && t%40==0) RematchBeacon.show(l, pos);
            if(h.countdown>0){
                if(h.countdown%20==0)l.playSound(null,pos,SoundEvents.BELL_BLOCK,SoundSource.BLOCKS,2,1);
                if(h.countdown==12)l.playSound(null,pos,SoundEvents.TRIDENT_RETURN,SoundSource.HOSTILE,1.8f,.53f);
                if(--h.countdown==0)h.summon(l);
                h.setChanged();
            }
            if(h.boss!=null&&t%20==0){
                var e=l.getEntity(h.boss);
                if(e==null||l.players().stream().noneMatch(p->p.isAlive()&&!p.isSpectator()&&h.hall().contains(p.position())))h.absent++;
                else h.absent=0;
                if(h.absent>=30){if(e!=null)e.discard();h.boss=null;h.absent=0;h.setChanged();}
            }
        }
        public void load(CompoundTag t){
            super.load(t);
            arrival=t.getLong("Arrival");
            countdown=t.getInt("Intro");won=t.getBoolean("Won");rematch=t.getBoolean("Rematch");
            boss=t.hasUUID("Boss")?t.getUUID("Boss"):null;
            sponsor=t.hasUUID("Sponsor")?t.getUUID("Sponsor"):null;
            unclaimed.clear();
            for(var id:t.getList("Pending",11))unclaimed.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
        }
        protected void saveAdditional(CompoundTag t){
            super.saveAdditional(t);t.putInt("Intro",countdown);t.putBoolean("Won",won);t.putBoolean("Rematch",rematch);
            if(boss!=null)t.putUUID("Boss",boss);
            if(sponsor!=null)t.putUUID("Sponsor",sponsor);
            var pending=new net.minecraft.nbt.ListTag();
            for(var id:unclaimed)pending.add(net.minecraft.nbt.NbtUtils.createUUID(id));
            t.put("Pending",pending);
        }
    }
}
