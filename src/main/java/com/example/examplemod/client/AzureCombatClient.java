package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.event.AzureCombatEvents;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.skill.SkillRank;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraft.util.Mth;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class AzureCombatClient {
    @SubscribeEvent public static void move(MovementInputUpdateEvent event) {
        var player = event.getEntity();
        boolean staggered = ClientQiData.selfCollapseTicks() > 0;
        if (!staggered && !AzureEchoEntity.locked(player)) return;
        var input = event.getInput();
        input.left = input.right = input.up = input.down = input.jumping = input.shiftKeyDown = false;
        input.leftImpulse = input.forwardImpulse = 0;
        if (!staggered) player.setDeltaMovement(Vec3.ZERO);
        player.setSprinting(false);
    }

    @SubscribeEvent public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        var player = Minecraft.getInstance().player;
        if (player != null && (ClientQiData.selfCollapseTicks() > 0 || AzureEchoEntity.locked(player) || event.isAttack() && AzureCombatEvents.cannotAttack(player))) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent public static void camera(ViewportEvent.ComputeCameraAngles event) {
        var player = Minecraft.getInstance().player;
        if (player != null && player.hasEffect(ModEffects.INVERTED.get()) && event.getCamera().getEntity()==player) {
            event.setRoll(event.getRoll() + 180F);
        }
        if (player == null || !player.hasEffect(ModEffects.TREMBLING.get())) return;
        double t = player.tickCount + event.getPartialTick();
        event.setPitch(event.getPitch() + (float) (0.75 * Math.sin(2.45 * t)));
        event.setYaw(event.getYaw() + (float) (1.2 * Math.cos(1.82 * t)));
        event.setRoll(event.getRoll() + (float) (0.65 * Math.sin(1.4 * t)));
    }

    @SubscribeEvent public static void hands(RenderHandEvent event) {
        var player = Minecraft.getInstance().player;
        if (player != null && AzureEchoEntity.locked(player)) event.setCanceled(true);
    }

    public static float ascent(float age) {
        return Mth.clamp((age - AzureEchoEntity.SWEEP_TICKS) / AzureEchoEntity.ASCENT_TICKS, 0, 1);
    }

    public static double jump(float progress) {
        return 1.75 * 4 * progress * (1 - progress);
    }

    public static float swing(float age) {
        return Mth.clamp((age - AzureEchoEntity.SWING_START) / AzureEchoEntity.SWING_FRAMES, 0, 1);
    }

    public static float turnDegrees(float age) {
        float turn = Mth.clamp((age - AzureEchoEntity.SLASH_END) / (AzureEchoEntity.TURN_END - AzureEchoEntity.SLASH_END), 0, 1);
        return 180 * (turn * turn * (3 - 2 * turn) + swing(age));
    }

    // Rotate the visible body only. A full turn ends on the player's unmodified aiming direction.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void turn(RenderPlayerEvent.Pre event) {
        AzureEchoEntity echo = AzureEchoEntity.current(event.getEntity());
        if (echo == null || echo.rank() != SkillRank.MEDIUM) return;
        float age = echo.tickCount + event.getPartialTick();
        var pose = event.getPoseStack();
        if (age < AzureEchoEntity.SWEEP_TICKS) {
            pose.mulPose(Axis.YP.rotationDegrees(-turnDegrees(age)));
            float crouch = Mth.clamp((age - AzureEchoEntity.SLASH_END) / 6, 0, 1) * (1 - swing(age));
            pose.translate(0, -0.16 * crouch, 0);
            pose.mulPose(Axis.XP.rotationDegrees(12 * crouch));
            return;
        }
        if (!echo.transformed()) return;
        float t = ascent(age);
        if (t >= 0.65F) {
            event.setCanceled(true);
            return;
        }
        float size = Mth.clamp((0.65F - t) * 3, 0.02F, 1);
        pose.translate(0, jump(t) + 1 - size, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-28 * t));
        pose.scale(size, size, size);
    }
}
