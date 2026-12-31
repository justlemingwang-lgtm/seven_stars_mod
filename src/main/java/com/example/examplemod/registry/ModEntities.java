package com.example.examplemod.registry;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.ArcaneZombie;
import com.example.examplemod.relic.ChainWarden;
import com.example.examplemod.relic.ChainPost;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.entity.BlackManeHoundEntity;
import com.example.examplemod.entity.AncientCultistEntity;
import com.example.examplemod.entity.AltarCultistEntity;
import com.example.examplemod.entity.FrostMobProjectileEntity;
import com.example.examplemod.entity.FrostShellSilverfishEntity;
import com.example.examplemod.entity.GoldenFingerProjectileEntity;
import com.example.examplemod.entity.GoatHornSpikeProjectileEntity;
import com.example.examplemod.entity.CultistEchoEntity;
import com.example.examplemod.entity.GoatHunterButcherEntity;
import com.example.examplemod.entity.IceDipperProjectileEntity;
import com.example.examplemod.entity.LightWaveProjectileEntity;
import com.example.examplemod.entity.StarManePegasusEntity;
import com.example.examplemod.entity.TownMob;
import com.example.examplemod.entity.TormentedWraithEntity;
import com.example.examplemod.entity.TriangleShardProjectileEntity;
import com.example.examplemod.entity.AzureDragonEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ExampleMod.MODID);

    public static final RegistryObject<EntityType<ArcaneZombie>> ARCANE_ZOMBIE = ENTITIES.register("arcane_zombie",
            () -> EntityType.Builder.<ArcaneZombie>of(ArcaneZombie::new, MobCategory.MONSTER)
                    .sized(.6F, 1.95F).clientTrackingRange(8).build("arcane_zombie"));

    public static final RegistryObject<EntityType<ChainPost>> CHAIN_POST = ENTITIES.register("chain_post",
            () -> EntityType.Builder.<ChainPost>of(ChainPost::new, MobCategory.MISC)
                    .sized(1F, 2.4F).noSave().noSummon().fireImmune()
                    .clientTrackingRange(8).updateInterval(1).build("chain_post"));

    public static final RegistryObject<EntityType<com.example.examplemod.balance.Arbiter>> ARBITER = ENTITIES.register("arbiter",
            () -> EntityType.Builder.of(com.example.examplemod.balance.Arbiter::new, MobCategory.MONSTER)
                    .sized(.77F, 2.15F).fireImmune().clientTrackingRange(10).build("arbiter"));
    public static final RegistryObject<EntityType<ChainWarden>> CHAIN_WARDEN = ENTITIES.register("chain_warden",
            () -> EntityType.Builder.of(ChainWarden::new, MobCategory.MONSTER)
                    .sized(0.85F, 2.25F).clientTrackingRange(10).build("chain_warden"));

    public static final RegistryObject<EntityType<AzureEchoEntity>> AZURE_ECHO = ENTITIES.register("azure_echo",
            () -> EntityType.Builder.<AzureEchoEntity>of(AzureEchoEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSave().noSummon().fireImmune()
                    .clientTrackingRange(5).updateInterval(2).build("azure_echo"));

    public static final RegistryObject<EntityType<SkillEffectEntity>> SKILL_EFFECT = ENTITIES.register("skill_effect",
            () -> EntityType.Builder.<SkillEffectEntity>of(SkillEffectEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).noSave().noSummon().fireImmune()
                    .clientTrackingRange(5).updateInterval(20).build("skill_effect"));

    public static final RegistryObject<EntityType<LightWaveProjectileEntity>> LIGHT_WAVE_PROJECTILE = ENTITIES.register("light_wave_projectile",
            () -> EntityType.Builder.<LightWaveProjectileEntity>of(LightWaveProjectileEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F)
                    .clientTrackingRange(4)
                    .updateInterval(2)
                    .build("light_wave_projectile"));

    public static final RegistryObject<EntityType<GoldenFingerProjectileEntity>> GOLDEN_FINGER_PROJECTILE = ENTITIES.register("golden_finger_projectile",
            () -> EntityType.Builder.<GoldenFingerProjectileEntity>of(GoldenFingerProjectileEntity::new, MobCategory.MISC)
                    .sized(0.45F, 0.45F)
                    .clientTrackingRange(4)
                    .updateInterval(2)
                    .build("golden_finger_projectile"));

    public static final RegistryObject<EntityType<IceDipperProjectileEntity>> ICE_DIPPER_PROJECTILE = ENTITIES.register("ice_dipper_projectile",
            () -> EntityType.Builder.<IceDipperProjectileEntity>of(IceDipperProjectileEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(4)
                    .updateInterval(2)
                    .build("ice_dipper_projectile"));

    public static final RegistryObject<EntityType<FrostMobProjectileEntity>> FROST_MOB_PROJECTILE = ENTITIES.register("frost_mob_projectile",
            () -> EntityType.Builder.<FrostMobProjectileEntity>of(FrostMobProjectileEntity::new, MobCategory.MISC)
                    .sized(0.35F, 0.35F)
                    .clientTrackingRange(4)
                    .updateInterval(2)
                    .build("frost_mob_projectile"));

    public static final RegistryObject<EntityType<GoatHornSpikeProjectileEntity>> GOAT_HORN_SPIKE_PROJECTILE = ENTITIES.register("goat_horn_spike_projectile",
            () -> EntityType.Builder.<GoatHornSpikeProjectileEntity>of(GoatHornSpikeProjectileEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(2)
                    .build("goat_horn_spike_projectile"));

    public static final RegistryObject<EntityType<TriangleShardProjectileEntity>> TRIANGLE_SHARD_PROJECTILE = ENTITIES.register("triangle_shard_projectile",
            () -> EntityType.Builder.<TriangleShardProjectileEntity>of(TriangleShardProjectileEntity::new, MobCategory.MISC)
                    .sized(0.22F, 0.22F)
                    .clientTrackingRange(4)
                    .updateInterval(2)
                    .build("triangle_shard_projectile"));

    public static final RegistryObject<EntityType<StarManePegasusEntity>> STAR_MANE_PEGASUS = ENTITIES.register("star_mane_pegasus",
            () -> EntityType.Builder.of(StarManePegasusEntity::new, MobCategory.CREATURE)
                    .sized(1.4F, 1.6F)
                    .clientTrackingRange(8)
                    .build("star_mane_pegasus"));

    public static final RegistryObject<EntityType<FrostShellSilverfishEntity>> FROST_SHELL_SILVERFISH = ENTITIES.register("frost_shell_silverfish",
            () -> EntityType.Builder.of(FrostShellSilverfishEntity::new, MobCategory.MONSTER)
                    .sized(0.45F, 0.3F)
                    .clientTrackingRange(8)
                    .build("frost_shell_silverfish"));

    public static final RegistryObject<EntityType<BlackManeHoundEntity>> BLACK_MANE_HOUND = ENTITIES.register("black_mane_hound",
            () -> EntityType.Builder.of(BlackManeHoundEntity::new, MobCategory.MONSTER)
                    .sized(0.8F, 0.85F)
                    .clientTrackingRange(8)
                    .build("black_mane_hound"));

    public static final RegistryObject<EntityType<CultistEchoEntity>> CULTIST_ECHO = ENTITIES.register("cultist_echo",
            () -> EntityType.Builder.of(CultistEchoEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .clientTrackingRange(8)
                    .build("cultist_echo"));

    public static final RegistryObject<EntityType<AncientCultistEntity>> ANCIENT_CULTIST = ENTITIES.register("ancient_cultist",
            () -> EntityType.Builder.of(AncientCultistEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("ancient_cultist"));

    public static final RegistryObject<EntityType<AltarCultistEntity>> ALTAR_CULTIST = ENTITIES.register("altar_cultist",
            () -> EntityType.Builder.of(AltarCultistEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("altar_cultist"));

    public static final RegistryObject<EntityType<GoatHunterButcherEntity>> GOAT_HUNTER_BUTCHER = ENTITIES.register("goat_hunter_butcher",
            () -> EntityType.Builder.of(GoatHunterButcherEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.0F)
                    .clientTrackingRange(8)
                    .build("goat_hunter_butcher"));

    public static final RegistryObject<EntityType<TownMob.Beetle>> RUNE_BEETLE = ENTITIES.register("rune_beetle",
            () -> EntityType.Builder.of(TownMob.Beetle::new, MobCategory.MONSTER)
                    .sized(0.75F, 0.55F).clientTrackingRange(8).build("rune_beetle"));

    public static final RegistryObject<EntityType<TownMob.Keeper>> LAMP_KEEPER = ENTITIES.register("lamp_keeper",
            () -> EntityType.Builder.of(TownMob.Keeper::new, MobCategory.MONSTER)
                    .sized(0.64F, 1.45F).clientTrackingRange(8).build("lamp_keeper"));

    public static final RegistryObject<EntityType<TormentedWraithEntity>> TORMENTED_WRAITH = ENTITIES.register("tormented_wraith",
            () -> EntityType.Builder.of(TormentedWraithEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.9F)
                    .clientTrackingRange(8)
                    .build("tormented_wraith"));

    public static final RegistryObject<EntityType<AzureDragonEntity>> AZURE_DRAGON = ENTITIES.register("azure_dragon",
            () -> EntityType.Builder.of(AzureDragonEntity::new, MobCategory.MONSTER)
                    .sized(4.6F, 4.0F)
                    .clientTrackingRange(16)
                    .updateInterval(2)
                    .fireImmune()
                    .build("azure_dragon"));

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
