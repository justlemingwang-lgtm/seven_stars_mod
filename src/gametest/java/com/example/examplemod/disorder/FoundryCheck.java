package com.example.examplemod.disorder;

import com.example.examplemod.balance.*;
import com.example.examplemod.hunt.*;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.*;
import com.example.examplemod.skill.*;
import com.example.examplemod.stage2.*;
import com.mojang.authlib.GameProfile;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraftforge.common.util.*;
import net.minecraftforge.gametest.*;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import static com.example.examplemod.disorder.DisorderCombat.*;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public final class FoundryCheck {
    static FakePlayer player(ServerLevel w){
        var p=new FakePlayer(w,new GameProfile(UUID.randomUUID(),"ForgeTest")){
            // FakePlayerNetHandler deliberately discards all teleport packets.
            @Override public void teleportTo(double x,double y,double z){moveTo(x,y,z);}
        };
        QiManager.setMaxQi(p,100,true);
        return p;
    }
    static ItemStack item(String id){return new ItemStack(ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("sevenstars",id)));}
    // ServerPlayer starts with 60 ticks of spawn immunity, and Forge's FakePlayer always rejects PvP.
    // Run the real armor, Hurt/Damage events and health changes without connection-level checks.
    static final class Duelist extends FakePlayer {
        Duelist(ServerLevel w){
            super(w,new GameProfile(UUID.randomUUID(),"ArmorTest"));
            getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(200);
            setHealth(200);QiManager.setMaxQi(this,100,true);
        }
        @Override public boolean canHarmPlayer(net.minecraft.world.entity.player.Player other){return true;}
        @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource src){return false;}
        @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource src,float damage){
            actuallyHurt(src,damage);
            return true;
        }
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void witchfireChannel(GameTestHelper t){
        var w=t.getLevel();var p=new Duelist(w);var v=new Duelist(w);
        var base=t.absolutePos(new BlockPos(2,0,2)).atY(w.getMaxBuildHeight()-60);
        p.moveTo(base,0,0);v.moveTo(base.south(4),180,0);
        w.addNewPlayer(p);w.addNewPlayer(v);
        try{
            Witchfire.reward(p);
            var book=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
            p.setItemInHand(InteractionHand.MAIN_HAND,book);
            SkillManager.writeSkill(p,SevenStarScrollHelper.Source.MAIN_HAND,0,"witchfire");
            SkillManager.castSlot(p,0);
            t.assertTrue(Witchfire.busy(p)&&QiManager.getQi(p)==52,"cast from book");
            var tick=new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END,p);
            for(int i=0;i<40;i++){
                t.assertTrue(Witchfire.busy(p),"early release");
                Witchfire.update(tick);
                if(i==14)t.assertTrue(!SkillDisableManager.isSkillDisabled(v,FourfoldArmor.ID),"early seal");
                if(i==15)t.assertTrue(SkillDisableManager.getDisabledTicks(v,FourfoldArmor.ID)==300,"fourth hit");
            }
            t.assertTrue(!Witchfire.busy(p)&&v.getHealth()==160&&QiManager.getQi(v)==36,"eight hits "+v.getHealth()+" "+QiManager.getQi(v));
            Witchfire.ART.cast(p);
            p.hurt(w.damageSources().magic(),4);
            t.assertTrue(!Witchfire.busy(p)&&p.hasEffect(ModEffects.FRAGILE.get()),"failed to cancel on injury");
            float hp=p.getHealth();p.hurt(w.damageSources().magic(),4);
            t.assertTrue(p.getHealth()==hp-5,"fragility");
        }finally{for(var user:List.of(p,v))w.removePlayerImmediately(user,Entity.RemovalReason.DISCARDED);}
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void bellsAndThorns(GameTestHelper t){
        var w=t.getLevel();var p=new Duelist(w);
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow().setEquippedCurio(QiDamageRules.SLOT,0,new ItemStack(ARMOR.get()));
        FourfoldArmor.Form.BELL.cast(p);
        t.assertTrue(SkillManager.hurtWithExplicitQi(p,w.damageSources().magic(),10)&&p.getHealth()==200,"bell took health");
        SkillManager.applyCombatQiDrain(p,13);t.assertTrue(QiManager.getQi(p)==87,"bell blocked Qi");
        var mob=SENTINEL.get().create(w);mob.moveTo(t.absolutePos(new BlockPos(2,1,2)),0,0);
        w.addFreshEntity(mob);mob.begin(Warform.Move.SPIN);
        p.moveTo(mob.blockPosition().south(2),0,0);
        t.runAfterDelay(13,()->{
            FourfoldArmor.Form.SPIN.cast(p);
            float hp=mob.getHealth();
            SkillManager.applySkillDamage(p,mob,6);
            t.assertTrue(p.getHealth()==194&&mob.getHealth()==hp-6,"reflection must happen once "+p.getHealth()+" "+mob.getHealth());
            mob.discard();t.succeed();
        });
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void secondPage(GameTestHelper t){
        var l=t.getLevel();var book=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        var grid=new SimpleContainer(new ItemStack(Hunt.PAGE_II.get()),book,new ItemStack(ModItems.QI_CRYSTAL_SHARD.get()));
        var recipes=l.getRecipeManager();
        t.assertTrue(recipes.getRecipeFor(RecipeType.SMITHING,grid,l).isEmpty(),"skipped first page");
        int slots=SevenStarScrollHelper.getSlotCount(book);
        book.getOrCreateTag().putBoolean(SevenStarScrollHelper.EXTENDED,true);
        SevenStarScrollHelper.setSkill(book,slots,"chop");
        var copy=recipes.getRecipeFor(RecipeType.SMITHING,grid,l).orElseThrow().assemble(grid,l.registryAccess());
        SevenStarScrollHelper.setSkill(copy,slots+1,"witchfire");
        t.assertTrue(SevenStarScrollHelper.getSlotCount(copy)==slots+2&&"chop".equals(SevenStarScrollHelper.getSkill(copy,slots))
                &&"witchfire".equals(SevenStarScrollHelper.getSkill(copy,slots+1)),"lost page");
        grid.setItem(1,copy);
        t.assertTrue(recipes.getRecipeFor(RecipeType.SMITHING,grid,l).isEmpty(),"unlimited upgrades");
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void archmage(GameTestHelper t){
        var l=t.getLevel();var p=player(l);
        for(var type:ArmorItem.Type.values())p.setItemSlot(type.getSlot(),item("mage_"+type.getName()));
        for(var type:ArmorItem.Type.values()){
            t.assertTrue(WanderingMage.grade(p)==1,"lost mixed set bonus");
            var base=p.getItemBySlot(type.getSlot());
            base.getOrCreateTag().putInt("Example",72);
            var grid=new SimpleContainer(new ItemStack(Hunt.CORE.get()),base,item("solar_ingot"));
            var upgraded=l.getRecipeManager().getRecipeFor(RecipeType.SMITHING,grid,l).orElseThrow().assemble(grid,l.registryAccess());
            t.assertTrue(upgraded.is(item("archmage_"+type.getName()).getItem())&&upgraded.getOrCreateTag().getInt("Example")==72,"lost gear tag");
            p.setItemSlot(type.getSlot(),upgraded);
        }
        t.assertTrue(WanderingMage.grade(p)==2&&WanderingMage.power(p)==1.35f,"missing archmage bonus");
        var trader=InvertedMerchant.TYPE.get().create(l);
        trader.setMarket(BlockPos.ZERO,Direction.NORTH,2);
        var offers=trader.getOffers();
        t.assertTrue(offers.stream().anyMatch(o->o.getResult().is(Hunt.CORE.get()))&&offers.stream().anyMatch(o->o.getResult().is(Hunt.PAGE_II.get())),"market");
        offers.removeIf(o->o.getResult().is(Hunt.PAGE_II.get())||o.getResult().is(Hunt.CORE.get()));
        var tag=trader.saveWithoutId(new CompoundTag());
        var other=InvertedMerchant.TYPE.get().create(l);other.load(tag);
        int size=other.getOffers().size();
        other.load(other.saveWithoutId(new CompoundTag()));
        t.assertTrue(other.getOffers().size()==size&&other.getOffers().stream().anyMatch(o->o.getResult().is(Hunt.CORE.get())),"market migration");
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void silentFireSeal(GameTestHelper t){
        var p=new FakePlayer(t.getLevel(),new GameProfile(UUID.randomUUID(),"FireSealTest")){
            int messages;
            @Override public void displayClientMessage(net.minecraft.network.chat.Component message,boolean overlay){
                if(overlay)messages++;
            }
        };
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow().setEquippedCurio(QiDamageRules.SLOT,0,
                new ItemStack(ModItems.POTTERY_BOWL.get()));
        t.assertTrue(QiDamageRules.blocksRegularQiDrain(p),"bowl not equipped");
        p.messages=0;
        seal(p,false);
        t.assertTrue(p.messages==0&&SkillDisableManager.getDisabledTicks(p,SkillIds.FULL_BOWL)==300,
                "executioner should seal the bowl without a countdown message");
        SkillDisableManager.clearDisabledSkill(p,SkillIds.FULL_BOWL);
        com.example.examplemod.relic.ChainLinks.seal(p);
        t.assertTrue(p.messages==1,"ordinary chain notification changed");
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void formAndSeal(GameTestHelper t){
        var p=player(t.getLevel());
        var inv=CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
        inv.setEquippedCurio(QiDamageRules.SLOT,0,new ItemStack(ARMOR.get()));
        t.assertTrue(QiDamageRules.blocksRegularQiDrain(p),"no defense");
        FourfoldArmor.cycle(p);SkillManager.castDefense(p);
        t.assertTrue(QiManager.getQi(p)==62&&FourfoldArmor.active(p,FourfoldArmor.Form.BELL),"activation");
        FourfoldArmor.cycle(p);SkillManager.castDefense(p);
        t.assertTrue(QiManager.getQi(p)==62,"mode switch bypassed cooldown");
        seal(p);
        t.assertTrue(!FourfoldArmor.active(p,FourfoldArmor.Form.BELL)&&!QiDamageRules.blocksRegularQiDrain(p),"seal");
        p=player(t.getLevel());
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow().setEquippedCurio(QiDamageRules.SLOT,0,new ItemStack(Road.LEVEL.get()));
        SkillManager.grantSkillDirect(p,"level_guard");Balance.toggleLevel(p,-1);seal(p);
        t.assertTrue(Balance.reserveMode(p)&&!SkillDisableManager.isSkillDisabled(p,"level_guard"),"sealed reserve");
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void armorDamage(GameTestHelper t){
        var w=t.getLevel();var m=SENTINEL.get().create(w);
        m.moveTo(t.absolutePos(new BlockPos(2,1,2)),0,0);w.addFreshEntity(m);
        var p=player(w);float hp=m.getHealth();
        m.hurt(w.damageSources().playerAttack(p),20);
        t.assertTrue(Math.abs(hp-m.getHealth()-1)<.02f,"physical resistance");
        m.invulnerableTime=0;m.hurt(w.damageSources().magic(),20);
        t.assertTrue(Math.abs(hp-m.getHealth()-21)<.02f,"magic resistance");
        m.begin(Warform.Move.BELL);
        QiManager.setMaxQi(m,100,true);
        t.runAfterDelay(14,()->{
            float before=m.getHealth();
            t.assertTrue(SkillManager.applySkillDamage(p,m,37)&&m.getHealth()==before,"bell breached");
            SkillManager.applySkillQiDrain(p,m,110);
            t.assertTrue(m.move()==Warform.Move.BROKEN && m.getHealth()==before && QiManager.getQi(m)==0
                    && QiManager.collapseTicks(m)==120, "bell should break without direct damage");
            var reloaded=SENTINEL.get().create(w);
            reloaded.load(m.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            t.assertTrue(reloaded.move()==Warform.Move.BROKEN && reloaded.frame()==0
                    && QiManager.collapseTicks(reloaded)==120, "warform recovery on reload");
            m.splitEchoes(p);
            var doubles=w.getEntitiesOfClass(Warform.class,m.getBoundingBox().inflate(9),Warform::echo);
            t.assertTrue(doubles.size()==2,"not two echoes");
            for(var d:doubles){for(int i=0;i<200;i++)w.tickNonPassenger(d);t.assertTrue(d.isRemoved(),"echo persisted");}
            m.discard();t.succeed();
        });
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void flyingPieces(GameTestHelper t){
        var w=t.getLevel();var p=new Duelist(w);var v=new Duelist(w);
        // The high aisle keeps the trajectory out of neighboring templates and their underground fixtures.
        var base=t.absolutePos(new BlockPos(2,0,2)).atY(w.getMaxBuildHeight()-32);
        w.getChunk(base.south(16));
        p.moveTo(base,0,0);v.moveTo(base.south(8),180,0);
        w.addNewPlayer(p);w.addNewPlayer(v);
        try{
            FourfoldArmor.Form.HELM.cast(p);
            var helm=w.getEntitiesOfClass(Rift.class,p.getBoundingBox().inflate(3),r->r.owner()==p&&r.kind==Rift.Kind.HELM).get(0);
            t.assertTrue(Rift.canHit(p,v),"test combatant not attackable");
            t.assertTrue(w.getEntitiesOfClass(LivingEntity.class,v.getBoundingBox()).contains(v),"test combatant not tracked");
            t.assertTrue(v.getBoundingBox().inflate(.59).clip(helm.from,helm.to).isPresent(),
                    "blocked flight "+helm.from+" -> "+helm.to+" vs "+v.position());
            for(int i=0;i<20;i++){
                w.tickNonPassenger(helm);
                t.assertTrue(!helm.isRemoved()&&helm.tickCount==i+1,"flight stopped "+helm.tickCount+" "+helm.position());
                if(i==9)t.assertTrue(v.getHealth()==189,"outbound flight "+helm.from+" -> "+helm.position()+" vs "+v.position()+" hp "+v.getHealth());
            }
            t.assertTrue(v.getHealth()==178&&QiManager.getQi(v)==68,"helmet must hit on each leg of the trip "+v.getHealth()+" "+QiManager.getQi(v));
            t.assertTrue(helm.position().distanceTo(p.getEyePosition())<.01,"helmet missed owner");
            FourfoldArmor.Form.BOOT.cast(p);
            var shoe=w.getEntitiesOfClass(Rift.class,v.getBoundingBox().inflate(3),r->r.owner()==p&&r.kind==Rift.Kind.BOOT).get(0);
            for(int i=0;i<18;i++)w.tickNonPassenger(shoe);
            t.assertTrue(v.getHealth()==178,"stomp before warning ended");
            w.tickNonPassenger(shoe);t.assertTrue(v.getHealth()==154&&QiManager.getQi(v)==38,"stomp");
            QiManager.setMaxQi(v,250,true);
            for(int i=0;i<4;i++){
                var piece=Rift.show(p,Rift.Kind.values()[Rift.Kind.NORTH.ordinal()+i],p.getEyePosition(),v.position(),42);
                for(int f=0;f<=42;f++)w.tickNonPassenger(piece);
                t.assertTrue(v.getHealth()==154-7*(i+1),"split piece "+i);
            }
        }finally{for(var user:List.of(p,v))w.removePlayerImmediately(user,Entity.RemovalReason.DISCARDED);}
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void lightningHit(GameTestHelper t){
        var w=t.getLevel();var p=new Duelist(w);var safe=new Duelist(w);
        var base=t.absolutePos(new BlockPos(2,0,2)).atY(w.getMaxBuildHeight()-42);
        p.moveTo(base,0,0);safe.moveTo(base.east(3),0,0);
        w.addNewPlayer(p);w.addNewPlayer(safe);
        var m=SENTINEL.get().create(w);m.moveTo(base.south(5),0,0);w.addFreshEntity(m);
        try{
            var hit=Rift.show(m,Rift.Kind.BOLT,p.position(),p.position().add(0,8,0),25);
            for(int i=0;i<17;i++)w.tickNonPassenger(hit);
            t.assertTrue(p.getHealth()==200&&QiManager.getQi(p)==100,"damage before bolt");
            w.tickNonPassenger(hit);
            t.assertTrue(p.getHealth()==187&&QiManager.getQi(p)==77&&safe.getHealth()==200,"wrong lightning damage or radius");
            for(int i=0;i<6;i++)w.tickNonPassenger(hit);
            t.assertTrue(p.getHealth()==187&&QiManager.getQi(p)==77,"repeat lightning");
            var cancelled=Rift.show(m,Rift.Kind.BOLT,safe.position(),safe.position().add(0,8,0),25);
            m.collapse();w.tickNonPassenger(cancelled);
            t.assertTrue(cancelled.isRemoved()&&safe.getHealth()==200,"collapse did not cancel pending lightning");
        }finally{
            m.discard();w.removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);
            w.removePlayerImmediately(safe,Entity.RemovalReason.DISCARDED);
        }
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="stormCycle",timeoutTicks=380)
    public static void stormCycle(GameTestHelper t){
        var w=t.getLevel();var p=new Duelist(w);var base=t.absolutePos(new BlockPos(2,0,2)).atY(w.getMaxBuildHeight()-32);
        p.moveTo(base.south(3),180,0);w.addNewPlayer(p);QiManager.setMaxQi(p,4000,true);
        var m=SENTINEL.get().create(w);m.moveTo(base,0,0);m.setNoGravity(true);
        w.addFreshEntity(m);m.assemble(true);
        var moves=EnumSet.noneOf(Warform.Move.class);
        var paths=EnumSet.noneOf(Rift.Kind.class);
        for(int tick=2;tick<330;tick+=3)t.runAfterDelay(tick,()->{
            moves.add(m.move());
            for(var r:w.getEntitiesOfClass(Rift.class,m.getBoundingBox().inflate(32),r->r.owner()==m))paths.add(r.kind);
            p.setHealth(200);p.setDeltaMovement(0,0,0);
        });
        t.runAfterDelay(332,()->{
            try{
                t.assertTrue(m.storm()&&moves.containsAll(EnumSet.of(Warform.Move.TEMPEST,Warform.Move.BOLTS,
                        Warform.Move.DASH,Warform.Move.CROSS)),"assembled pattern "+moves);
                t.assertTrue(paths.containsAll(EnumSet.of(Rift.Kind.BOLT,Rift.Kind.TRAIL_BOLT,Rift.Kind.WAKE)),"storm paths "+paths);
                var restored=SENTINEL.get().create(w);
                restored.load(m.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
                t.assertTrue(restored.storm(),"storm reset on reload");
            }finally{m.discard();w.removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);}
            t.succeed();
        });
    }
    @GameTest(template="spellcheck",batch="warCycle",timeoutTicks=695)
    public static void autonomousCycle(GameTestHelper t){
        var w=t.getLevel();var p=new Duelist(w);var base=t.absolutePos(new BlockPos(2,0,2)).atY(w.getMaxBuildHeight()-32);
        p.moveTo(base.south(3),180,0);w.addNewPlayer(p);
        QiManager.setMaxQi(p,4000,true);
        var m=SENTINEL.get().create(w);m.moveTo(base,0,0);m.setNoGravity(true);w.addFreshEntity(m);
        var moves=EnumSet.noneOf(Warform.Move.class);
        var melee=new HashSet<Integer>();
        var relay=new LinkedHashSet<Integer>();
        var parts=new Warform[4];
        boolean[] team=new boolean[3];
        for(int tick=3;tick<560;tick++)t.runAfterDelay(tick,()->{
            if(parts[0]==null){
                var all=w.getEntitiesOfClass(Warform.class,m.getBoundingBox().inflate(40),v->v.formation==m.formation);
                t.assertTrue(all.size()==4,"missing targets");
                for(var part:all)parts[part.part()]=part;
            }
            int busy=0,guarded=0,reflecting=0;
            for(var part:parts){
                var action=part.move();moves.add(action);
                if(part.guarded())guarded++;
                if(part.reflecting())reflecting++;
                if(action==Warform.Move.CLOSE)melee.add(part.part());
                if(action==Warform.Move.RELAY)relay.add(part.part());
                if(action!=Warform.Move.REST&&action!=Warform.Move.UNFOLD)busy++;
            }
            team[0]|=guarded==4;team[1]|=reflecting==4;team[2]|=guarded==4&&reflecting==4;
            t.assertTrue(busy<=1&&!moves.contains(Warform.Move.OVERLOAD),"split attack overlap or overload");
            p.setHealth(200);p.setDeltaMovement(0,0,0);
        });
        t.runAfterDelay(562,()->{
            t.assertTrue(moves.containsAll(EnumSet.of(Warform.Move.HELM,Warform.Move.BOOT,
                    Warform.Move.BELL,Warform.Move.SPIN))&&team[0]&&team[1]&&team[2],"missing cast "+moves);
            t.assertTrue(melee.size()==4&&List.copyOf(relay).equals(List.of(0,1,2,3)),"missing attacks "+melee+relay);
            for(int i:new int[]{2,0,3,1}){
                var part=parts[i];part.invulnerableTime=0;
                part.hurt(w.damageSources().magic(),300);
                t.assertTrue(part.fallen()&&!part.isPickable()&&part.bar.getProgress()==0,"part "+i+" still active");
            }
        });
        t.runAfterDelay(604,()->t.assertTrue(m.move()==Warform.Move.FUSE,"no fusion"));
        t.runAfterDelay(650,()->{
            try{
                t.assertTrue(m.storm()&&m.move()==Warform.Move.TEMPEST&&m.getHealth()==420&&QiManager.getQi(m)==140,"wrong storm entry");
                for(int i=1;i<4;i++)t.assertTrue(parts[i].isRemoved(),"fragment persisted");
            }finally{
                m.discard();w.removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);
            }
            t.succeed();
        });
    }
    private static net.minecraft.world.level.block.entity.ChestBlockEntity rewardBox(ServerLevel w,BlockPos center){
        for(var pos:BlockPos.betweenClosed(center.offset(-5,-4,-5),center.offset(5,3,5))){
            if(w.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity box
                    &&box.getPersistentData().contains("sevenstars:reward_origin")
                    &&box.getPersistentData().getLong("sevenstars:reward_origin")==center.asLong())return box;
        }
        return null;
    }
    @GameTest(template="spellcheck",batch="foundry",timeoutTicks=500)
    public static void foundrySummon(GameTestHelper t){
        var w=t.getLevel().getServer().getLevel(Disorder.DOMAIN);
        var g=(IslandGenerator)w.getChunkSource().getGenerator();
        var s=WildSite.survey(g.map().region(832,0).islands().get(0)).orElseThrow();
        var piece=new WildSite.Piece(new WildSite.Piece(s,false,true).createTag(StructurePieceSerializationContext.fromLevel(w)));
        t.assertTrue(piece.getBoundingBox().isInside(s.origin()),"piece NBT");
        // The seed used by the test server generates the foundry here without a manual paste.
        for(var cp:ChunkPos.rangeClosed(new ChunkPos(s.origin()),1).toList())w.getChunk(cp.x,cp.z);
        var p=player(w);p.moveTo(s.origin().above().south(4),0,0);
        w.addNewPlayer(p);
        try{
            t.assertTrue(w.getBlockState(s.origin()).is(ANVIL.get()),"seal lost");
            for(var feet:List.of(s.at(2,1,2),s.at(11,1,29),s.at(11,8,29),s.at(11,15,29))){
                var floor=feet.below();
                var original=w.getBlockState(floor);
                try{
                    w.setBlock(floor,Blocks.MOSS_BLOCK.defaultBlockState(),2);
                    t.assertTrue(!IslandLife.outdoorWalkerSpot(w,feet),"handwalker under foundry roof "+feet);
                }finally{w.setBlock(floor,original,2);}
            }
            t.assertTrue(ForgeSeal.summon(w,s.origin(),p),"blocked fight "+s.origin()+" "+w.getBlockState(s.origin().above()));
            t.assertTrue(!ForgeSeal.summon(w,s.origin(),p),"duplicate fight");
            var m=w.getEntitiesOfClass(Warform.class,ForgeSeal.bounds(s.origin())).get(0);
            m.hurt(w.damageSources().genericKill(),10000);
            t.assertTrue(rewardBox(w,s.origin())==null&&!p.getInventory().contains(new ItemStack(ARMOR.get())),"premature loot");
            m.assemble(false);
            m.hurt(w.damageSources().genericKill(),10000);
            var box=rewardBox(w,s.origin());
            t.assertTrue(box!=null&&box.countItem(ARMOR.get())==1&&p.getInventory().countItem(ARMOR.get())==0,"expected one armor in chest");
            t.assertTrue(box.hasAnyOf(Set.of(Items.IRON_INGOT,Items.GOLD_INGOT,Items.LAPIS_LAZULI,Items.REDSTONE))&&
                    box.hasAnyOf(Set.of(Items.EMERALD,Items.DIAMOND,Items.ANCIENT_DEBRIS,Items.ECHO_SHARD,Items.NETHERITE_INGOT)),"missing materials");
            t.assertTrue(w.isEmptyBlock(box.getBlockPos().above())&&w.isEmptyBlock(s.origin().above()),"blocked chest or altar");
        }finally{w.removePlayerImmediately(p,Entity.RemovalReason.DISCARDED);}
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="foundry",timeoutTicks=930)
    public static void trialEnd(GameTestHelper t){
        var w=t.getLevel().getServer().getLevel(Disorder.DOMAIN);
        var s=WildIslesCheck.build(w,true);var b=s.origin();
        var tile=(CinderMaze.Heart)w.getBlockEntity(b);
        if(tile.active())tile.hide();
        t.assertTrue(tile.open(),"blocked");
        var top=b.above(CinderMaze.RISE+FireGrid.HEIGHT);
        var p=player(w);var ally=player(w);var visitor=player(w);
        p.moveTo(top.above(),0,0);ally.moveTo(top.above().east(4),0,0);visitor.moveTo(top.below(4),0,0);
        w.addNewPlayer(p);w.addNewPlayer(ally);w.addNewPlayer(visitor);
        try{
            SkillManager.unlock(p,"witchfire");
            t.assertTrue(!SkillManager.getData(p).orElseThrow().isUnlocked("witchfire"),"skipped trial");
            tile.trial.start(p);
            for(int i=0;i<39;i++)tile.trial.tick();
            t.assertTrue(!w.getEntitiesOfClass(Rift.class,FlameTrial.arena(b)).isEmpty(),"first volley missing");
            var n=tile.saveWithoutMetadata();n.putInt("RoundTime",FlameTrial.FIRST-1);tile.load(n);tile.trial.tick();
            for(int i=0;i<28;i++)tile.trial.tick();
            t.assertTrue(w.getEntitiesOfClass(Rift.class,FlameTrial.arena(b)).stream().anyMatch(r->r.kind==Rift.Kind.GLASS),"spiral missing");
            n=tile.saveWithoutMetadata();n.putInt("RoundTime",FlameTrial.SECOND-1);tile.load(n);tile.trial.tick();
            var elite=w.getEntitiesOfClass(Warform.class,FlameTrial.arena(b),Warform::fire).get(0);
            t.assertTrue(tile.trial.owns(elite),"wrong elite");
            t.assertTrue(!elite.hurt(w.damageSources().magic(),500)&&!elite.hurt(w.damageSources().playerAttack(p),500)
                    &&elite.getHealth()==elite.getMaxHealth(),"direct damage bypassed the trial");
            // Run real AI and movement against the rim first, then each of the eight roof pillars.
            int interval=98;
            for(int pass=0;pass<=8;pass++){
                int index=pass-1;
                t.runAfterDelay(pass*interval+1,()->{
                    t.assertTrue(elite.trialCrashes()==Math.max(0,index),"wall or repeated contact scored "+elite.trialCrashes());
                    t.assertTrue(!elite.impactWard(),"post-impact protection failed to expire");
                    int r=index<4?5:13,sign=(index&1)==0?1:-1,z=(index&2)==0?r:-r;
                    BlockPos start=top.above().offset(0,0,index<0?16:z);
                    BlockPos bait=index<0?start.south(5):start.offset(sign*(r+3),0,0);
                    p.moveTo(bait,0,0);ally.moveTo(bait,0,0);
                    elite.moveTo(start,0,0);elite.setDeltaMovement(0,0,0);elite.setTarget(p);
                    elite.begin(Warform.Move.RAM);
                });
                if(pass<8)t.runAfterDelay(pass*interval+41,()->{
                    int count=index+1;
                    t.assertTrue(tile.active()&&elite.trialCrashes()==count&&elite.getHealth()==elite.getMaxHealth()*(8-count)/8,
                            "expected "+count+" impacts, got "+elite.trialCrashes()+" at "+elite.position()+" roof "+top+
                            " target "+p.position()+" move "+elite.move()+"/"+elite.frame()+" alive "+elite.isAlive());
                    if(count>0){
                        int r=index<4?5:13,x=(index&1)==0?r:-r,z=(index&2)==0?r:-r;
                        for(int y=1;y<=4;y++)t.assertTrue(w.isEmptyBlock(top.offset(x,y,z)),"pillar remained");
                        t.assertTrue(FlameTrial.breakPillar(w,b,new net.minecraft.world.phys.AABB(top.offset(x,1,z)))==null,"pillar counted twice");
                        t.assertTrue(elite.impactWard()&&!elite.collapse()&&QiManager.drainQi(elite,100)==0,"impact ward");
                        t.assertTrue(!w.getEntitiesOfClass(Rift.class,FlameTrial.arena(b),rft->
                                rft.owner()==elite&&rft.kind.barrage()).isEmpty(),"missing impact volley");
                    }
                    if(count==3){
                        elite.heal(100);
                        t.assertTrue(elite.getHealth()==elite.getMaxHealth()*5/8,"healing changed trial progress");
                        var restored=FLAME.get().create(w);
                        restored.load(elite.saveWithoutId(new CompoundTag()));
                        t.assertTrue(restored.trialCrashes()==3&&restored.impactWard()&&restored.getHealth()==elite.getHealth(),"pillar count after reload");
                    }
                });
            }
            t.runAfterDelay(8*interval+42,()->{
                try{
                    t.assertTrue(elite.trialCrashes()==8&&elite.isDeadOrDying(),"eighth impact did not kill");
                    t.assertTrue(!tile.active()&&w.isEmptyBlock(top),"roof remained");
                    var box=rewardBox(w,b);
                    t.assertTrue(box!=null&&!box.isEmpty(),"missing chest by ground sigil");
                    t.assertTrue(Witchfire.completed(p)&&Witchfire.completed(ally)&&!Witchfire.completed(visitor),"wrong team reward");
                    t.assertTrue(SkillManager.getData(p).orElseThrow().isUnlocked("witchfire"),"spell locked");
                    for(var user:List.of(p,ally,visitor))t.assertTrue(user.blockPosition().closerThan(b,4),"stranded player");
                    Witchfire.ART.cast(p);Witchfire.interrupt(p);
                    t.assertTrue(!Witchfire.busy(p)&&p.hasEffect(ModEffects.FRAGILE.get()),"backlash");
                    t.succeed();
                }finally{for(var user:List.of(p,ally,visitor))w.removePlayerImmediately(user,Entity.RemovalReason.DISCARDED);}
            });
        }catch(RuntimeException ex){
            for(var user:List.of(p,ally,visitor))w.removePlayerImmediately(user,Entity.RemovalReason.DISCARDED);
            throw ex;
        }
    }
}
