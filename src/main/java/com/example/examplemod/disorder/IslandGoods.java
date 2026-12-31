package com.example.examplemod.disorder;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** Two salvageable pieces of equipment. Only the rack stores items. */
public final class IslandGoods extends BaseEntityBlock {
    static RegistryObject<Block> RACK,HOPPER;
    private static final DeferredRegister<BlockEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,"sevenstars");
    private static RegistryObject<BlockEntityType<Gear>> gear;
    static void register(IEventBus bus,DeferredRegister<Block> blocks,DeferredRegister<Item> items){
        RACK=blocks.register("field_wardrobe",()->new IslandGoods(true));
        HOPPER=blocks.register("reverse_hopper",()->new IslandGoods(false));
        items.register("field_wardrobe",()->new BlockItem(RACK.get(),new Item.Properties()));
        items.register("reverse_hopper",()->new BlockItem(HOPPER.get(),new Item.Properties()));
        gear=TILES.register("island_gear",()->BlockEntityType.Builder.of(Gear::new,RACK.get(),HOPPER.get()).build(null));
        TILES.register(bus);
    }
    private final boolean rack;
    private IslandGoods(boolean rack){
        super(Properties.copy(rack?Blocks.BARREL:Blocks.IRON_BLOCK).noOcclusion());this.rack=rack;
    }
    @Override public RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos p,BlockState state){return new Gear(p,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){
        return rack||level.isClientSide?null:createTickerHelper(type,gear.get(),Gear::tick);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
        if(!rack || !player.getItemInHand(hand).isEmpty() || hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(!level.isClientSide&&level.getBlockEntity(p) instanceof Gear data&&!player.isSpectator()){
            for(EquipmentSlot slot:EquipmentSlot.values()){
                if(slot.getType()!=EquipmentSlot.Type.ARMOR)continue;
                ItemStack worn=player.getItemBySlot(slot);
                if(EnchantmentHelper.hasBindingCurse(worn)&&!player.isCreative())continue;
                var stored=data.armor.get(slot.getIndex());
                if(!stored.isEmpty()&&!stored.canEquip(slot,player))continue;
                data.armor.set(slot.getIndex(),worn);
                player.setItemSlot(slot,stored);
            }
            data.setChanged();
            level.playSound(null,p,net.minecraft.sounds.SoundEvents.ARMOR_EQUIP_IRON,net.minecraft.sounds.SoundSource.BLOCKS,1,1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void onRemove(BlockState state,Level level,BlockPos p,BlockState next,boolean moving){
        if(!next.is(this)&&!level.isClientSide&&level.getBlockEntity(p) instanceof Gear g)
            Containers.dropContents(level,p,g.armor);
        super.onRemove(state,level,p,next,moving);
    }
    static final class Gear extends BlockEntity {
        final NonNullList<ItemStack> armor=NonNullList.withSize(4,ItemStack.EMPTY);
        Gear(BlockPos p,BlockState state){super(gear.get(),p,state);}
        @Override protected void saveAdditional(CompoundTag tag){super.saveAdditional(tag);ContainerHelper.saveAllItems(tag,armor);}
        @Override public void load(CompoundTag tag){super.load(tag);armor.clear();ContainerHelper.loadAllItems(tag,armor);}
        static void tick(Level world,BlockPos p,BlockState state,Gear g){
            if((world.getGameTime()&7)!=0||world.hasNeighborSignal(p))return;
            var from=HopperBlockEntity.getContainerAt(world,p.below());
            var to=HopperBlockEntity.getContainerAt(world,p.above());
            if(from==null||to==null||from==to)return;
            var sided=from instanceof WorldlyContainer container?container:null;
            int[] slots=sided==null?null:sided.getSlotsForFace(Direction.UP);
            for(int i=0;i<(slots==null?from.getContainerSize():slots.length);i++){
                int slot=slots==null?i:slots[i];
                var in=from.getItem(slot);
                if(in.isEmpty()||!from.canTakeItem(to,slot,in)||sided!=null&&!sided.canTakeItemThroughFace(slot,in,Direction.UP))continue;
                var one=from.removeItem(slot,1);
                if(one.isEmpty())continue;
                var remainder=HopperBlockEntity.addItem(from,to,one,Direction.DOWN);
                if(remainder.isEmpty()){from.setChanged();to.setChanged();return;}
                var current=from.getItem(slot);
                if(current.isEmpty())from.setItem(slot,remainder);
                else {current.grow(remainder.getCount());from.setItem(slot,current);}
            }
        }
    }
}
