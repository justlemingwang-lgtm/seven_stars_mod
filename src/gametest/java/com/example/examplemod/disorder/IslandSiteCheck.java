package com.example.examplemod.disorder;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public final class IslandSiteCheck {
    @GameTest(template="spellcheck",batch="islandSites")
    public static void surveyBothBanks(GameTestHelper t){
        var rotations=EnumSet.noneOf(Rotation.class);
        int villages=0;
        for(int n=0;n<64;n++){
            var a=new Archipelago(n*17389L);
            for(int k=0;k<2;k++){
                var main=a.region(k*832,832).islands().get(0);
                var survey=IslandSite.survey(main);
                if(survey.isEmpty()&&k==0)continue;
                var s=survey.orElseThrow();
                if(s.village())villages++;
                rotations.add(s.rotation());
                var cp=s.start();
                t.assertTrue(cp.x%3==0&&cp.z%3==0,"start off placement grid");
                t.assertTrue(a.region(cp.getMiddleBlockX(),cp.getMiddleBlockZ()).islands().get(0)==main,"wrong parent");
                var box=s.bounds();
                t.assertTrue(Math.max(cp.x-(box.minX()>>4),(box.maxX()>>4)-cp.x)<=8
                        &&Math.max(cp.z-(box.minZ()>>4),(box.maxZ()>>4)-cp.z)<=8,"outside structure reference radius");
                for(int x=-36;x<=36;x+=3)for(int z=-15;z<=18;z+=3){
                    var p=s.at(x,0,z);
                    var c=main.sample(p.getX(),p.getZ());
                    t.assertTrue(c!=null,"structure over void");
                    t.assertTrue(s.village()?c.top()>p.getY()-HangingVillage.street(x)+4:c.bottom()<p.getY()-8,"thin roof or floor");
                }
            }
        }
        t.assertTrue(rotations.size()==4&&villages>=58,"coverage "+rotations+" "+villages);
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="islandSites",timeoutTicks=600)
    public static void occupiedSites(GameTestHelper t){
        var world=t.getLevel().getServer().getLevel(Disorder.DOMAIN);
        var generator=(IslandGenerator)world.getChunkSource().getGenerator();
        var sample=new int[][]{{832,832},{0,832}};
        for(int[] center:sample){
            var island=generator.map().region(center[0],center[1]).islands().get(0);
            var s=IslandSite.survey(island).orElseThrow();
            var ctx=StructurePieceSerializationContext.fromLevel(world);
            var piece=new IslandSite.Piece(new IslandSite.Piece(s).createTag(ctx));
            Set<ChunkPos> chunks=new HashSet<>();
            if(s.village()){
                for(int x=-34;x<=34;x++){
                    for(int z=13;z<=18;z++)chunks.add(new ChunkPos(s.at(x,0,z)));
                }
                for(int z=4;z<=13;z++)chunks.add(new ChunkPos(s.at(0,0,z)));
            }else{
                for(int x:new int[]{-33,33,0,22,-30,-29,36,37})chunks.add(new ChunkPos(s.at(x,0,16)));
                chunks.add(new ChunkPos(s.at(-20,0,-9)));
                chunks.add(new ChunkPos(s.at(27,-5,12)));
            }
            // Use natural starts where enabled. Replaying a piece over itself duplicates inhabitants
            // and tears down village workstations while the original POI updates are still queued.
            for(var cp:chunks){
                if(world.structureManager().shouldGenerateStructures()){
                    world.getChunk(cp.x,cp.z);
                    continue;
                }
                var clip=new BoundingBox(cp.getMinBlockX(),-64,cp.getMinBlockZ(),cp.getMaxBlockX(),319,cp.getMaxBlockZ());
                piece.postProcess(world,world.structureManager(),generator,world.random,clip,cp,s.origin());
            }
            if(s.village())checkTown(t,world,s,island);
            else{
                for(int x:new int[]{-33,33}){
                    t.assertTrue(world.getBlockState(s.at(x,15,16)).is(Blocks.SPRUCE_PLANKS),"moved tower");
                    t.assertTrue(world.getBlockState(s.at(x,0,16)).is(Blocks.SPRUCE_PLANKS),"moved foundation");
                    for(int h=1;h<=15;h++){
                        var pos=s.at(x+3,h,16);
                        var ladder=world.getBlockState(pos);
                        t.assertTrue(ladder.is(Blocks.LADDER)&&ladder.canSurvive(world,pos),"unsupported tower ladder "+pos);
                    }
                }
                t.assertTrue(world.getBlockState(s.at(-20,12,-9)).is(Blocks.DARK_PRISMARINE),"buried roof");
                t.assertTrue(world.getBlockState(s.at(27,-5,12)).is(IslandGoods.RACK.get()),"lost wardrobe");
                t.assertTrue(world.isEmptyBlock(s.at(22,-2,12))||world.getBlockState(s.at(22,-2,12)).is(Blocks.STONE_BRICK_STAIRS),"stair obstruction");
            }
        }
        t.succeed();
    }

    private static void checkTown(GameTestHelper t,ServerLevel w,IslandSite.Site site,Archipelago.Island island){
        var center=site.at(31,0,16);
        int top=island.sample(center.getX(),center.getZ()).top();
        for(int h=center.getY()-HangingVillage.street(31)-4;h<=top;h++){
            var rung=center.atY(h);
            var state=w.getBlockState(rung);
            t.assertTrue(state.is(Blocks.LADDER)&&state.canSurvive(w,rung),"broken shaft "+rung+" "+state+" in "+site);
        }
        for(int x=-33;x<=33;x++){
            var p=site.at(x,HangingVillage.street(x)+5,17);
            t.assertTrue(w.getBlockState(p).is(Blocks.BIRCH_PLANKS),"missing board "+p);
            t.assertTrue(w.isEmptyBlock(p.above(2))&&w.isEmptyBlock(p.above(3)),"low clearance "+p);
        }
        for(int z=9;z<=16;z++){
            var floor=site.at(0,5,z);
            t.assertTrue(w.getBlockState(floor).isFaceSturdy(w,floor,net.minecraft.core.Direction.UP)
                    &&w.isEmptyBlock(floor.above())&&w.isEmptyBlock(floor.above(2)),"broken bell approach "+floor);
        }
        var bell=site.at(0,3,8);
        t.assertTrue(w.getBlockState(bell).is(Blocks.BELL)&&w.getBlockState(bell).canSurvive(w,bell),"missing bell");
        for(int i:HangingVillage.MARKETS){
            var npc=InvertedMerchant.TYPE.get().create(w);
            npc.setMarket(site.at(i,HangingVillage.street(i),13),site.rotation().rotate(net.minecraft.core.Direction.EAST),0);
            t.assertTrue(npc.isNoGravity()&&!npc.getOffers().isEmpty(),"resident trade");
            t.assertTrue(w.noCollision(npc,npc.getBoundingBox()),"resident in ceiling "+npc.getBoundingBox());
            var initial=npc.position();
            for(int tick=0;tick<38;tick++)npc.aiStep();
            t.assertTrue(npc.position().distanceTo(initial)>.3,"blocked market patrol "+initial);
        }
    }

    @GameTest(template="spellcheck",batch="islandSites")
    public static void salvage(GameTestHelper t){
        var level=t.getLevel();
        var p=t.absolutePos(new BlockPos(3,2,3));
        level.setBlockAndUpdate(p,IslandGoods.RACK.get().defaultBlockState());
        var player=FoundryCheck.player(level);
        player.moveTo(p.south(2),0,0);
        var old=player.getMainHandItem();
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        var prior=player.getItemBySlot(EquipmentSlot.CHEST);
        var armor=new ItemStack(Items.DIAMOND_CHESTPLATE);armor.setDamageValue(37);
        player.setItemSlot(EquipmentSlot.CHEST,armor);
        var rack=level.getBlockState(p);
        var hit=new BlockHitResult(Vec3.atCenterOf(p),net.minecraft.core.Direction.SOUTH,p,false);
        rack.use(level,player,InteractionHand.MAIN_HAND,hit);
        t.assertTrue(player.containerMenu instanceof WardrobeMenu,"rack did not open");
        var menu=(WardrobeMenu)player.containerMenu;
        t.assertTrue(menu.slots.size()==80&&menu.clickMenuButton(player,0),"first row");
        t.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),"rack did not take armor");
        var data=(IslandGoods.Gear)level.getBlockEntity(p);
        var legacy=data.saveWithoutMetadata();
        for(int i=1;i<10;i++){
            var added=new ItemStack(Items.IRON_CHESTPLATE);added.setDamageValue(i);
            added.enchant(net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION,3);
            player.setItemSlot(EquipmentSlot.CHEST,added);
            t.assertTrue(menu.clickMenuButton(player,i),"row "+i);
        }
        var all=data.saveWithoutMetadata();
        data.load(legacy);
        t.assertTrue(data.armor.getItem(38).isEmpty()&&data.armor.getItem(2).getDamageValue()==37,"four-slot legacy rack");
        data.load(all);
        t.assertTrue(!menu.clickMenuButton(player,10)&&!menu.clickMenuButton(player,-1),"invalid row accepted");
        t.assertTrue(menu.clickMenuButton(player,9)&&player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()==9
                &&player.getItemBySlot(EquipmentSlot.CHEST).isEnchanted(),"last set lost tags");
        var cursed=new ItemStack(Items.IRON_BOOTS);
        cursed.enchant(net.minecraft.world.item.enchantment.Enchantments.BINDING_CURSE,1);
        player.setItemSlot(EquipmentSlot.FEET,cursed);
        t.assertTrue(!menu.clickMenuButton(player,0)&&data.armor.getItem(2).getDamageValue()==37,"partial swap on binding");
        player.setItemSlot(EquipmentSlot.FEET,ItemStack.EMPTY);
        t.assertTrue(menu.clickMenuButton(player,0)&&data.armor.getItem(2).getDamageValue()==9,"old armor not stowed");
        t.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).getDamageValue()==37,"lost durability");
        player.closeContainer();
        data.armor.clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND,old);
        player.setItemSlot(EquipmentSlot.CHEST,prior);
        level.setBlockAndUpdate(p,IslandGoods.HOPPER.get().defaultBlockState());
        level.setBlockAndUpdate(p.below(),Blocks.BARREL.defaultBlockState());
        level.setBlockAndUpdate(p.above(),Blocks.BARREL.defaultBlockState());
        var from=(BarrelBlockEntity)level.getBlockEntity(p.below());
        var to=(BarrelBlockEntity)level.getBlockEntity(p.above());
        from.setItem(0,new ItemStack(Items.APPLE,3));
        level.setBlockAndUpdate(p.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        t.runAfterDelay(12,()->{
            t.assertTrue(to.isEmpty(),"redstone lock ignored");
            level.removeBlock(p.east(),false);
        });
        t.runAfterDelay(30,()->{
            t.assertTrue(!to.isEmpty()&&from.getItem(0).getCount()+to.getItem(0).getCount()==3,"reverse transfer lost or duplicated cargo");
            t.succeed();
        });
    }
}
