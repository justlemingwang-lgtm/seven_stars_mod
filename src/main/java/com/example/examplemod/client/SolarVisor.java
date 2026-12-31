package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.SkillEffectEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.example.examplemod.workshop.Cultivation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import java.util.ArrayList;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class SolarVisor {
    private static final TagKey<Block> RARE = tier("rare"), UNCOMMON = tier("uncommon");
    private static final int RADIUS = 12;
    private record Ore(BlockPos pos, int color) {}
    private static final ArrayList<Ore> visible = new ArrayList<>();
    private static final java.util.Set<BlockPos> resonating = new java.util.HashSet<>();
    private static ClientLevel world;
    private static int delay;

    private static TagKey<Block> tier(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "visor/" + name));
    }
    private static boolean worn(Minecraft mc) {
        return mc.player != null && mc.level != null && !mc.player.isSpectator()
                && mc.player.getItemBySlot(EquipmentSlot.HEAD).is(Cultivation.VISOR.get());
    }
    @SubscribeEvent public static void scan(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (world != mc.level || mc.player == null) {
            visible.clear();
            resonating.clear();
            world = mc.level;
            delay = 0;
        }
        if (world == null || mc.player == null) return;
        BlockPos center = mc.player.blockPosition();
        // A pulse announces its own block. No ore scan is needed without a visor.
        if (world.getGameTime() % 3 == 0) {
            for (var wave : world.getEntitiesOfClass(SkillEffectEntity.class,mc.player.getBoundingBox().inflate(24),
                    e -> e.art() == SkillEffectEntity.Art.ECHO)) resonating.add(wave.blockPosition());
            resonating.removeIf(pos -> {
                if (!world.hasChunkAt(pos) || pos.distSqr(center) > 24*24) return true;
                var s = world.getBlockState(pos);
                return !s.is(Cultivation.ECHO_ORE.get()) || !s.getValue(BlockStateProperties.LIT);
            });
        }
        if (!worn(mc)) { visible.clear(); delay=0; return; }
        if (delay-- > 0) return;
        delay = 9;
        visible.clear();
        BlockPos c = mc.player.blockPosition();
        for (var p : BlockPos.betweenClosed(c.offset(-RADIUS,-RADIUS,-RADIUS), c.offset(RADIUS,RADIUS,RADIUS))) {
            if (c.distSqr(p) > RADIUS*RADIUS || !world.hasChunkAt(p)) continue;
            var s = world.getBlockState(p);
            if (s.is(Tags.Blocks.ORES) || s.is(RARE) || s.is(UNCOMMON))
                visible.add(new Ore(p.immutable(), s.is(RARE) ? 0xff58dc : s.is(UNCOMMON) ? 0xffc137 : 0x5ee7ff));
        }
    }

    @SubscribeEvent public static void outlines(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || world == null
                || world != Minecraft.getInstance().level || visible.isEmpty() && resonating.isEmpty()) return;
        var cam = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        var old = RenderSystem.getShader();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            var b = Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.DEBUG_LINES, DefaultVertexFormat.POSITION_COLOR);
            var outlines = new ArrayList<Ore>(visible.size()+resonating.size());
            if (worn(Minecraft.getInstance())) for (var ore : visible)
                if (!resonating.contains(ore.pos)) outlines.add(ore);
            for (var pos : resonating) outlines.add(new Ore(pos, 0x70ffcf));
            for (var ore : outlines) {
                float x = (float)(ore.pos.getX()-cam.x), y = (float)(ore.pos.getY()-cam.y), z = (float)(ore.pos.getZ()-cam.z);
                for (int axis = 1; axis <= 4; axis <<= 1) {
                    for (int v = 0; v < 8; v++) if ((v & axis) == 0) {
                        corner(b,pose,x,y,z,v,ore.color);
                        corner(b,pose,x,y,z,v|axis,ore.color);
                    }
                }
            }
            BufferUploader.drawWithShader(b.end());
        } finally {
            RenderSystem.setShader(() -> old);
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }
    private static void corner(BufferBuilder b, Matrix4f pose, float x, float y, float z, int corner, int color) {
        b.vertex(pose,x+(corner&1),y+((corner>>1)&1),z+((corner>>2)&1))
                .color(color>>16,(color>>8)&255,color&255,195).endVertex();
    }
}
