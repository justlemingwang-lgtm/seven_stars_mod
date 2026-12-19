package com.example.examplemod.client.renderer;

import com.example.examplemod.client.model.CreatureModel;
import com.example.examplemod.client.model.CreatureModel.Rig;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

public final class SimpleMobRenderers<T extends Mob> extends MobRenderer<T, CreatureModel<T>> {
    private static final ResourceLocation ARMORED_BUTCHER = ResourceLocation.fromNamespaceAndPath(
            "sevenstars", "textures/entity/goat_hunter_butcher_diamond.png");
    private final Rig rig;

    public SimpleMobRenderers(EntityRendererProvider.Context context, Rig rig) {
        super(context, new CreatureModel<>(rig, context.bakeLayer(rig.layer)), rig.shadow);
        this.rig = rig;
    }

    @Override
    public ResourceLocation getTextureLocation(T mob) {
        if (rig == Rig.BUTCHER && mob.getItemBySlot(EquipmentSlot.CHEST).is(Items.DIAMOND_CHESTPLATE))
            return ARMORED_BUTCHER;
        return rig.texture;
    }

    @Override
    protected RenderType getRenderType(T mob, boolean visible, boolean translucent, boolean glowing) {
        if (visible && rig.spectral()) return RenderType.entityTranslucent(rig.texture);
        return super.getRenderType(mob, visible, translucent, glowing);
    }
}
