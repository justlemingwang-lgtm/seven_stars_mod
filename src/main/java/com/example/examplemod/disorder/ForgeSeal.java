package com.example.examplemod.disorder;

import com.example.examplemod.event.BossRewards;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import static net.minecraft.world.level.block.Blocks.*;

/** The arena floor is level. Kilns follow the four corners and an inverted anvil hangs over the die. */
final class ForgeSeal extends Block {
    ForgeSeal(){super(Properties.copy(LODESTONE).strength(-1,3600000).noLootTable().lightLevel(s->13).pushReaction(PushReaction.BLOCK));}
    private static final class Layout {static final SitePlan PLAN=FoundryPlan.build();}
    static SitePlan plan(){return Layout.PLAN;}
    static AABB bounds(BlockPos p){return new AABB(p).inflate(19,6,19);}
    @Override public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(l instanceof ServerLevel world&&player instanceof ServerPlayer sp&&!sp.isSpectator())summon(world,p,sp);
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    static boolean summon(ServerLevel l,BlockPos p,ServerPlayer player){
        if(l.getDifficulty()==Difficulty.PEACEFUL||!l.getBlockState(p).is(DisorderCombat.ANVIL.get()))return false;
        if(!l.getEntitiesOfClass(Warform.class,bounds(p).inflate(9),m->!m.echo()&&m.bound(p)).isEmpty())return false;
        var m=DisorderCombat.SENTINEL.get().create(l);
        if(m==null)return false;
        float yaw=(float)Math.toDegrees(Math.atan2(p.getX()+.5-player.getX(),player.getZ()-p.getZ()-.5));
        m.moveTo(p.above(),yaw,0);m.setYBodyRot(yaw);m.setYHeadRot(yaw);m.bind(p);
        if(!l.noCollision(m))return false;
        if(!player.isCreative())m.setTarget(player);
        return l.addFreshEntity(m);
    }
    static void victory(ServerLevel l,BlockPos p){
        var chest=new BossRewards(l,p);
        for(var player:l.players()){
            if(player.isAlive()&&!player.isSpectator()&&bounds(p).contains(player.position())){
                chest.add(new ItemStack(DisorderCombat.ARMOR.get()));
            }
        }
        chest.victory();
        l.playSound(null,p,SoundEvents.UI_TOAST_CHALLENGE_COMPLETE,SoundSource.BLOCKS,1.5f,.72f);
    }
}
