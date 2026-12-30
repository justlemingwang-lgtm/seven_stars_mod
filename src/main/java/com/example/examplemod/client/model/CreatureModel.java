package com.example.examplemod.client.model;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.GoatHunterButcherEntity;
import com.example.examplemod.entity.TormentedWraithEntity;
import com.example.examplemod.stage2.Stage2Constants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.function.Supplier;

public final class CreatureModel<T extends Mob> extends EntityModel<T> {
    public enum Rig {
        WARLOCK("hunt_warlock", HuntLayers::hunt_warlock, .48F),
        APPRENTICE("spell_apprentice", HuntLayers::spell_apprentice, .45F),
        DEMON("demon_cultist", HuntLayers::demon_cultist, .5F),
        ILLUSION("cult_illusionist", HuntLayers::cult_illusionist, .45F),
        CHURCH("church_hound", HuntLayers::church_hound, .42F),
        PEGASUS("star_mane_pegasus", CreatureLayers::star_mane_pegasus, 0.7F),
        HOUND("black_mane_hound", CreatureLayers::black_mane_hound, 0.45F),
        FROST("frost_shell_silverfish", CreatureLayers::frost_shell_silverfish, 0.25F),
        ANCIENT("ancient_cultist", CreatureLayers::ancient_cultist, 0.5F),
        ALTAR("altar_cultist", CreatureLayers::altar_cultist, 0.55F),
        ECHO("cultist_echo", CreatureLayers::cultist_echo, 0.35F),
        WARDEN("chain_warden", WardenModel::layer, 0.65F),
        BUTCHER("goat_hunter_butcher", CreatureLayers::goat_hunter_butcher, 0.6F),
        RUNE_BEETLE("rune_beetle", CreatureLayers::rune_beetle, 0.35F),
        LAMP_KEEPER("lamp_keeper", CreatureLayers::lamp_keeper, 0.35F),
        WRAITH("tormented_wraith", CreatureLayers::tormented_wraith, 0.25F);

        public final ModelLayerLocation layer;
        public final ResourceLocation texture;
        public final Supplier<LayerDefinition> geometry;
        public final float shadow;

        Rig(String name, Supplier<LayerDefinition> geometry, float shadow) {
            this.geometry = geometry;
            this.shadow = shadow;
            layer = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, name), "main");
            texture = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/" + name + ".png");
        }

        public boolean spectral() { return this == ECHO || this == WRAITH; }
    }

    private final Rig rig;
    private final ModelPart root;
    private float opacity;

    public CreatureModel(Rig rig, ModelPart root) {
        this.rig = rig;
        this.root = root;
    }

    @Override
    public void setupAnim(T mob, float walk, float stride, float age, float yaw, float pitch) {
        root.getAllParts().forEach(ModelPart::resetPose);
        opacity = 1;
        if (rig == Rig.FROST) {
            for (int i = 0; i < 7; i++) {
                float phase = age * 0.36F + walk * 0.6F - i * 0.85F;
                ModelPart segment = root.getChild("segment" + i);
                segment.x += Mth.sin(phase) * (0.22F + stride * 0.65F) * (1 + i * 0.12F);
                segment.yRot += Mth.cos(phase) * (0.12F + stride * 0.21F);
                segment.y += 0.09F * Mth.cos(phase * 2);
            }
            return;
        }
        ModelPart head = root.getChild("head");
        head.yRot += Mth.clamp(yaw, -48, 48) * Mth.DEG_TO_RAD;
        head.xRot += Mth.clamp(pitch, -28, 32) * Mth.DEG_TO_RAD * 0.7F;
        float step = Mth.cos(walk * 0.67F) * stride;
        float strike = Mth.sin(attackTime * Mth.PI);
        if (rig == Rig.RUNE_BEETLE) {
            for (int n = 0; n < 6; n++) {
                root.getChild("leg" + n).xRot = step * ((n % 2 == 0) ? 1.2F : -1.2F);
            }
            head.z -= strike;
            head.getChild("left").yRot -= 0.55F * strike;
            head.getChild("right").yRot += 0.55F * strike;
            root.getChild("shell").xRot = mob.onGround() ? 0 : -0.3F;
            return;
        }
        if (rig == Rig.LAMP_KEEPER) {
            root.getChild("left_leg").xRot = step;
            root.getChild("right_leg").xRot = -step;
            root.getChild("right_arm").xRot = -0.25F - step * 0.6F - strike * 1.7F;
            ModelPart arm = root.getChild("left_arm");
            arm.xRot = -0.85F + step * 0.18F;
            arm.getChild("lantern").xRot = -arm.xRot + step * 0.26F + 0.08F * Mth.sin(age * 0.12F);
            return;
        }
        if (rig == Rig.PEGASUS || rig == Rig.HOUND || rig == Rig.CHURCH) {
            float gait = step * (rig == Rig.HOUND ? 1.1F : 0.85F);
            root.getChild("front_left").xRot += gait;
            root.getChild("front_right").xRot -= gait;
            root.getChild("back_left").xRot -= gait;
            root.getChild("back_right").xRot += gait;
            root.getChild("tail").yRot += Mth.sin(age * 0.19F) * 0.24F;
            if (rig == Rig.PEGASUS) {
                float beat = mob.onGround() ? Mth.sin(age * 0.12F) * 0.12F + stride * 0.25F
                        : Mth.sin(age * 0.63F) * 0.73F + 0.34F;
                root.getChild("wing_left").zRot += beat;
                root.getChild("wing_right").zRot -= beat;
                root.getChild("neck").xRot += step * 0.05F;
                head.y += step * 0.45F;
            } else {
                head.z -= strike * 1.7F;
                head.xRot += strike * 0.26F;
                head.getChild("ear_left").xRot += Mth.sin(age * 0.26F) * 0.12F;
                head.getChild("ear_right").xRot -= Mth.cos(age * 0.22F) * 0.12F;
                if (!mob.onGround()) root.getChild("front_left").xRot = root.getChild("front_right").xRot = -0.96F;
            }
            return;
        }

        ModelPart right = root.getChild("arm_right");
        ModelPart left = root.getChild("arm_left");
        float breath = Mth.sin(age * 0.12F);
        right.xRot -= strike * 1.55F;
        if (rig.spectral()) {
            opacity = mob instanceof TormentedWraithEntity wraith ? (wraith.isManifested() ? 1 : 0.44F) : 0.72F;
            root.y -= 1.2F + breath * 0.85F;
            left.xRot += breath * 0.17F;
            right.xRot -= breath * 0.17F;
            for (int i = 0; i < 3; i++) {
                float flutter = Mth.sin(age * 0.18F + i) * 0.22F;
                root.getChild("rag_left" + i).xRot += flutter;
                root.getChild("rag_right" + i).xRot -= flutter;
            }
        } else {
            root.getChild("leg_left").xRot += step * 0.84F;
            root.getChild("leg_right").xRot -= step * 0.84F;
            right.xRot += step * 0.5F + breath * 0.05F;
            left.xRot -= step * 0.5F + breath * 0.05F;
            if (mob instanceof com.example.examplemod.relic.ChainWarden warden)
                WardenModel.animate(root, warden, age);
            if (mob instanceof GoatHunterButcherEntity butcher && butcher.chopWindup() > 0) {
                float remaining = butcher.chopWindup() - (age - mob.tickCount);
                float raise = Mth.clamp((Stage2Constants.BUTCHER_CHOP_WINDUP_TICKS - remaining) / 8, 0, 1);
                float drop = Mth.clamp(1 - remaining / 3, 0, 1);
                right.xRot = -0.2F - 2.04F * raise + 1.93F * drop * drop;
                right.zRot += 0.32F * raise;
                left.xRot -= 0.7F * raise;
                head.xRot -= 0.18F * raise;
            }
        }
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer vertices, int light, int overlay,
                               float red, float green, float blue, float alpha) {
        root.render(stack, vertices, light, overlay, red, green, blue, alpha * opacity);
    }
}
