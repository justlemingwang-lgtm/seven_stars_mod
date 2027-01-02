package com.example.examplemod.workshop;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.item.TintedIronArmorItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;

import java.util.*;
import java.util.function.Supplier;

public final class Workshop {
    private static final String MOD = ExampleMod.MODID;
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD);
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD);

    public static final RegistryObject<Item> STEEL = item("magic_steel");
    public static final RegistryObject<Item> SCALE = item("reinforced_scale");
    public static final RegistryObject<Item> COIL = item("qi_coil");
    public static final RegistryObject<Item> MAGIC_SHIELD = ITEMS.register("magic_shield", MagicShieldItem::new);
    public static final RegistryObject<Item> TEMPLATE = ITEMS.register("azure_upgrade_smithing_template", () ->
            new SmithingTemplateItem(Component.translatable("smithing.sevenstars.base"),
                    Component.translatable("item.sevenstars.reinforced_scale"), Component.translatable("smithing.sevenstars.azure"),
                    Component.translatable("smithing.sevenstars.base"), Component.translatable("item.sevenstars.reinforced_scale"),
                    List.of(icon("helmet"), icon("chestplate"), icon("leggings"), icon("boots")),
                    List.of(ResourceLocation.withDefaultNamespace("item/empty_slot_ingot"))) {
                @Override public String getDescriptionId() { return "item.sevenstars.azure_upgrade_smithing_template"; }
            });
    public static final RegistryObject<Item> CHAIN = ITEMS.register("binding_chain", BindingChain::new);
    public static final RegistryObject<Item> PACK = ITEMS.register("qi_jetpack", Jetpack::new);
    public static final RegistryObject<Block> TANK = machine("fluid_tank", false);
    public static final RegistryObject<Block> CONDENSER = machine("qi_condenser", true);
    public static final RegistryObject<BlockEntityType<Reservoir>> STORAGE = ENTITIES.register("reservoir",
            () -> BlockEntityType.Builder.of(Reservoir::new, TANK.get(), CONDENSER.get()).build(null));

    private static ResourceLocation icon(String id) {
        return ResourceLocation.withDefaultNamespace("item/empty_armor_slot_" + id);
    }
    private static RegistryObject<Item> item(String id) { return ITEMS.register(id, () -> new Item(new Item.Properties())); }
    private static RegistryObject<Block> machine(String id, boolean condenser) {
        RegistryObject<Block> block = BLOCKS.register(id, () -> new Reservoir.Machine(condenser));
        ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties().stacksTo(1)));
        return block;
    }

    public enum Metal implements ArmorMaterial {
        AZURE("azure_scale", 50, 4, 9, 7, 4, 4, .12F, SCALE),
        STEEL_ARMOR("magic_steel", 42, 3, 9, 7, 3, 3, .08F, STEEL),
        MAGE("mage", 28, 2, 5, 4, 2, 1, 0, com.example.examplemod.registry.ModItems.ANCIENT_CLOTH),
        ARCHMAGE("archmage", 39, 3, 6, 5, 2, 2, 0, com.example.examplemod.registry.ModItems.ANCIENT_CLOTH);

        public final String id;
        final int durability, head, chest, legs, feet;
        final float tough, resist;
        final Supplier<Item> repair;
        Metal(String id, int durability, int head, int chest, int legs, int feet, float tough, float resist, Supplier<Item> repair) {
            this.id = id; this.durability = durability; this.head = head; this.chest = chest; this.legs = legs;
            this.feet = feet; this.tough = tough; this.resist = resist; this.repair = repair;
        }
        public int getDurabilityForType(ArmorItem.Type type) {
            return durability * switch (type) {
                case HELMET -> 11; case CHESTPLATE -> 16; case LEGGINGS -> 15; case BOOTS -> 13;
            };
        }
        public int getDefenseForType(ArmorItem.Type type) {
            return switch (type) {
                case HELMET -> head; case CHESTPLATE -> chest; case LEGGINGS -> legs; case BOOTS -> feet;
            };
        }
        public int getEnchantmentValue() { return 18; }
        public SoundEvent getEquipSound() { return SoundEvents.ARMOR_EQUIP_NETHERITE; }
        public Ingredient getRepairIngredient() { return Ingredient.of(repair.get()); }
        public String getName() { return MOD + ":" + id; }
        public float getToughness() { return tough; }
        public float getKnockbackResistance() { return resist; }
    }

    public static boolean steelSet(Player player) {
        for (ArmorItem.Type type : ArmorItem.Type.values()) {
            if (!(player.getItemBySlot(type.getSlot()).getItem() instanceof ArmorItem piece)
                    || piece.getMaterial() != Metal.STEEL_ARMOR || piece.getType() != type) return false;
        }
        return true;
    }

    private static final Tier TOOL = new Tier() {
        public int getUses() { return 2250; }
        public float getSpeed() { return 10; }
        public float getAttackDamageBonus() { return 5; }
        public int getLevel() { return 4; }
        public int getEnchantmentValue() { return 18; }
        public Ingredient getRepairIngredient() { return Ingredient.of(STEEL.get()); }
    };

    public static void register(IEventBus bus) {
        for (Metal metal : Metal.values()) for (ArmorItem.Type type : ArmorItem.Type.values()) {
            if (metal == Metal.MAGE || metal == Metal.ARCHMAGE) {
                ITEMS.register(metal.id+"_" + type.getName(), () -> new ArmorItem(metal,type,new Item.Properties()));
                continue;
            }
            ITEMS.register(metal.id + "_" + type.getName(), () ->
                    new TintedIronArmorItem(metal, type, new Item.Properties().fireResistant(),
                            metal == Metal.AZURE ? 0x58F3DC : 0xC4BCFF));
        }
        ITEMS.register("magic_steel_sword", () -> new SwordItem(TOOL, 3, -2.4F, new Item.Properties().fireResistant()));
        ITEMS.register("magic_steel_pickaxe", () -> new PickaxeItem(TOOL, 1, -2.8F, new Item.Properties().fireResistant()));
        ITEMS.register("magic_steel_axe", () -> new AxeItem(TOOL, 5, -3, new Item.Properties().fireResistant()));
        ITEMS.register("magic_steel_shovel", () -> new ShovelItem(TOOL, 1.5F, -3, new Item.Properties().fireResistant()));
        ITEMS.register("magic_steel_hoe", () -> new HoeItem(TOOL, -5, 0, new Item.Properties().fireResistant()));
        LiquidQi.register(bus);
        Guilds.register(bus);
        ITEMS.register(bus);
        BLOCKS.register(bus);
        ENTITIES.register(bus);
    }

}
