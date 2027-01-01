package com.example.examplemod.balance;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.*;
import java.util.*;

import com.example.examplemod.registry.*;
import com.example.examplemod.item.SpellScrollItem;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.common.ForgeSpawnEggItem;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class Road {
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"sevenstars");
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,"sevenstars");
    public static final RegistryObject<Item> SCROLL=ITEMS.register("balance_scroll",()->new SpellScrollItem("balance",new Item.Properties().fireResistant()));
    static final class LevelItem extends Item implements ICurioItem {
        LevelItem(){ super(single().fireResistant()); }
        public boolean hasCraftingRemainingItem(ItemStack stack){return true;}
        public ItemStack getCraftingRemainingItem(ItemStack stack){return stack.copyWithCount(1);}
        public void onUnequip(SlotContext slot,ItemStack next,ItemStack stack) {
            if(slot.entity() instanceof ServerPlayer p) Balance.clearGuard(p);
        }
    }
    static Item.Properties single(){return new Item.Properties().stacksTo(1);}
    public static final RegistryObject<Item> LEVEL=ITEMS.register("level_guard",LevelItem::new);
    public static final RegistryObject<Item> CORE=material("level_core"), COPPER=material("water_copper"),
            SEAL=ITEMS.register("balance_seal",()->new Item(new Item.Properties().fireResistant()){
                @Override public boolean hasCraftingRemainingItem(ItemStack stack){return true;}
                @Override public ItemStack getCraftingRemainingItem(ItemStack stack){return stack.copyWithCount(1);}
            }), TRIM=material("balance_armor_trim_smithing_template"),
            HOOK=material("winch_plan"), SHORE=material("ferry_plan");
    static RegistryObject<Item> material(String id){return ITEMS.register(id,()->new Item(new Item.Properties().fireResistant()));}
    public static final RegistryObject<Item> SHUTTLE=ITEMS.register("cloud_shuttle",Shuttle::new),
            STAMP=ITEMS.register("moving_stamp",Stamp::new), PIXIU=ITEMS.register("pixiu",Pixiu::new),
            GOURD=ITEMS.register("river_gourd",Gourd::new),
            CREATIVE_GOURD=ITEMS.register("creative_river_gourd",()->new Gourd(true)),
            BOW=ITEMS.register("winch_crossbow",Winch::new),
            BOOTS=ITEMS.register("ferry_boots",()->new ArmorItem(ArmorMaterials.GOLD,ArmorItem.Type.BOOTS,new Item.Properties()){
                public boolean makesPiglinsNeutral(ItemStack stack,LivingEntity wearer){return true;}
            });
    public static final RegistryObject<Block> CLOUD=block("woven_cloud"), BUOY=block("stranded_buoy"),
            WEIGHT=block("inlaid_weight"), VALVE=block("diverter"), DOCK=block("mooring"),
            SENTRY=block("balance_sentry"), SWITCH=block("copper_winch");
    static RegistryObject<Block> block(String id){
        RegistryObject<Block> ref=BLOCKS.register(id,()->new RoadBlock(id));
        ITEMS.register(id,()->new BlockItem(ref.get(),new Item.Properties().fireResistant()){
            public InteractionResult useOn(UseOnContext c){
                if(id.equals("stranded_buoy") && c.getPlayer()!=null && c.getPlayer().isShiftKeyDown()){
                    if(!c.getLevel().isClientSide) {
                        c.getItemInHand().shrink(1);
                        RoadBlock.unpack(c.getPlayer());
                    }
                    return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
                }
                return super.useOn(c);
            }
        });
        return ref;
    }
    static final RegistryObject<StructureType<RoadSite>> SITE=ModStructures.STRUCTURES.register("road_site",()->()->RoadSite.CODEC);
    static final RegistryObject<StructurePieceType> PIECE=ModStructures.PIECES.register("road_piece",()->(StructurePieceType.StructureTemplateType)RoadSite.Piece::new);
    public static void register(net.minecraftforge.eventbus.api.IEventBus bus){
        ITEMS.register("arbiter_spawn_egg",()->new ForgeSpawnEggItem(ModEntities.ARBITER,0x27646c,0xffcb58,new Item.Properties()));
        ITEMS.register(bus);BLOCKS.register(bus);
    }
    static void msg(Player p,String key,Object... args){p.displayClientMessage(Component.translatable("message.sevenstars."+key,args),true);}
    static boolean allowed(ServerPlayer p,ServerLevel l,BlockPos pos){
        return !p.isSpectator() && p.mayBuild() && l.isInWorldBounds(pos) && l.hasChunkAt(pos)
            && l.getWorldBorder().isWithinBounds(pos) && l.mayInteract(p,pos);
    }
    static void line(ServerLevel l,Vec3 from,Vec3 to){
        int n=Math.min(100,1+(int)(from.distanceTo(to)*2));
        for(int i=0;i<=n;i++){
            Vec3 v=from.lerp(to,(double)i/n);
            l.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD,v.x,v.y,v.z,1,0,0,0,0);
        }
    }
}
