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
import net.minecraft.network.chat.contents.TranslatableContents;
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
        var bar = event.getBossEvent();
        var data = ClientQiData.boss(bar.getId());
        String key = bar.getName().getContents() instanceof TranslatableContents t ? t.getKey() : "";
        int part = switch (key) {
            case "boss.sevenstars.fourfold.0" -> 0;
            case "boss.sevenstars.fourfold.1" -> 1;
            case "boss.sevenstars.fourfold.2" -> 2;
            case "boss.sevenstars.fourfold.3" -> 3;
            default -> -1;
        };
        if (data == null && part < 0 && !key.equals("entity.sevenstars.flame_incarnate")) return;
        var g = event.getGuiGraphics();
        int width = part < 0 ? WIDTH : Math.min(122, g.guiWidth() / 2 - 25);
        int x = g.guiWidth() / 2 - width / 2;
        int y = event.getY();
        // Each pair is sent in one ordered group by the helm. Only the right bar advances the row.
        if (part >= 0) x = g.guiWidth() / 2 + ((part & 1) == 0 ? -width - 12 : 12);
        boolean down = part >= 0 && bar.getColor() == BossEvent.BossBarColor.PURPLE;
        boolean gold = bar.getColor() == BossEvent.BossBarColor.YELLOW;
        int accent = down ? 0xff706e74 : gold ? 0xffffbd49 : 0xffb8d9df;
        int light = down ? 0xff999598 : gold ? 0xffffed9d : 0xfff5ffff;
        int health = down ? 0 : Math.round(width * Mth.clamp(bar.getProgress(), 0, 1));
        int ink = 0xff241d24;
        g.fill(x-2,y-1,x+width+2,y+6,ink);
        g.fill(x,y,x+width,y+5,down ? 0xff37353c : 0xff553c3e);
        if (health > 0) {
            g.fill(x,y,x+health,y+5,gold ? 0xffc47829 : 0xff8698a8);
            g.fill(x,y,x+health,y+4,accent);
            g.fill(x,y,x+health,y+2,light);
        }
        for (int i=1; i<4; i++) {
            int u = x+width*i/4;
            g.fill(u,y+2,u+1,y+5,0x83251c22);
        }
        if (data != null) {
            int q = down ? 0 : Math.round(width * Mth.clamp(data.qi()/(float)Math.max(1,data.maxQi()),0,1));
            g.fill(x-1,y+6,x+width+1,y+10,ink);
            g.fill(x,y+6,x+width,y+9,0xff2f4057);
            if (q>0) {
                g.fill(x,y+6,x+q,y+9,0xff227ae3);
                g.fill(x,y+6,x+q,y+7,0xff74dfff);
            }
        }
        cap(g,x-4,y+2,accent,light);
        cap(g,x+width+3,y+2,accent,light);
        var font = Minecraft.getInstance().font;
        g.drawCenteredString(font,bar.getName(),x+width/2,y-10,light);
        event.setCanceled(true);
        event.setIncrement(part >= 0 && (part & 1)==0 ? 0 : data == null ? 20 : 24);
    }

    private static void cap(GuiGraphics g,int x,int y,int rim,int center) {
        for (int v=-4; v<=4; v++) {
            int r=4-Math.abs(v);
            g.fill(x-r,y+v,x+r+1,y+v+1,0xff241d24);
            if (r>0) g.fill(x-r+1,y+v,x+r,y+v+1,rim);
            if (r>1) g.fill(x-r+2,y+v,x+r-1,y+v+1,0xff4b3941);
        }
        g.fill(x-1,y,x+2,y+1,center);
        g.fill(x,y-1,x+1,y+2,center);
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
