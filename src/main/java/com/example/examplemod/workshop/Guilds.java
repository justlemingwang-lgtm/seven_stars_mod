package com.example.examplemod.workshop;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModBlocks;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.SkillManager;
import com.google.common.collect.ImmutableSet;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.BasicItemListing;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import java.util.*;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class Guilds {
    private static final DeferredRegister<PoiType> POIS = DeferredRegister.create(ForgeRegistries.POI_TYPES, ExampleMod.MODID);
    private static final DeferredRegister<VillagerProfession> JOBS = DeferredRegister.create(ForgeRegistries.VILLAGER_PROFESSIONS, ExampleMod.MODID);
    public static final RegistryObject<VillagerProfession> DEALER = job("antiquarian", ModBlocks.WRITING_TABLE, SoundEvents.VILLAGER_WORK_CARTOGRAPHER);
    public static final RegistryObject<VillagerProfession> MAGE = job("mage", ModBlocks.MAGIC_KILN, SoundEvents.VILLAGER_WORK_CLERIC);
    private static final UUID VITALITY = UUID.fromString("972ef49e-8dff-4e94-825b-35d12ae3ef85");

    static void register(IEventBus bus) { POIS.register(bus); JOBS.register(bus); }
    private static RegistryObject<VillagerProfession> job(String id, Supplier<? extends Block> station, SoundEvent work) {
        var poi = POIS.register(id, () -> new PoiType(ImmutableSet.copyOf(station.get().getStateDefinition().getPossibleStates()), 1, 1));
        return JOBS.register(id, () -> new VillagerProfession(id, h -> h.is(poi.getKey()), h -> h.is(poi.getKey()),
                ImmutableSet.of(), ImmutableSet.of(), work));
    }

    @SubscribeEvent public static void offers(VillagerTradesEvent event) {
        if (event.getType() == DEALER.get()) {
            buy(event, 1, Items.BONE, 18, 1);
            sell(event, 1, 3, Items.BRUSH, 1);
            buy(event, 2, ModItems.MAGIC_POTTERY_SHERD.get(), 1, 8);
            event.getTrades().get(2).add((merchant, random) -> {
                Item[] pottery = {Items.ANGLER_POTTERY_SHERD, Items.SNORT_POTTERY_SHERD, Items.PRIZE_POTTERY_SHERD,
                        Items.SKULL_POTTERY_SHERD, Items.BLADE_POTTERY_SHERD, Items.ARCHER_POTTERY_SHERD};
                return new net.minecraft.world.item.trading.MerchantOffer(new ItemStack(Items.EMERALD, 8),
                        new ItemStack(pottery[random.nextInt(pottery.length)]), 4, 10, .05F);
            });
            sell(event, 3, 22, Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE, 1);
            sell(event, 3, 22, Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE, 1);
            sell(event, 4, 30, Items.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE, 1);
            sell(event, 4, 30, Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE, 1);
            sell(event, 5, 40, Items.SNIFFER_EGG, 1);
            sell(event, 5, 32, Items.MUSIC_DISC_RELIC, 1);
        } else if (event.getType() == MAGE.get()) {
            buy(event, 1, Items.AMETHYST_SHARD, 10, 1);
            sell(event, 1, 4, ModItems.QI_CRYSTAL_SHARD.get(), 4);
            sell(event, 2, 7, ModItems.SPELL_FRAGMENT.get(), 1);
            buy(event, 2, Items.BLAZE_ROD, 5, 3);
            sell(event, 3, 10, ModItems.FROST_MARROW_CRYSTAL.get(), 1);
            sell(event, 3, 12, ModItems.STAR_HOOF_FRAGMENT.get(), 1);
            sell(event, 4, 15, ModItems.ANCIENT_CLOTH.get(), 1);
            sell(event, 4, 16, ModItems.STAR_RUNE_SHARD.get(), 1);
            sell(event, 5, 24, ModItems.TRIANGLE_FRAGMENT.get(), 2);
            event.getTrades().get(5).add(new BasicItemListing(new ItemStack(Items.EMERALD, 18),
                    new ItemStack(ModItems.AZURE_DRAGON_SCALE.get()), new ItemStack(Workshop.STEEL.get(), 8), 3, 30, .05F));
        }
    }

    private static void buy(VillagerTradesEvent e, int tier, Item item, int count, int price) {
        e.getTrades().get(tier).add(new BasicItemListing(new ItemStack(item, count), new ItemStack(Items.EMERALD, price),
                12, 5 * tier, .05F));
    }
    private static void sell(VillagerTradesEvent e, int tier, int price, Item item, int count) {
        e.getTrades().get(tier).add(new BasicItemListing(price, new ItemStack(item, count), tier >= 3 ? 3 : 8, 6 * tier, .05F));
    }

    @SubscribeEvent public static void tick(LivingEvent.LivingTickEvent event) {
        if (!(event.getEntity() instanceof Villager v) || !(v.level() instanceof ServerLevel level) || v.tickCount % 10 != 0) return;
        boolean mage = v.getVillagerData().getProfession() == MAGE.get();
        var health = v.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        var prior = health.getModifier(VITALITY);
        if (!mage) {
            if (prior != null) {
                health.removeModifier(VITALITY);
                v.setHealth(Math.min(v.getHealth(), v.getMaxHealth()));
            }
            return;
        }
        if (prior == null) {
            health.addPermanentModifier(new AttributeModifier(VITALITY, "Mage vitality", 20, AttributeModifier.Operation.ADDITION));
            v.heal(20);
        }
        if (v.isNoAi() || v.isSleeping() || !v.isAlive() || v.tickCount % 40 != 0) return;
        if (QiManager.getQi(v) < QiManager.getMaxQi(v) * .33 && !v.getRandom().nextBoolean()) return;
        var target = level.getEntitiesOfClass(LivingEntity.class, v.getBoundingBox().inflate(12),
                e -> e instanceof Enemy && e.isAlive() && !v.isAlliedTo(e) && v.distanceToSqr(e) <= 144 && v.hasLineOfSight(e))
                .stream().min(Comparator.comparingDouble(v::distanceToSqr)).orElse(null);
        if (target != null) cast(v, target);
    }

    public static void cast(Villager v, LivingEntity target) {
        boolean ice = v.tickCount % 80 == 0;
        int cost = ice ? 12 : 8;
        if (!QiManager.consumeQi(v, cost)) return;
        Vec3 from = v.getEyePosition(), delta = target.getBoundingBox().getCenter().subtract(from);
        v.getLookControl().setLookAt(target, 90, 90);
        ServerLevel level = (ServerLevel)v.level();
        int count = (int)Math.ceil(delta.length() * 2);
        for (int i = 1; i <= count; i++) {
            Vec3 point = from.add(delta.scale(i / (double)count));
            level.sendParticles(ice ? ParticleTypes.SNOWFLAKE : ParticleTypes.END_ROD, point.x, point.y, point.z, 1, 0, 0, 0, 0);
        }
        if (ice) SkillEffectEntity.spawn(v, SkillEffectEntity.Art.SHATTER, from.add(delta), .75);
        v.playSound(ice ? SoundEvents.GLASS_BREAK : SoundEvents.AMETHYST_BLOCK_CHIME, .65F, 1.3F);
        if (SkillManager.hurtWithExplicitQi(target, v.damageSources().indirectMagic(v, v), ice ? 5 : 6)) {
            SkillManager.applyCombatQiDrain(target, cost);
            if (ice) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
        }
    }
}
