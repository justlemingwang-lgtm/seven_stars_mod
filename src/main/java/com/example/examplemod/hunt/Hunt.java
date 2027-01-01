package com.example.examplemod.hunt;

import com.example.examplemod.registry.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

public final class Hunt {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"sevenstars");
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS,"sevenstars");
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS,"sevenstars");

    private static final DeferredRegister<net.minecraft.world.item.crafting.RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS,"sevenstars");
    public static final RegistryObject<ScrollUpgrade.Codec> UPGRADE = RECIPES.register("extend_scroll",ScrollUpgrade.Codec::new);
    public static final RegistryObject<EntityType<WanderingMage>> MAGE = TYPES.register("wandering_mage",()->
            EntityType.Builder.of(WanderingMage::new,MobCategory.CREATURE).sized(.6F,1.95F).clientTrackingRange(10).build("wandering_mage"));
    public static final RegistryObject<ManaBush> BUSH = BLOCKS.register("mana_fruit_bush",ManaBush::new);
    public static final RegistryObject<Item> FRUIT = ITEMS.register("mana_fruit",()->new ItemNameBlockItem(BUSH.get(),
            new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(3).saturationMod(.35F)
            .alwaysEat().effect(()->new net.minecraft.world.effect.MobEffectInstance(ModEffects.MANA_FRUIT.get(),3600),1).build())));
    public static final RegistryObject<Item> PAGE = ITEMS.register("scroll_page_1",()->new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<Item> PAGE_II = ITEMS.register("scroll_page_2",()->new Item(new Item.Properties().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> CORE = ITEMS.register("resistance_core",()->new Item(new Item.Properties().rarity(Rarity.RARE)));

    public static final RegistryObject<EntityType<Hunter>> WARLOCK = hunter("hunt_warlock",0x752425,0xe3b552);
    public static final RegistryObject<EntityType<Hunter>> APPRENTICE = hunter("spell_apprentice",0x234765,0x85deee);
    public static final RegistryObject<EntityType<Hunter>> CULTIST = hunter("demon_cultist",0x30242b,0xff6134);
    public static final RegistryObject<EntityType<Hunter>> MIRAGE = hunter("cult_illusionist",0x502966,0xda9cff);
    public static final RegistryObject<EntityType<Hunter>> DOG = hunter("church_hound",0x362a21,0xcda559);
    public static final RegistryObject<EntityType<SpellGolem>> GOLEM = TYPES.register("spell_golem",()->
            EntityType.Builder.of(SpellGolem::new,MobCategory.MISC).sized(1.4F,2.7F).clientTrackingRange(10).build("spell_golem"));
    public static final RegistryObject<Block> STEEL = block("magic_steel_block",()->new Block(BlockBehaviour.Properties.copy(Blocks.IRON_BLOCK)));
    public static final RegistryObject<Block> HEAD = block("spell_pumpkin",SpellGolem.Head::new);
    public static final RegistryObject<Block> RAIL = block("magic_rail",MagicRail::new);
    public static final RegistryObject<Item> NUGGET = ITEMS.register("magic_steel_nugget",()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> HEART = ITEMS.register("wraith_heart",WraithHeart::new);

    private static RegistryObject<Block> block(String id,java.util.function.Supplier<Block> factory) {
        var block=BLOCKS.register(id,factory);
        ITEMS.register(id,()->new BlockItem(block.get(),new Item.Properties()));
        return block;
    }

    private static RegistryObject<EntityType<Hunter>> hunter(String id,int shell,int spots) {
        boolean dog=id.equals("church_hound");
        var type=TYPES.register(id,()->EntityType.Builder.of(Hunter::new,MobCategory.MONSTER)
                .sized(dog?.85F:.65F,dog?.94F:1.95F).clientTrackingRange(8).build(id));
        ITEMS.register(id+"_spawn_egg",()->new ForgeSpawnEggItem(type,shell,spots,new Item.Properties()));
        return type;
    }

    public static void init(IEventBus bus) {
        ITEMS.register("spell_golem_spawn_egg",()->new ForgeSpawnEggItem(GOLEM,0x587480,0x5ff2e2,new Item.Properties()));
        ITEMS.register("wandering_mage_spawn_egg",()->new ForgeSpawnEggItem(MAGE,0x3e326d,0x61ebdc,new Item.Properties()));
        RECIPES.register(bus);
        TYPES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Hunt::attributes);
    }
    private static void attributes(EntityAttributeCreationEvent e) {
        for(var type:java.util.List.of(WARLOCK,APPRENTICE,CULTIST,MIRAGE,DOG))
            e.put(type.get(),Hunter.attributes(type.get()).build());
        e.put(MAGE.get(),net.minecraft.world.entity.npc.AbstractVillager.createMobAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,.5).add(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH,36).build());
        e.put(GOLEM.get(),SpellGolem.attributes().build());
    }
}
