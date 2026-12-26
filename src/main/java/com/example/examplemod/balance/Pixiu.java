package com.example.examplemod.balance;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import java.util.*;

import net.minecraft.world.inventory.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.items.*;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class Pixiu extends Item {
    Pixiu(){super(Road.single().fireResistant());}


    static Container bag(ServerPlayer p,ItemStack s){
        var store=Cargo.get(p.serverLevel());
        var data=store.of(s);
        return store.bags.computeIfAbsent(s.getTag().getUUID("Cargo"),id->{
            SimpleContainer c=new SimpleContainer(54);
            var init=items(c); ContainerHelper.loadAllItems(data,init); for(int i=0;i<54;i++)c.setItem(i,init.get(i));
            c.addListener(x->{net.minecraft.world.ContainerHelper.saveAllItems(data,items(x));store.setDirty();});
            return c;
        });
    }
    private static NonNullList<ItemStack> items(Container c){
        var list=NonNullList.withSize(54,ItemStack.EMPTY);
        for(int i=0;i<54;i++)list.set(i,c.getItem(i));
        return list;
    }
    private static Container chest(ServerPlayer p,ServerLevel l,BlockPos q){
        if(!Road.allowed(p,l,q)||!(l.getBlockEntity(q) instanceof BaseContainerBlockEntity be)||!be.canOpen(p))return null;
        if(l.getBlockState(q).getBlock() instanceof ChestBlock b){
            var c=ChestBlock.getContainer(b,l.getBlockState(q),l,q,false);
            if(c==null)return null;
            if(c instanceof CompoundContainer){
                var other=q.relative(ChestBlock.getConnectedDirection(l.getBlockState(q)));
                if(!Road.allowed(p,l,other)||!(l.getBlockEntity(other) instanceof BaseContainerBlockEntity second)||!second.canOpen(p))return null;
            }
            return c;
        }
        return be.getContainerSize()==27?be:null;
    }
    static Container home(ServerPlayer p,ItemStack s){
        var t=s.getOrCreateTag();
        if(!t.contains("Home"))return null;
        ServerLevel l=Cargo.target(p,t);
        if(l==null)return null;
        var q=NbtUtils.readBlockPos(t.getCompound("Home"));
        Cargo.pin(l,q);
        return chest(p,l,q);
    }
    public InteractionResult onItemUseFirst(ItemStack s,UseOnContext c){
        if(c.getPlayer()==null)return InteractionResult.PASS;
        if(c.getPlayer().isShiftKeyDown()&&c.getLevel().getBlockEntity(c.getClickedPos())!=null){
            if(c.getPlayer() instanceof ServerPlayer p&&chest(p,p.serverLevel(),c.getClickedPos())!=null){
                s.getOrCreateTag().put("Home",NbtUtils.writeBlockPos(c.getClickedPos()));
                s.getTag().putString("Dim",Cargo.dim(p));Road.msg(p,"bound");
            }
            return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
        }
        return use(c.getLevel(),c.getPlayer(),c.getHand()).getResult();
    }
    public InteractionResultHolder<ItemStack> use(Level l,Player user,InteractionHand h){
        var s=user.getItemInHand(h);
        if(user.isShiftKeyDown()){
            if(user instanceof ServerPlayer p){
                var t=s.getOrCreateTag();
                var sample=p.getOffhandItem();
                if(sample.isEmpty()||sample==s){t.remove("Home");Road.msg(p,"unbound");}
                else{
                    String key=ForgeRegistries.ITEMS.getKey(sample.getItem()).toString();
                    var modes=s.getOrCreateTagElement("Samples");
                    int mode=(modes.getInt(key)+1)%3;
                    modes.putInt(key,mode);
                    Road.msg(p,"sample"+mode,sample.getHoverName());
                }
            }
        }else user.startUsingItem(h);
        return InteractionResultHolder.sidedSuccess(s,l.isClientSide);
    }
    public int getUseDuration(ItemStack s){return 72000;}
    public void releaseUsing(ItemStack s,Level l,LivingEntity e,int left){
        if(!(e instanceof ServerPlayer p)||left<71992)return;
        Container remote=home(p,s);
        Container c=remote==null?bag(p,s):remote;
        var be=remote==null?null:Cargo.target(p,s.getTag()).getBlockEntity(NbtUtils.readBlockPos(s.getTag().getCompound("Home")));
        p.openMenu(new SimpleMenuProvider((id,inv,player)->new ChestMenu(c.getContainerSize()==54?MenuType.GENERIC_9x6:MenuType.GENERIC_9x3,id,inv,c,c.getContainerSize()/9){
            public boolean stillValid(Player u){
                if(!u.isAlive()||u.getMainHandItem()!=s&&u.getOffhandItem()!=s)return false;
                if(be==null)return true;
                if(be.isRemoved() || !s.getOrCreateTag().contains("Home") || !be.getBlockPos().equals(NbtUtils.readBlockPos(s.getTag().getCompound("Home")))
                        || Cargo.target(p,s.getTag())!=be.getLevel())return false;
                var current=home(p,s);
                return current!=null&&current.getContainerSize()==c.getContainerSize();
            }
        },s.getHoverName()));
    }
    static void deposit(ServerPlayer p,ItemStack s,ItemEntity drop){
        if(drop.hasPickUpDelay()||!drop.isAlive()||drop.getItem().is(Road.PIXIU.get())
                ||drop.getOwner()!=null&&drop.getOwner()!=p)return;
        ItemStack stack=drop.getItem();
        var c=home(p,s);
        if(c!=null)stack=ItemHandlerHelper.insertItemStacked(new InvWrapper(c),stack,false);
        if(!stack.isEmpty())stack=ItemHandlerHelper.insertItemStacked(new InvWrapper(bag(p,s)),stack,false);
        if(stack.isEmpty())drop.discard();else drop.setItem(stack);
    }
    public void onUseTick(Level l,LivingEntity e,ItemStack s,int left){
        if(e instanceof ServerPlayer p&&left<=71992&&left%5==0){
            int n=0;
            for(var d:l.getEntitiesOfClass(ItemEntity.class,p.getBoundingBox().inflate(12))){
                if(++n>32)break;
                Road.line(p.serverLevel(),d.position(),e.getEyePosition());
                deposit(p,s,d);
            }
        }
    }
    static ItemStack find(Player p){
        for(var s:p.getInventory().items)if(s.is(Road.PIXIU.get()))return s;
        return p.getOffhandItem().is(Road.PIXIU.get())?p.getOffhandItem():ItemStack.EMPTY;
    }
    @SubscribeEvent public static void pickup(EntityItemPickupEvent e){
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var s=find(p);
        if(!s.isEmpty()&&s.getOrCreateTagElement("Samples").getInt(ForgeRegistries.ITEMS.getKey(e.getItem().getItem().getItem()).toString())==1){
            deposit(p,s,e.getItem());
            if(!e.getItem().isAlive())e.setCanceled(true);
        }
    }
    static ItemStack fetch(ServerPlayer p,ItemStack s,Item item,int limit){
        for(Container c:new Container[]{home(p,s),bag(p,s)}){
            if(c!=null)for(int i=0;i<c.getContainerSize();i++)if(c.getItem(i).is(item)){
                ItemStack got=c.removeItem(i,limit);c.setChanged();return got;
            }
        }
        return ItemStack.EMPTY;
    }
    public void inventoryTick(ItemStack s,Level l,Entity e,int slot,boolean held){
        if(e instanceof ServerPlayer p&&p.tickCount%40==0&&p.getInventory().getFreeSlot()>=0&&s.hasTag()){
            var modes=s.getTag().getCompound("Samples");
            for(String k:modes.getAllKeys())if(modes.getInt(k)==2){
                Item i=ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(k));
                if(i!=null&&!p.getInventory().hasAnyOf(Set.of(i)))ItemHandlerHelper.giveItemToPlayer(p,fetch(p,s,i,i.getMaxStackSize()));
            }
        }
    }
}
