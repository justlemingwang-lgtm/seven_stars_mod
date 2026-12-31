package com.example.examplemod.ember;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.registry.ModStructures;
import java.util.Comparator;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoulSandBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

public final class Embers {
    private static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,"sevenstars");
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"sevenstars");
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"sevenstars");
    private static final DeferredRegister<BlockEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,"sevenstars");
    static final RegistryObject<StructureType<EmberNest>> SITE=ModStructures.STRUCTURES.register("blazing_dragon_nest",()->()->EmberNest.CODEC);
    static final RegistryObject<StructurePieceType> PIECE=ModStructures.PIECES.register("blazing_roost",()->(StructurePieceType.ContextlessType)EmberNest.Roost::new);
    public static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("sevenstars",path);}
    private static Item.Properties gear(){return new Item.Properties().fireResistant();}
    static RegistryObject<Block> block(String name,Supplier<Block> maker){
        var entry=BLOCKS.register(name,maker);
        ITEMS.register(name,()->new BlockItem(entry.get(),gear()));
        return entry;
    }
    public static final RegistryObject<Block> ASH=block("ash_soul_sand",()->new SoulSandBlock(Block.Properties.copy(Blocks.SOUL_SAND))),
            CHAR=block("charred_netherrack",()->new Block(Block.Properties.copy(Blocks.NETHERRACK))),
            ALTAR=block("dragon_altar",DragonAltar::new),
            MAW=block("flame_maw",NestTrap::new), HAMMER=block("hammer_trap",NestTrap::new),
            GRATE=block("ember_grate",NestTrap::new), VALVE=block("ember_valve",NestTrap::new);
    static final RegistryObject<BlockEntityType<DragonAltar.Heart>> HEART=TILES.register("dragon_altar",()->
            BlockEntityType.Builder.of(DragonAltar.Heart::new,ALTAR.get()).build(null));
    public static final RegistryObject<Item> SCALE=ITEMS.register("red_scale",()->new Item(gear())),
            FANG=ITEMS.register("red_fang",()->new Item(gear())),
            REVERSE=ITEMS.register("red_reverse_scale",()->new Item(gear().rarity(Rarity.EPIC))),
            CLASP=ITEMS.register("dragon_clasp",()->new Item(gear())),
            AXE=ITEMS.register("red_cleaver",()->new AxeItem(Tiers.NETHERITE,6,-3.1f,gear().durability(1850))),
            LOCK=ITEMS.register("dragon_fetter",()->new Fetter(gear().stacksTo(1).rarity(Rarity.RARE)));
    private static <T extends Mob> RegistryObject<EntityType<T>> mob(String name,EntityType.EntityFactory<T> f,float w,float h,int color){
        var obj=TYPES.register(name,()->EntityType.Builder.of(f,MobCategory.MONSTER).sized(w,h).fireImmune()
                .clientTrackingRange(12).updateInterval(2).build("sevenstars:"+name));
        ITEMS.register(name+"_spawn_egg",()->new ForgeSpawnEggItem(obj,color,0xff8733,gear()));
        return obj;
    }
    public static final RegistryObject<EntityType<RedDragon>> DRAGON=mob("red_dragon",RedDragon::new,4.8f,4.6f,0x872022);
    public static final RegistryObject<EntityType<NestMob>> SENTINEL=mob("dragon_sentinel",NestMob::new,.76f,2.12f,0x8e2921),
            PLATE=mob("plated_sentry",NestMob::new,.97f,2.46f,0x353042),
            WHELP=mob("red_whelp",NestMob::new,1.2f,1.05f,0xd23a1f),
            MAGUS=mob("flame_magus",NestMob::new,.65f,2.02f,0x55122a),
            NOVICE=mob("flame_novice",NestMob::new,.6f,1.81f,0xad5033);
    public static void register(IEventBus bus){
        BLOCKS.register(bus); ITEMS.register(bus); TYPES.register(bus); TILES.register(bus);
        bus.addListener(Embers::attributes);
    }
    private static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e){
        e.put(DRAGON.get(),RedDragon.stats());
        e.put(SENTINEL.get(),NestMob.stats(36,7,8,.27));
        e.put(PLATE.get(),NestMob.stats(54,17,12,.2));
        e.put(WHELP.get(),NestMob.stats(18,2,5,.32));
        e.put(MAGUS.get(),NestMob.stats(32,3,6,.25));
        e.put(NOVICE.get(),NestMob.stats(20,1,4,.26));
    }

    static final class Fetter extends Item {
        Fetter(Properties props){super(props);}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            if (player instanceof ServerPlayer p) {
                Vec3 start=p.getEyePosition(),end=SkillEffectEntity.blockHit(p,start,start.add(p.getLookAngle().scale(24))).getLocation();
                var dragons=level.getEntitiesOfClass(RedDragon.class,new AABB(start,end).inflate(9),Entity::isAlive);
                dragons.sort(Comparator.comparingDouble(p::distanceToSqr));
                for(var dragon:dragons) if(dragon.aimed(start,end) && dragon.bind(p)) break;
            }
            return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);
        }
        @Override public InteractionResult interactLivingEntity(ItemStack stack,Player player,LivingEntity e,InteractionHand hand){
            if (!(e instanceof RedDragon dragon)) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p && p.hasLineOfSight(e)) dragon.bind(p);
            return InteractionResult.sidedSuccess(e.level().isClientSide);
        }
    }
}
