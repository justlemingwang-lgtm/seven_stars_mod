package com.example.examplemod.registry;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.effect.SimpleQiEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEffects {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, ExampleMod.MODID);

    public static final RegistryObject<MobEffect> INVERTED = EFFECTS.register("inverted_sight",
            () -> new SimpleQiEffect(MobEffectCategory.HARMFUL, 0x9299B6));
    public static final RegistryObject<MobEffect> FRAGILE = EFFECTS.register("fragile",
            () -> new SimpleQiEffect(MobEffectCategory.HARMFUL, 0xAA6879));
    public static final RegistryObject<MobEffect> ARCANE_POWER = EFFECTS.register("arcane_power",
            () -> new SimpleQiEffect(MobEffectCategory.BENEFICIAL, 0xAA68F7));
    public static final RegistryObject<MobEffect> MANA_FRUIT = EFFECTS.register("mana_fruit",
            () -> new SimpleQiEffect(MobEffectCategory.BENEFICIAL, 0x73e7e9));
    public static final RegistryObject<MobEffect> QI_SURGE = EFFECTS.register("qi_surge",
            () -> new SimpleQiEffect(MobEffectCategory.BENEFICIAL, 0x66DDAA));
    public static final RegistryObject<MobEffect> QI_EXHAUSTION = EFFECTS.register("qi_exhaustion",
            () -> new SimpleQiEffect(MobEffectCategory.HARMFUL, 0x6F7FA8));
    public static final RegistryObject<MobEffect> CRACKED_CLAW_COMBO = EFFECTS.register("cracked_claw_combo",
            () -> new SimpleQiEffect(MobEffectCategory.BENEFICIAL, 0xB03030));

    public static final RegistryObject<MobEffect> TREMBLING = EFFECTS.register("trembling",
            () -> new SimpleQiEffect(MobEffectCategory.HARMFUL, 0x43CCBB)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "35f7f034-ea0e-4b35-8e2d-27063acdf16a",
                            -0.95, AttributeModifier.Operation.MULTIPLY_TOTAL));
    public static final RegistryObject<MobEffect> ARMOR_BREAK = EFFECTS.register("armor_break",
            () -> new SimpleQiEffect(MobEffectCategory.HARMFUL, 0xD29752)
                    .addAttributeModifier(Attributes.ARMOR, "9891b396-950a-4bc2-9ba6-b57b8c8586fa",
                            -1, AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.ARMOR_TOUGHNESS, "269f21e2-58c8-45ed-812b-036ca70b23ae",
                            -1, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> GOLDEN_BOWL = EFFECTS.register("golden_bowl",
            () -> new SimpleQiEffect(MobEffectCategory.BENEFICIAL, 0xFFCB48));

    public static void register(IEventBus eventBus) {
        EFFECTS.register(eventBus);
    }
}
