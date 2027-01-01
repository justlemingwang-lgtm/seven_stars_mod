package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.disorder.Warform;
import com.example.examplemod.ember.RedDragon;
import com.example.examplemod.entity.AzureDragonEntity;
import com.example.examplemod.light.LightMob;
import com.example.examplemod.skill.SevenStarScrollHelper;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.stage2.QiDamageRules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.LivingEntity;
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
        ClientSkillStateData.set(java.util.Map.of(), java.util.Map.of(), java.util.Map.of());
    }

    @SubscribeEvent public static void boss(CustomizeGuiOverlayEvent.BossEventProgress event) {
        var data = ClientQiData.boss(event.getBossEvent().getId());
        if (data == null) return;
        qi(event.getGuiGraphics(), event.getX(), event.getY() + HEIGHT + 1, WIDTH, data.qi(), data.maxQi());
        event.setIncrement(event.getIncrement() + HEIGHT + 1);
    }

    private static Skill selectedSkill() {
        int slot = ClientSelectedSkillData.getSelectedSlot();
        if (slot < 0) return null;
        var scroll = ClientSelectedSkillData.findClientScroll();
        if (scroll.isEmpty()) return null;
        String entry = SevenStarScrollHelper.getSkill(scroll, slot);
        return entry.isBlank() ? null : ClientSelectedSkillData.skill(entry).orElse(null);
    }

    private static void rank(GuiGraphics g, int x, int y, int count) {
        for (int i = 0; i < 3; i++, x += 6) {
            g.fill(x, y, x + 5, y + 5, 0xd0181614);
            g.fill(x + 1, y + 1, x + 4, y + 4, i < count ? 0xffffbd43 : 0xff696969);
            g.fill(x + 1, y + 1, x + 4, y + 2, i < count ? 0xfffff0a8 : 0xff909090);
        }
    }

    private static void cooldown(GuiGraphics g, int x, int y, int width, float ready, int color) {
        g.fill(x, y, x + width, y + 4, 0xd0141414);
        g.fill(x + 1, y + 1, x + width - 1, y + 3, 0xff545454);
        int fill = (int) ((width - 2) * ready);
        if (fill > 0) g.fill(x + 1, y + 1, x + 1 + fill, y + 3, color);
    }

    static void player(GuiGraphics g, int width, int height, float partialTick) {
        var skill = selectedSkill();
        String defense = SkillManager.defenseSkillId(QiDamageRules.equipped(Minecraft.getInstance().player));
        int x = 6;
        // Leave room for the hotbar and an offhand slot at high GUI scales.
        int room = width / 2 - 91 - 32 - x - 19;
        int y = height - (room < 48 ? 68 : 20);
        if (skill != null) {
            rank(g, x, y - 6, skill.rank().ordinal() + 1);
            g.renderItem(skill.icon(), x, y);
            x += 19;
        }
        int length = room < 48 ? 81 : Math.min(81, room);
        qi(g, x, y + 3, length, ClientQiData.getSelfQi(), ClientQiData.getSelfMaxQi());
        // A single split strip. A missing slot leaves the full width to the other ability.
        int split = skill != null && !defense.isEmpty() ? (length - 1) / 2 : length;
        if (skill != null)
            cooldown(g, x, y + 10, split, ClientSkillStateData.recovery(skill.id(), partialTick), 0xffffc452);
        if (!defense.isEmpty())
            cooldown(g, x + length - split, y + 10, split, ClientSkillStateData.recovery(defense, partialTick), 0xff60de99);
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
