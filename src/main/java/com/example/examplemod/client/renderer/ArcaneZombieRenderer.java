package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Zombie;

public final class ArcaneZombieRenderer extends ZombieRenderer {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(
            ExampleMod.MODID, "textures/entity/arcane_zombie.png");
    private static final RenderType EYES = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(
            ExampleMod.MODID, "textures/entity/arcane_zombie_eyes.png"));

    public ArcaneZombieRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        addLayer(new EyesLayer<Zombie, ZombieModel<Zombie>>(this) {
            @Override public RenderType renderType() { return EYES; }
        });
    }
    @Override public ResourceLocation getTextureLocation(Zombie zombie) { return SKIN; }
}
