package com.example.examplemod.disorder;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

/** The rack and the equipped slots are shared with the normal inventory synchronization. */
public final class WardrobeMenu extends AbstractContainerMenu {
    private static final DeferredRegister<MenuType<?>> MENUS=DeferredRegister.create(ForgeRegistries.MENU_TYPES,"sevenstars");
    public static final RegistryObject<MenuType<WardrobeMenu>> TYPE=MENUS.register("field_wardrobe",
            ()->new MenuType<>((id,inv)->new WardrobeMenu(id,inv,null),FeatureFlags.VANILLA_SET));
    static void register(IEventBus bus){MENUS.register(bus);}
    public static final int SETS=10,CAPACITY=4*SETS,PACK=CAPACITY+4;
    private static final EquipmentSlot[] ORDER={EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET};
    private static final ResourceLocation[] ICONS={InventoryMenu.EMPTY_ARMOR_SLOT_HELMET,InventoryMenu.EMPTY_ARMOR_SLOT_CHESTPLATE,
            InventoryMenu.EMPTY_ARMOR_SLOT_LEGGINGS,InventoryMenu.EMPTY_ARMOR_SLOT_BOOTS};
    private final IslandGoods.Gear block;
    private final Container rack;
    private final Player wearer;

    public static int x(int row){return 9+(row/5)*124;}
    public static int y(int row){return 21+(row%5)*20;}
    WardrobeMenu(int id,Inventory inv,IslandGoods.Gear block){
        super(TYPE.get(),id);
        this.block=block;wearer=inv.player;
        rack=block==null?new SimpleContainer(CAPACITY):block.armor;
        for(int set=0;set<SETS;set++)for(int i=0;i<4;i++)
            piece(rack,set*4+ORDER[i].getIndex(),x(set)+19+18*i,y(set),i,false);
        for(int i=0;i<4;i++)piece(inv,36+ORDER[i].getIndex(),19,138+18*i,i,true);
        for(int r=0;r<3;r++)for(int c=0;c<9;c++)addSlot(new Slot(inv,9+r*9+c,60+c*18,138+r*18));
        for(int c=0;c<9;c++)addSlot(new Slot(inv,c,60+c*18,196));
    }
    private void piece(Container container,int index,int x,int y,int i,boolean equipped){
        var slot=ORDER[i];
        addSlot(new Slot(container,index,x,y){
            @Override public int getMaxStackSize(){return 1;}
            @Override public boolean mayPlace(ItemStack stack){return stack.canEquip(slot,wearer);}
            @Override public boolean mayPickup(Player player){
                return !equipped||player.isCreative()||!EnchantmentHelper.hasBindingCurse(getItem());
            }
        }.setBackground(InventoryMenu.BLOCK_ATLAS,ICONS[i]));
    }
    @Override public boolean stillValid(Player p){
        if(p!=wearer||p.isSpectator()||!p.isAlive())return false;
        if(block==null)return p.level().isClientSide;
        return block.getLevel()==p.level()&&!block.isRemoved()&&p.level().getBlockEntity(block.getBlockPos())==block
                &&block.getBlockState().is(IslandGoods.RACK.get())&&p.distanceToSqr(block.getBlockPos().getCenter())<=64;
    }
    @Override public boolean clickMenuButton(Player p,int set){
        if(block==null||set<0||set>=SETS||!stillValid(p)||!getCarried().isEmpty())return false;
        // Validate every exchange before moving the first stack.
        for(int i=0;i<4;i++){
            var worn=getSlot(CAPACITY+i);
            var stored=getSlot(set*4+i);
            if(!worn.mayPickup(p)){
                p.displayClientMessage(Component.translatable("message.sevenstars.rack_bound"),true);
                return false;
            }
            if(stored.hasItem()&&(!worn.mayPlace(stored.getItem())||stored.getItem().getCount()!=1))return false;
            if(worn.hasItem()&&(!stored.mayPlace(worn.getItem())||worn.getItem().getCount()!=1))return false;
        }
        for(int i=0;i<4;i++){
            var slot=ORDER[i];
            var stored=getSlot(set*4+i);
            var old=p.getItemBySlot(slot);
            p.setItemSlot(slot,stored.getItem());
            stored.set(old);
        }
        p.getInventory().setChanged();
        broadcastChanges();
        p.level().playSound(null,block.getBlockPos(),SoundEvents.ARMOR_EQUIP_IRON,SoundSource.BLOCKS,.8f,1);
        return true;
    }
    @Override public ItemStack quickMoveStack(Player p,int index){
        if(index<0||index>=slots.size()||!stillValid(p))return ItemStack.EMPTY;
        Slot src=getSlot(index);
        if(!src.hasItem()||!src.mayPickup(p))return ItemStack.EMPTY;
        var stack=src.getItem();var before=stack.copy();
        if(index<PACK){
            if(!moveItemStackTo(stack,PACK,slots.size(),false))return ItemStack.EMPTY;
        }else if(!moveItemStackTo(stack,0,CAPACITY,false))return ItemStack.EMPTY;
        if(stack.isEmpty())src.set(ItemStack.EMPTY);else src.setChanged();
        src.onTake(p,stack);
        return before;
    }
}
