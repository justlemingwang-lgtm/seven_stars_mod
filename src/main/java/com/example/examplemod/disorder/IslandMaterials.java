package com.example.examplemod.disorder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.registries.*;

import java.util.*;
import java.util.function.Supplier;

/** Wood and metals of the tilted islands. */
public final class IslandMaterials {
    public static RegistryObject<Block> LOG,STRIPPED,LEAVES,SAPLING,PLANKS,ORE,DEEP,DEBRIS;
    public static RegistryObject<Block> DRIFT_LOG,DRIFT_STRIPPED,DRIFT_LEAVES,DRIFT_SAPLING,DRIFT_PLANKS;
    public static RegistryObject<Item> INGOT;
    private static RegistryObject<Block> block(DeferredRegister<Block> blocks,DeferredRegister<Item> items,
                                               String id,Supplier<Block> factory){
        var entry=blocks.register(id,factory);
        items.register(id,()->new BlockItem(entry.get(),id.equals("disorder_debris")?new Item.Properties().fireResistant():new Item.Properties()));
        return entry;
    }
    private static RotatedPillarBlock log(RegistryObject<Block> stripped){
        return new RotatedPillarBlock(Block.Properties.copy(Blocks.OAK_LOG)){
            @Override public BlockState getToolModifiedState(BlockState state,UseOnContext context,ToolAction action,boolean simulate){
                if(action==ToolActions.AXE_STRIP&&context.getItemInHand().canPerformAction(action))
                    return stripped.get().defaultBlockState().setValue(AXIS,state.getValue(AXIS));
                return super.getToolModifiedState(state,context,action,simulate);
            }
        };
    }
    static void register(DeferredRegister<Block> blocks,DeferredRegister<Item> items){
        STRIPPED=block(blocks,items,"stripped_disorder_log",()->new RotatedPillarBlock(Block.Properties.copy(Blocks.STRIPPED_OAK_LOG)));
        LOG=block(blocks,items,"disorder_log",()->log(STRIPPED));
        PLANKS=block(blocks,items,"disorder_planks",()->new Block(Block.Properties.copy(Blocks.OAK_PLANKS)));
        SAPLING=block(blocks,items,"disorder_sapling",()->new PatchSapling(false));
        LEAVES=block(blocks,items,"disorder_leaves",()->new LeavesBlock(Block.Properties.copy(Blocks.OAK_LEAVES)));
        DRIFT_STRIPPED=block(blocks,items,"stripped_driftwood_log",()->new RotatedPillarBlock(Block.Properties.copy(Blocks.STRIPPED_OAK_LOG)));
        DRIFT_LOG=block(blocks,items,"driftwood_log",()->log(DRIFT_STRIPPED));
        DRIFT_PLANKS=block(blocks,items,"driftwood_planks",()->new Block(Block.Properties.copy(Blocks.OAK_PLANKS)));
        DRIFT_LEAVES=block(blocks,items,"driftwood_leaves",()->new LeavesBlock(Block.Properties.copy(Blocks.OAK_LEAVES)));
        DRIFT_SAPLING=blocks.register("driftwood_sapling",()->new PatchSapling(true));
        items.register("driftwood_sapling",()->new PlaceOnWaterBlockItem(DRIFT_SAPLING.get(),new Item.Properties()));
        ORE=block(blocks,items,"mithril_ore",()->new Block(Block.Properties.copy(Blocks.DIAMOND_ORE).requiresCorrectToolForDrops()));
        DEEP=block(blocks,items,"deepslate_mithril_ore",()->new Block(Block.Properties.copy(Blocks.DEEPSLATE_DIAMOND_ORE).requiresCorrectToolForDrops()));
        DEBRIS=block(blocks,items,"disorder_debris",()->new Block(Block.Properties.copy(Blocks.ANCIENT_DEBRIS).requiresCorrectToolForDrops()));
        block(blocks,items,"raw_mithril_block",()->new Block(Block.Properties.copy(Blocks.RAW_IRON_BLOCK).requiresCorrectToolForDrops()));
        block(blocks,items,"mithril_block",()->new Block(Block.Properties.copy(Blocks.IRON_BLOCK).requiresCorrectToolForDrops()));
        items.register("disorder_scrap",()->new Item(new Item.Properties().fireResistant()));
        INGOT=items.register("mithril_ingot",()->new Item(new Item.Properties()));
        items.register("raw_mithril",()->new Item(new Item.Properties()));
        items.register("mithril_nugget",()->new Item(new Item.Properties()));
        var tier=Mithril.METAL;
        for(var slot:ArmorItem.Type.values())
            items.register("mithril_"+slot.getName(),()->new ArmorItem(tier,slot,new Item.Properties()));
        items.register("mithril_sword",()->new SwordItem(tier,3,-2.4f,new Item.Properties()));
        items.register("mithril_pickaxe",()->new PickaxeItem(tier,1,-2.8f,new Item.Properties()));
        items.register("mithril_axe",()->new AxeItem(tier,5.5f,-3.05f,new Item.Properties()));
        items.register("mithril_shovel",()->new ShovelItem(tier,1.5f,-3,new Item.Properties()));
        items.register("mithril_hoe",()->new HoeItem(tier,-2,-.5f,new Item.Properties()));
    }
    public enum Mithril implements Tier,ArmorMaterial {
        METAL;
        @Override public int getUses(){return 1152;}
        @Override public float getSpeed(){return 7.5f;}
        @Override public float getAttackDamageBonus(){return 2.5f;}
        @Override public int getLevel(){return 2;}
        @Override public int getEnchantmentValue(){return 14;}
        @Override public Ingredient getRepairIngredient(){return Ingredient.of(INGOT.get());}
        @Override public String getName(){return "sevenstars:mithril";}
        @Override public SoundEvent getEquipSound(){return SoundEvents.ARMOR_EQUIP_IRON;}
        @Override public float getToughness(){return 1.5f;}
        @Override public float getKnockbackResistance(){return 0;}
        @Override public int getDefenseForType(ArmorItem.Type type){
            return switch(type){case HELMET->3;case CHESTPLATE->7;case LEGGINGS->6;case BOOTS->2;};
        }
        @Override public int getDurabilityForType(ArmorItem.Type type){
            return 28*switch(type){case HELMET->11;case CHESTPLATE->16;case LEGGINGS->15;case BOOTS->13;};
        }
    }

    /** Choose one irregular pocket within each selected 8-cube. Both noise filling and
     * base-column queries call this function, independent of chunk generation order. */
    static Block deposit(Archipelago.Column c,int x,int y,int z,Block stone){
        int depth=c.top()-y,under=y-c.bottom();
        if(depth<5||under<5||c.edge()>.83)return stone;
        long salt=c.island().salt^(0x9E3779B97F4A7C15L*(y>>3));
        long h=Archipelago.hash(salt,x>>3,z>>3);
        if((h&7)>2)return stone;
        int dx=(x&7)-2-(int)(h>>>3&3),dy=(y&7)-2-(int)(h>>>6&3),dz=(z&7)-2-(int)(h>>>9&3);
        int r=dx*dx+dy*dy+dz*dz;
        if((h&7)==0){
            if(depth>=9&&under>=7&&c.edge()<.7&&(r==0||r==1&&dx==1&&(h&4096)!=0))return DEBRIS.get();
        }else if(r==0||r<=2&&(Archipelago.hash(h+y,x,z)&7)<(r==1?6:1)){
            return stone==Blocks.DEEPSLATE||stone==Blocks.BLACKSTONE||stone==Blocks.BASALT?DEEP.get():ORE.get();
        }
        return stone;
    }

    private static Map<BlockPos,BlockState> tree(BlockPos root,long seed){
        var blocks=new LinkedHashMap<BlockPos,BlockState>();
        int height=6+(int)(seed>>>8&3);
        Direction facing=Direction.from2DDataValue((int)(seed&3));
        for(int i=0;i<height;i++)blocks.put(root.above(i),LOG.get().defaultBlockState());
        for(int side:new int[]{0,1,-1}){
            var dir=side==1?facing:facing.getOpposite();
            BlockPos hub=root.above(height-1-(side==0?0:side==1?2:3));
            if(side!=0){
                for(int i=1;i<=2;i++)blocks.put(hub.relative(dir,i),LOG.get().defaultBlockState()
                        .setValue(RotatedPillarBlock.AXIS,dir.getAxis()));
                hub=hub.relative(dir,2).above();
                blocks.put(hub,LOG.get().defaultBlockState());
            }
            int radius=side==0?3:2;
            for(int i=-radius;i<=radius;i++)for(int k=-radius;k<=radius;k++)for(int j=-1;j<=2;j++){
                if(i*i+k*k+j*j*2>radius*radius+(Archipelago.hash(seed+j,i,k)&1))continue;
                var target=hub.offset(i,j,k);
                int dist=Math.abs(i)+Math.abs(j)+Math.abs(k);
                if(dist>0)blocks.putIfAbsent(target,LEAVES.get().defaultBlockState().setValue(LeavesBlock.DISTANCE,Math.min(6,dist)));
            }
        }
        return blocks;
    }
    static void growWild(ChunkAccess chunk,int x,int y,int z,long seed){
        var cp=chunk.getPos();
        tree(new BlockPos(x,y,z),seed).forEach((pos,state)->{
            if((pos.getX()>>4)!=cp.x||(pos.getZ()>>4)!=cp.z||chunk.isOutsideBuildHeight(pos))return;
            var old=chunk.getBlockState(pos);
            if(old.isAir()||old.canBeReplaced()||old.getBlock() instanceof LeavesBlock)
                chunk.setBlockState(pos,state,false);
        });
    }
    private static final class PatchSapling extends BushBlock implements BonemealableBlock {
        private final boolean floating;
        PatchSapling(boolean floating){super(Properties.copy(Blocks.OAK_SAPLING).randomTicks());this.floating=floating;}
        @Override public boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
            if(!floating)return super.canSurvive(state,level,pos);
            var support=level.getBlockState(pos.below());
            return support.is(Blocks.WATER)&&support.getFluidState().isSource()&&level.getFluidState(pos).isEmpty();
        }
        @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state,boolean client){
            return canSurvive(state,level,pos);
        }
        @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state){return random.nextFloat()<.55;}
        @Override public void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
            if(level.getMaxLocalRawBrightness(pos.above())>=9&&random.nextInt(7)==0)performBonemeal(level,random,pos,state);
        }
        @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){
            if(!level.isAreaLoaded(pos,4)||!canSurvive(state,level,pos))return;
            var shape=floating?FloatingGrove.shape(pos,random.nextLong()):tree(pos,random.nextLong());
            for(var p:shape.keySet()){
                if(p.equals(pos))continue;
                if(level.isOutsideBuildHeight(p)||level.getBlockEntity(p)!=null)return;
                var old=level.getBlockState(p);
                if(!old.isAir()&&!old.is(net.minecraft.tags.BlockTags.REPLACEABLE_BY_TREES)
                        &&!(floating&&old.is(Blocks.LILY_PAD)))return;
            }
            shape.forEach((p,b)->level.setBlock(p,b,Block.UPDATE_ALL));
        }
    }
}
