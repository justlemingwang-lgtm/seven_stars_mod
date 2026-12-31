package com.example.examplemod.hunt;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import java.util.List;

public final class SpellGolem extends IronGolem {
    public SpellGolem(EntityType<? extends IronGolem> type, Level level) {
        super(type,level);
        setPlayerCreated(true);
    }

    public static AttributeSupplier.Builder attributes() {
        return IronGolem.createAttributes().add(Attributes.MAX_HEALTH,160)
                .add(Attributes.ARMOR,10).add(Attributes.ATTACK_DAMAGE,20);
    }

    @Override public boolean canAttack(LivingEntity target) {
        return !(target instanceof Player) && super.canAttack(target);
    }

    @Override public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel l)) return;
        if (tickCount%32==0) SkillEffectEntity.at(l,SkillEffectEntity.Art.WISP,position().add(0,.65,0),.8,1);
        LivingEntity foe=getTarget();
        if (!(foe instanceof Enemy) || !foe.isAlive() || !canAttack(foe)) return;
        if (tickCount%160==0 && QiManager.consumeQi(this,16)) {
            addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,80,1,false,false,true));
            for(Player friend:l.getEntitiesOfClass(Player.class,getBoundingBox().inflate(6),this::hasLineOfSight))
                friend.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,80,0,false,false,true));
            SkillEffectEntity.cue(this, SkillEffectEntity.Art.PARRY, position(), 2.4, 1);
        }
        if (tickCount%45==0 && distanceToSqr(foe)<225 && hasLineOfSight(foe) && QiManager.consumeQi(this,10)) {
            SkillEffectEntity.beam(this,SkillEffectEntity.Art.LIGHT,getEyePosition(),foe.getBoundingBox().getCenter());
            if(SkillManager.hurtWithExplicitQi(foe,damageSources().indirectMagic(this,this),10))
                SkillManager.drain(null,foe,20,0);
        }
    }

    public static final class Head extends Block {
        public Head() {super(BlockBehaviour.Properties.copy(Blocks.CARVED_PUMPKIN).lightLevel(s->9));}
        @Override public void setPlacedBy(Level world,BlockPos pos,BlockState state,LivingEntity owner,ItemStack stack) {
            if (!(world instanceof ServerLevel level)) return;
            if (com.example.examplemod.workshop.Scarecrow.assemble(level,pos,owner)) return;
            BlockPos chest=pos.below(),feet=chest.below();
            for(Direction dir:List.of(Direction.EAST,Direction.NORTH)) {
                var parts=List.of(chest,feet,chest.relative(dir),chest.relative(dir.getOpposite()));
                if(!parts.stream().allMatch(p->level.getBlockState(p).is(Hunt.STEEL.get()))) continue;
                for(BlockPos p:BlockPos.betweenClosed(feet.offset(-1,0,-1),pos.offset(1,0,1)))
                    if(!p.equals(pos) && !parts.contains(p) && !level.getBlockState(p).isAir()) return;
                SpellGolem golem=Hunt.GOLEM.get().create(level);
                if(golem==null) return;
                golem.moveTo(feet.getX()+.5,feet.getY(),feet.getZ()+.5,dir.toYRot()+90,0);
                if(!level.addFreshEntity(golem)) return;
                level.removeBlock(pos,false);
                parts.forEach(p->level.removeBlock(p,false));
                SkillEffectEntity.spawn(golem, SkillEffectEntity.Art.REFILL, golem.position(), 1.9);
                return;
            }
        }
    }
}
