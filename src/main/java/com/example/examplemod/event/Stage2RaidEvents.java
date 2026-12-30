package com.example.examplemod.event;

import com.example.examplemod.Config;
import com.example.examplemod.hunt.Hunt;
import com.example.examplemod.registry.*;
import com.example.examplemod.skill.*;
import com.example.examplemod.stage2.QiDamageRules;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class Stage2RaidEvents {
    private static final String UNLOCK="SevenStarsHornFound", NEXT="SevenStarsNextHunt";
    private static CompoundTag history(Player p) {
        var tag=p.getPersistentData();
        if (!tag.contains(Player.PERSISTED_NBT_TAG)) tag.put(Player.PERSISTED_NBT_TAG,new CompoundTag());
        return tag.getCompound(Player.PERSISTED_NBT_TAG);
    }
    public static void unlock(Player p) { history(p).putBoolean(UNLOCK,true); }

    public static boolean carrying(Player p) {
        return p.getInventory().countItem(ModItems.COMPLETE_GOAT_HORN.get())>0
                || p.getOffhandItem().is(ModItems.COMPLETE_GOAT_HORN.get())
                || p.getInventory().countItem(ModItems.GOAT_HORN_ARMOR.get())>0
                || QiDamageRules.wears(p,ModItems.GOAT_HORN_ARMOR.get());
    }

    public static boolean eligible(ServerPlayer p) {
        if (!history(p).getBoolean(UNLOCK) && (carrying(p) || p.getInventory().countItem(ModItems.GOAT_HORN_SCROLL.get())>0
                || SkillManager.getData(p).map(d->d.isUnlocked(SkillRegistry.GOAT_HORN)).orElse(false))) unlock(p);
        return history(p).getBoolean(UNLOCK);
    }

    @SubscribeEvent public static void wave(EntityJoinLevelEvent e) {
        if (e.loadedFromDisk() || !(e.getLevel() instanceof ServerLevel level)
                || !(e.getEntity() instanceof Raider unit) || unit.getType()==ModEntities.GOAT_HUNTER_BUTCHER.get()) return;
        reinforce(level,unit,level.players());
    }
    public static void reinforce(ServerLevel level, Raider unit,List<ServerPlayer> defenders) {
        var raid=unit.getCurrentRaid();
        int n=unit.getWave();
        // Vanilla increments groupsSpawned after inserting the wave. Ignore later recruits.
        if (raid==null || !raid.isActive() || n<3 || n%2==0 || raid.getGroupsSpawned()>=n) return;
        if (defenders.stream().noneMatch(p->!p.isSpectator() && p.blockPosition().closerThan(raid.getCenter(),96) && eligible(p))) return;
        if (raid.getAllRaiders().stream().anyMatch(r->r.getWave()==n && r.getType()==ModEntities.GOAT_HUNTER_BUTCHER.get())) return;
        var butcher=ModEntities.GOAT_HUNTER_BUTCHER.get().create(level);
        if (butcher!=null) raid.joinRaid(n,butcher,unit.blockPosition().below(),false);
    }

    @SubscribeEvent public static void preventFriendlyFire(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getEntity() instanceof Mob victim && event.getSource().getEntity() instanceof Mob attacker
                && attacker.getPersistentData().getBoolean("SevenStarsHunt")
                && victim.getPersistentData().getBoolean("SevenStarsHunt")) event.setCanceled(true);
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) return;
        if (!history(p).getBoolean(UNLOCK) && (p.tickCount%20!=0 || !eligible(p))) return;
        ServerLevel level=p.serverLevel();
        if (p.isCreative() || level.dimension()!=Level.OVERWORLD || level.getDifficulty()==Difficulty.PEACEFUL
                || history(p).getLong(NEXT)>level.getGameTime() || !level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        double rate=Config.HUNT_CHANCE.get(), roll=p.getRandom().nextDouble();
        if (roll>=2*rate || roll>=rate && !carrying(p) || level.isRaided(p.blockPosition())) return;
        if (level.getEntitiesOfClass(Mob.class,p.getBoundingBox().inflate(80),
                m->m.isAlive() && m.getPersistentData().getBoolean("SevenStarsHunt")).isEmpty() && start(p)) {
            for (ServerPlayer other:level.players()) if (other.distanceToSqr(p)<6400)
                history(other).putLong(NEXT,level.getGameTime()+Config.HUNT_COOLDOWN.get());
        }
    }

    public static boolean start(ServerPlayer p) {
        var level=p.serverLevel();
        var rng=p.getRandom();
        List<EntityType<? extends Mob>> group=new ArrayList<>();
        group.add(ModEntities.GOAT_HUNTER_BUTCHER.get());
        group.add(EntityType.VINDICATOR);
        group.add(rng.nextBoolean()?EntityType.EVOKER:EntityType.PILLAGER);
        group.add(switch(rng.nextInt(4)) {
            case 0 -> Hunt.WARLOCK.get();
            case 1 -> Hunt.APPRENTICE.get();
            case 2 -> Hunt.CULTIST.get();
            default -> Hunt.MIRAGE.get();
        });
        for(int i=0,count=2+rng.nextInt(2);i<count;i++) group.add(Hunt.DOG.get());
        for(int i=0;i<8;i++) {
            double angle=rng.nextDouble()*Math.PI*2;
            BlockPos center=p.blockPosition().offset((int)(26*Math.cos(angle)),0,(int)(26*Math.sin(angle)));
            var occupied=new ArrayList<BlockPos>();
            List<Mob> ready=new ArrayList<>();
            for(var type:group) {
                Mob m=type.create(level);
                if(m==null) break;
                for(int tryPos=0;tryPos<16;tryPos++) {
                    BlockPos xz=center.offset(rng.nextInt(11)-5,0,rng.nextInt(11)-5);
                    if (!level.hasChunkAt(xz) || !level.getWorldBorder().isWithinBounds(xz)) continue;
                    BlockPos pos=level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,xz);
                    if (Math.abs(pos.getY()-p.getY())>9 || occupied.stream().anyMatch(k->k.closerThan(pos,2))
                        || !level.getBlockState(pos.below()).isValidSpawn(level,pos.below(),type)) continue;
                    m.moveTo(Vec3.atBottomCenterOf(pos));
                    if (!level.noCollision(m) || level.containsAnyLiquid(m.getBoundingBox())) continue;
                    occupied.add(pos);
                    ready.add(m);
                    break;
                }
                if (!ready.contains(m)) break;
            }
            if (ready.size()!=group.size()) continue;
            for(Mob m:ready) {
                m.finalizeSpawn(level,level.getCurrentDifficultyAt(m.blockPosition()),MobSpawnType.EVENT,null,null);
                if(m instanceof Raider r) r.setCanJoinRaid(false);
                m.getPersistentData().putBoolean("SevenStarsHunt",true);
                m.setTarget(p);
                level.addFreshEntity(m);
            }
            level.playSound(null,center,net.minecraft.sounds.SoundEvents.RAID_HORN.value(),net.minecraft.sounds.SoundSource.HOSTILE,2,.7F);
            return true;
        }
        return false;
    }
}