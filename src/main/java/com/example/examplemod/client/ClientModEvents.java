package com.example.examplemod.client;

import com.example.examplemod.disorder.IslandMaterials;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.ember.Embers;
import com.example.examplemod.client.renderer.RedDragonRenderer;
import com.example.examplemod.client.renderer.NestRenderer;
import com.example.examplemod.client.renderer.SkillEffectRenderer;
import com.example.examplemod.client.renderer.AzureEchoRenderer;
import com.example.examplemod.client.renderer.SimpleMobRenderers;
import com.example.examplemod.client.renderer.WardenRenderer;
import com.example.examplemod.hunt.Hunt;
import com.example.examplemod.client.renderer.ChainPostRenderer;
import com.example.examplemod.client.renderer.AzureDragonRenderer;
import com.example.examplemod.client.model.AzureDragonModel;
import com.example.examplemod.client.model.CreatureModel.Rig;
import com.example.examplemod.registry.ModEntities;
import com.example.examplemod.client.renderer.PixelArts;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientModEvents {
    private static int leafPatch(int index) {
        return switch(index) {case 0 -> 0x86ba56; case 1 -> 0x519572; case 2 -> 0xc9ad59; default -> -1;};
    }
    private static int driftTint(net.minecraft.world.level.block.Block block,int index) {
        if(index<0)return -1;
        if(block==IslandMaterials.DRIFT_LEAVES.get())return index==0?0x69bda0:0xa1cf95;
        if(block==IslandMaterials.DRIFT_SAPLING.get())return index==0?0x62b5a1:0xb9ffde;
        if(block==IslandMaterials.DRIFT_LOG.get()&&index==0)return 0xa7dbd5;
        return 0x9cdddc;
    }
    private static net.minecraft.world.level.block.Block[] driftwood(){
        return new net.minecraft.world.level.block.Block[]{IslandMaterials.DRIFT_LEAVES.get(),
                IslandMaterials.DRIFT_LOG.get(),IslandMaterials.DRIFT_STRIPPED.get(),
                IslandMaterials.DRIFT_SAPLING.get(),IslandMaterials.DRIFT_PLANKS.get()};
    }
    @SubscribeEvent
    public static void canopy(net.minecraftforge.client.event.RegisterColorHandlersEvent.Block event) {
        event.register((state,level,pos,i)->leafPatch(i),com.example.examplemod.disorder.IslandMaterials.LEAVES.get());
        event.register((state,level,pos,i)->driftTint(state.getBlock(),i),driftwood());
    }
    @SubscribeEvent
    public static void foliage(net.minecraftforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack,i)->leafPatch(i),com.example.examplemod.disorder.IslandMaterials.LEAVES.get());
        event.register((stack,i)->driftTint(((net.minecraft.world.item.BlockItem)stack.getItem()).getBlock(),i),driftwood());
    }

    @SubscribeEvent
    public static void roadItems(net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent event){
        event.enqueueWork(()->{
            net.minecraft.client.gui.screens.MenuScreens.register(
                    com.example.examplemod.disorder.WardrobeMenu.TYPE.get(),com.example.examplemod.client.gui.WardrobeScreen::new);
            var bow = com.example.examplemod.light.Radiance.BOW.get();
            net.minecraft.client.renderer.item.ItemProperties.register(
                    com.example.examplemod.workshop.Workshop.MAGIC_SHIELD.get(),
                    net.minecraft.resources.ResourceLocation.withDefaultNamespace("blocking"),
                    (stack,level,entity,seed)->entity!=null && entity.isUsingItem() && entity.getUseItem()==stack?1:0);
            net.minecraft.client.renderer.item.ItemProperties.register(bow,net.minecraft.resources.ResourceLocation.withDefaultNamespace("pull"),
                    (stack,level,entity,seed)->entity!=null && entity.getUseItem()==stack?entity.getTicksUsingItem()/16f:0);
            net.minecraft.client.renderer.item.ItemProperties.register(bow,net.minecraft.resources.ResourceLocation.withDefaultNamespace("pulling"),
                    (stack,level,entity,seed)->entity!=null && entity.isUsingItem() && entity.getUseItem()==stack?1:0);
            for(String k:java.util.List.of("pull","pulling","charged","firework")){
                var key=net.minecraft.resources.ResourceLocation.withDefaultNamespace(k);
                var f=net.minecraft.client.renderer.item.ItemProperties.getProperty(net.minecraft.world.item.Items.CROSSBOW,key);
                if(f!=null)net.minecraft.client.renderer.item.ItemProperties.register(
                        com.example.examplemod.balance.Road.BOW.get(),key,(stack,level,entity,seed)->f.call(stack,level,entity,seed));
            }
        });
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        IslandRenderers.register(event);
        event.registerEntityRenderer(Embers.DRAGON.get(),c->new RedDragonRenderer<>(c,false));
        event.registerEntityRenderer(Embers.WHELP.get(),c->new RedDragonRenderer<>(c,true));
        for(var entry:java.util.List.of(Embers.SENTINEL,Embers.PLATE,Embers.MAGUS,Embers.NOVICE))
            event.registerEntityRenderer(entry.get(),c->new NestRenderer(c,entry.getId().getPath()));
        event.registerEntityRenderer(ModEntities.ARCANE_ZOMBIE.get(), com.example.examplemod.client.renderer.ArcaneZombieRenderer::new);
        event.registerBlockEntityRenderer(com.example.examplemod.registry.ModBlockEntities.SUSPICIOUS_CLAY.get(),
                net.minecraft.client.renderer.blockentity.BrushableBlockRenderer::new);
        event.registerEntityRenderer(ModEntities.AZURE_ECHO.get(), AzureEchoRenderer::new);
        event.registerEntityRenderer(ModEntities.SKILL_EFFECT.get(), SkillEffectRenderer::new);
        event.registerEntityRenderer(ModEntities.LIGHT_WAVE_PROJECTILE.get(), c -> new PixelArts.Bolt<>(c,false));
        event.registerEntityRenderer(ModEntities.GOLDEN_FINGER_PROJECTILE.get(), SkillEffectRenderer.GoldSeed::new);
        event.registerEntityRenderer(ModEntities.ICE_DIPPER_PROJECTILE.get(), SkillEffectRenderer.Icicle::new);
        event.registerEntityRenderer(ModEntities.FROST_MOB_PROJECTILE.get(), c -> new PixelArts.Bolt<>(c,true));
        event.registerEntityRenderer(ModEntities.GOAT_HORN_SPIKE_PROJECTILE.get(), SkillEffectRenderer.Horn::new);
        event.registerEntityRenderer(ModEntities.TRIANGLE_SHARD_PROJECTILE.get(), PixelArts.Shard::new);
        event.registerEntityRenderer(ModEntities.STAR_MANE_PEGASUS.get(), context -> new SimpleMobRenderers<>(context, Rig.PEGASUS));
        event.registerEntityRenderer(ModEntities.FROST_SHELL_SILVERFISH.get(), context -> new SimpleMobRenderers<>(context, Rig.FROST));
        event.registerEntityRenderer(ModEntities.BLACK_MANE_HOUND.get(), context -> new SimpleMobRenderers<>(context, Rig.HOUND));
        event.registerEntityRenderer(ModEntities.CULTIST_ECHO.get(), context -> new SimpleMobRenderers<>(context, Rig.ECHO));
        event.registerEntityRenderer(ModEntities.ANCIENT_CULTIST.get(), context -> new SimpleMobRenderers<>(context, Rig.ANCIENT));
        event.registerEntityRenderer(ModEntities.CHAIN_POST.get(), ChainPostRenderer::new);
        com.example.examplemod.light.LightRenderer.register(event);
        DisorderRenderers.register(event);
        event.registerEntityRenderer(ModEntities.ARBITER.get(), com.example.examplemod.balance.ArbiterRenderer::new);
        event.registerEntityRenderer(Hunt.MAGE.get(), c -> new net.minecraft.client.renderer.entity.WanderingTraderRenderer(c) {
            @Override public net.minecraft.resources.ResourceLocation getTextureLocation(net.minecraft.world.entity.npc.WanderingTrader entity) {
                return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/wandering_mage.png");
            }
        });
        event.registerEntityRenderer(Hunt.GOLEM.get(), com.example.examplemod.client.renderer.SpellGolemRenderer::new);
        event.registerEntityRenderer(Hunt.WARLOCK.get(), c->new SimpleMobRenderers<>(c,Rig.WARLOCK));
        event.registerEntityRenderer(Hunt.APPRENTICE.get(), c->new SimpleMobRenderers<>(c,Rig.APPRENTICE));
        event.registerEntityRenderer(Hunt.CULTIST.get(), c->new SimpleMobRenderers<>(c,Rig.DEMON));
        event.registerEntityRenderer(Hunt.MIRAGE.get(), c->new SimpleMobRenderers<>(c,Rig.ILLUSION));
        event.registerEntityRenderer(Hunt.DOG.get(), c->new SimpleMobRenderers<>(c,Rig.CHURCH));
        event.registerEntityRenderer(ModEntities.CHAIN_WARDEN.get(), WardenRenderer::new);
        event.registerEntityRenderer(ModEntities.ALTAR_CULTIST.get(), context -> new SimpleMobRenderers<>(context, Rig.ALTAR));
        event.registerEntityRenderer(ModEntities.GOAT_HUNTER_BUTCHER.get(), context -> new SimpleMobRenderers<>(context, Rig.BUTCHER));
        event.registerEntityRenderer(ModEntities.RUNE_BEETLE.get(), context -> new SimpleMobRenderers<>(context, Rig.RUNE_BEETLE));
        event.registerEntityRenderer(ModEntities.LAMP_KEEPER.get(), context -> new SimpleMobRenderers<>(context, Rig.LAMP_KEEPER));
        event.registerEntityRenderer(ModEntities.TORMENTED_WRAITH.get(), context -> new SimpleMobRenderers<>(context, Rig.WRAITH));
        event.registerEntityRenderer(ModEntities.AZURE_DRAGON.get(), AzureDragonRenderer::new);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (Rig rig : Rig.values()) event.registerLayerDefinition(rig.layer, rig.geometry);
        event.registerLayerDefinition(AzureDragonModel.LAYER, AzureDragonModel::createBodyLayer);
    }
}
