package com.example.examplemod.ember;

import com.example.examplemod.light.RematchBeacon;
import com.example.examplemod.event.BossRewards;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import static com.example.examplemod.ember.Embers.*;

public final class DragonAltar extends BaseEntityBlock {
    DragonAltar(){super(Properties.copy(Blocks.LODESTONE).lightLevel(s->12).strength(-1,3600000).noLootTable().pushReaction(PushReaction.BLOCK));}
    @Override public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Heart(p,s);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
        return l.isClientSide?null:createTickerHelper(t,HEART.get(),Heart::tick);
    }
    @Override public InteractionResult use(BlockState s, Level l, BlockPos at, Player p, InteractionHand hand, BlockHitResult hit){
        if(p instanceof ServerPlayer player) ((Heart)l.getBlockEntity(at)).challenge(player,hand);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    public static boolean inside(BlockPos center,Player p){
        return p.isAlive() && !p.isSpectator() && center.distToCenterSqr(p.position())<42*42;
    }
    public static final class Heart extends BlockEntity {
        UUID boss;
        int absent;
        boolean won;
        final Set<UUID> pending=new HashSet<>();
        Heart(BlockPos p,BlockState s){super(HEART.get(),p,s);}
        public void challenge(ServerPlayer p,InteractionHand hand){
            if(p.isSpectator()||!(level instanceof ServerLevel l))return;
            if(pending.remove(p.getUUID())){
                var chest=new BossRewards(l,worldPosition);
                RedArt.grant(p,chest::add);
                chest.deposit();
                setChanged();return;
            }
            if(boss!=null)return;
            var fee=p.getItemInHand(hand);
            if(won && !fee.is(SCALE.get())){
                p.displayClientMessage(Component.translatable("message.sevenstars.offer_red"),true);return;
            }
            var dragon=DRAGON.get().create(l);
            if(dragon==null)return;
            var from=worldPosition.above();
            dragon.moveTo(from.getX()+.5,from.getY(),from.getZ()+.5,0,0);
            int players=(int)l.players().stream().filter(other->inside(worldPosition,other)).count();
            dragon.awaken(worldPosition,p,Math.max(1,Math.min(players,4)));
            if(!l.addFreshEntity(dragon))return;
            if(won&&!p.isCreative())fee.shrink(1);
            RematchBeacon.clear(l,worldPosition);
            boss=dragon.getUUID();won=false;absent=0;
            setChanged();
        }
        static void tick(Level world,BlockPos pos,BlockState state,Heart h){
            if(!(world instanceof ServerLevel l)||l.getGameTime()%20!=0)return;
            if(h.won){RematchBeacon.show(l,pos);return;}
            if(h.boss==null)return;
            var entity=l.getEntity(h.boss);
            if(entity instanceof RedDragon && l.players().stream().anyMatch(p->inside(pos,p)))h.absent=0;
            else if(++h.absent>=30){
                if(entity!=null)entity.discard();
                h.boss=null;h.absent=0;h.setChanged();
            }
        }
        void victory(RedDragon dragon){
            if(!dragon.getUUID().equals(boss)||!(level instanceof ServerLevel l))return;
            won=true;boss=null;
            var chest=new BossRewards(l,worldPosition);
            pending.addAll(dragon.fighters);
            for(var p:l.players()) if(pending.remove(p.getUUID()))RedArt.grant(p,chest::add);
            RematchBeacon.show(l,worldPosition);
            chest.add(new ItemStack(SCALE.get(),3+l.random.nextInt(3)));
            chest.add(new ItemStack(FANG.get(),1+l.random.nextInt(2)));
            int roll=l.random.nextInt(100);
            if(roll<55)chest.add(net.minecraft.world.item.enchantment.EnchantmentHelper.enchantItem(
                    l.random,new ItemStack(Items.DIAMOND_AXE),26,false));
            else if(roll<85)chest.add(new ItemStack(Items.ANCIENT_DEBRIS,1+l.random.nextInt(2)));
            else chest.add(new ItemStack(roll<97?Items.NETHERITE_INGOT:Items.RIB_ARMOR_TRIM_SMITHING_TEMPLATE));
            chest.victory();
            setChanged();
        }
        @Override public void load(CompoundTag tag){
            super.load(tag);boss=tag.hasUUID("Dragon")?tag.getUUID("Dragon"):null;
            won=tag.getBoolean("Won");pending.clear();
            for(var entry:tag.getList("Pending",11))pending.add(net.minecraft.nbt.NbtUtils.loadUUID(entry));
        }
        @Override protected void saveAdditional(CompoundTag tag){
            super.saveAdditional(tag);
            if(boss!=null)tag.putUUID("Dragon",boss);
            tag.putBoolean("Won",won);
            var list=new net.minecraft.nbt.ListTag();
            for(var id:pending)list.add(net.minecraft.nbt.NbtUtils.createUUID(id));
            tag.put("Pending",list);
        }
    }
}
