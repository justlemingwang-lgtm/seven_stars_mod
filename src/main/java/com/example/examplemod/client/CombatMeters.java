package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.disorder.Warform;
import com.example.examplemod.ember.RedDragon;
import com.example.examplemod.entity.AzureDragonEntity;
import com.example.examplemod.light.LightMob;
import com.example.examplemod.skill.SevenStarScrollHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.CustomizeGuiOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class CombatMeters {
    private static final ResourceLocation BARS = ResourceLocation.fromNamespaceAndPath("minecraft", "textures/gui/bars.png");
    private static final int WIDTH = 182, HEIGHT = 5;
    private static final int WHITE = BossEvent.BossBarColor.WHITE.ordinal() * HEIGHT * 2;

    // Short bars keep both ends of the vanilla sprite at their original pixel size.
    private static void strip(GuiGraphics g, int x, int y, int width, int length, int v) {
        int left = Math.min(length, width / 2);
        if (left > 0) g.blit(BARS, x, y, 0, v, left, HEIGHT);
        if (length > left) g.blit(BARS, x + left, y, WIDTH - width + left, v, length - left, HEIGHT);
    }

    private static void qi(GuiGraphics g, int x, int y, int width, int value, int max) {
        int full = Math.round(width * Mth.clamp((float) value / Math.max(1, max), 0, 1));
        strip(g, x, y, width, width, WHITE);
        if (full == 0) return;
        g.setColor(.23f, .73f, 1f, 1f);
        strip(g, x, y, width, full, WHITE + HEIGHT);
        g.setColor(1f, 1f, 1f, 1f);
    }

    @SubscribeEvent public static void disconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientQiData.clearBosses();
        ClientQiData.clearTarget();
    }

    @SubscribeEvent public static void boss(CustomizeGuiOverlayEvent.BossEventProgress event) {
        var data = ClientQiData.boss(event.getBossEvent().getId());
        if (data == null) return;
        qi(event.getGuiGraphics(), event.getX(), event.getY() + HEIGHT + 1, WIDTH, data.qi(), data.maxQi());
        event.setIncrement(event.getIncrement() + HEIGHT + 1);
    }

    private static ItemStack selectedIcon() {
        int slot = ClientSelectedSkillData.getSelectedSlot();
        if (slot < 0) return ItemStack.EMPTY;
        var scroll = ClientSelectedSkillData.findClientScroll();
        if (scroll.isEmpty()) return ItemStack.EMPTY;
        String entry = SevenStarScrollHelper.getSkill(scroll, slot);
        if (entry.isBlank()) return ItemStack.EMPTY;
        return ClientSelectedSkillData.skill(entry).map(skill -> skill.icon()).orElse(ItemStack.EMPTY);
    }

    static void player(GuiGraphics g, int width, int height) {
        var icon = selectedIcon();
        int x = 6;
        // Leave room for the hotbar and an offhand slot at high GUI scales.
        int room = width / 2 - 91 - 32 - x - 19;
        int y = height - (room < 48 ? 68 : 20);
        if (!icon.isEmpty()) {
            g.renderItem(icon, x, y);
            x += 19;
        }
        qi(g, x, y + 6, room < 48 ? 81 : Math.min(81, room),
                ClientQiData.getSelfQi(), ClientQiData.getSelfMaxQi());
    }

    static void target(GuiGraphics g, Minecraft mc, int width, int height) {
        if (!(mc.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof LivingEntity target)
                || !ClientQiData.hasTarget(target.getId())) return;
        // A boss already has its own bar. The executioner has no visible Qi at all.
        if (target instanceof Warform || target instanceof AzureDragonEntity || target instanceof RedDragon
                || target instanceof LightMob light && light.boss()) return;
        qi(g, width / 2 - 20, height / 2 + 12, 40,
                ClientQiData.getTargetQi(), ClientQiData.getTargetMaxQi());
    }
}
