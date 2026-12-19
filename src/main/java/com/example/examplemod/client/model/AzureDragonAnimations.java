package com.example.examplemod.client.model;

import com.example.examplemod.entity.AzureDragonEntity;
import com.example.examplemod.stage3.AzureDragonPose;
import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Resolve the animated joints once, including the ones below the jaw and wrists. */
final class AzureDragonAnimations {
    private record Binding(ModelPart part, AzureDragonPose.Bone bone, boolean relative) {
        void apply() {
            part.resetPose();
            if (relative) {
                part.xRot += bone.pitch;
                part.yRot += bone.yaw;
                part.zRot += bone.roll;
                part.visible = bone.length > 0.001F;
                part.xScale = part.yScale = part.zScale = bone.length;
            } else {
                part.setPos(bone.x, bone.y, bone.z);
                part.setRotation(bone.pitch, bone.yaw, bone.roll);
                part.zScale = bone.length;
            }
        }
    }

    private final AzureDragonPose pose = new AzureDragonPose();
    private final List<Binding> bindings = new ArrayList<>();

    AzureDragonAnimations(ModelPart root) {
        bind(root, pose.spine, false);
        bind(root, pose.joints, true);
    }

    private void bind(ModelPart root, Map<String, AzureDragonPose.Bone> bones, boolean relative) {
        bones.forEach((name, bone) -> {
            ModelPart parent = root.getAllParts().filter(p -> p.hasChild(name)).findFirst()
                    .orElseThrow(() -> new IllegalStateException("Missing azure dragon bone " + name));
            bindings.add(new Binding(parent.getChild(name), bone, relative));
        });
    }

    void echo(com.example.examplemod.stage3.AzureDragonAttackType type, float tick, float age, float pitch) {
        pose.update(type, tick, 2, age, 0, Math.toRadians(pitch), true, 20);
        for (Binding binding : bindings) binding.apply();
    }

    void apply(AzureDragonEntity dragon, float age, float stride) {
        pose.update(dragon.getAttackType(), dragon.getAttackTick() + age - dragon.tickCount,
                dragon.getPhase(), age, Math.min(1, stride), Math.toRadians(dragon.attackPitch()), dragon.onGround(), dragon.getTailHitTick());
        for (Binding binding : bindings) binding.apply();
    }
}
