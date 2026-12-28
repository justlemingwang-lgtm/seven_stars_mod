package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.skill.SevenStarScrollHelper;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.SkillEntryHelper;
import com.example.examplemod.skill.SkillRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class SkillWheelOverlay {
    private static final IGuiOverlay OVERLAY = SkillWheelOverlay::render;
    private static boolean active;
    private static double anchorMouseX;
    private static double anchorMouseY;
    private static int hoveredSlot = -1;
    private static boolean scrolled;

    public static void cancel() {
        active = false;
        hoveredSlot = -1;
        scrolled = false;
    }

    public static void scroll(double delta) {
        List<String> skills = SevenStarScrollHelper.getSkills(ClientSelectedSkillData.findClientScroll());
        if (!active || skills.isEmpty() || delta == 0) return;
        int step = delta > 0 ? -1 : 1;
        int slot = hoveredSlot >= 0 ? hoveredSlot : ClientSelectedSkillData.getSelectedSlot();
        if (slot < 0 || slot >= skills.size()) slot = step > 0 ? -1 : 0;
        for (int i = 0; i < skills.size(); i++) {
            slot = Math.floorMod(slot + step, skills.size());
            if (!skills.get(slot).isBlank()) {
                hoveredSlot = slot;
                scrolled = true;
                anchorMouseX = scaledMouseX(Minecraft.getInstance());
                anchorMouseY = scaledMouseY(Minecraft.getInstance());
                break;
            }
        }
    }

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("skill_wheel", OVERLAY);
    }

    public static void begin() {
        Minecraft minecraft = Minecraft.getInstance();
        active = true;
        scrolled = false;
        hoveredSlot = -1;
        anchorMouseX = scaledMouseX(minecraft);
        anchorMouseY = scaledMouseY(minecraft);
    }

    public static void update() {
        if (!active) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack scroll = ClientSelectedSkillData.findClientScroll();
        List<String> skills = SevenStarScrollHelper.getSkills(scroll);
        if (skills.isEmpty()) {
            hoveredSlot = -1;
            return;
        }
        double dx = scaledMouseX(minecraft) - anchorMouseX;
        double dy = scaledMouseY(minecraft) - anchorMouseY;
        double distance = Math.sqrt(dx * dx + dy * dy);
        if (scrolled && distance < 14.0D) return;
        scrolled = false;
        if (distance < 14.0D) {
            hoveredSlot = -1;
            return;
        }
        double angle = Math.atan2(dy, dx) + Math.PI / 2.0D;
        if (angle < 0.0D) {
            angle += Math.PI * 2.0D;
        }
        hoveredSlot = Math.floorMod((int) Math.floor((angle + Math.PI / skills.size()) / (Math.PI * 2.0D / skills.size())), skills.size());
    }

    public static void finish() {
        if (!active) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && hoveredSlot >= 0) {
            ItemStack scroll = ClientSelectedSkillData.findClientScroll();
            String skillId = SevenStarScrollHelper.getSkill(scroll, hoveredSlot);
            if (skillId.isBlank()) {
                minecraft.player.displayClientMessage(Component.translatable("message.sevenstars.skill_slot_empty"), true);
            } else {
                ClientSelectedSkillData.setSelectedSlot(hoveredSlot);
                Component name = ClientSelectedSkillData.displayName(skillId);
                minecraft.player.displayClientMessage(Component.translatable("message.sevenstars.selected_spell", name), true);
            }
        }
        active = false;
        hoveredSlot = -1;
    }

    public static boolean isActive() {
        return active;
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        if (!active) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        ItemStack scroll = ClientSelectedSkillData.findClientScroll();
        List<String> skills = SevenStarScrollHelper.getSkills(scroll);
        if (minecraft.player == null || skills.isEmpty()) {
            return;
        }

        int centerX = screenWidth / 2;
        int centerY = screenHeight / 2;
        int radius = Math.min(88, Math.min(screenWidth, screenHeight) / 2 - 26);
        int cell = skills.size() > 6 ? 36 : 46;
        drawCircleOutline(graphics, centerX, centerY, radius, 0xCCB88A52);
        graphics.fill(centerX - 46, centerY - 19, centerX + 46, centerY + 19, 0xe6172131);
        drawSlotOutline(graphics, centerX, centerY, 92, 38, 0xffb88a52);
        int focus = hoveredSlot >= 0 ? hoveredSlot : ClientSelectedSkillData.getSelectedSlot();
        if (focus >= 0 && focus < skills.size() && !skills.get(focus).isBlank()) {
            String entry = skills.get(focus);
            graphics.drawCenteredString(minecraft.font, minecraft.font.plainSubstrByWidth(
                    ClientSelectedSkillData.displayName(entry).getString(), 86), centerX, centerY - 12, 0xffda8a);
            Skill skill = SkillEntryHelper.parseSeriesEntry(entry)
                    .flatMap(series -> SkillRegistry.getBySeriesRank(series, ClientSelectedSkillData.rankFor(series)))
                    .or(() -> SkillRegistry.get(ClientSelectedSkillData.resolved(entry))).orElse(null);
            if (skill != null) {
                int cd = ClientSkillStateData.getCooldownTicks(skill.id());
                Component info = cd > 0 ? Component.literal(String.format(java.util.Locale.ROOT, "%.1f s", cd / 20F))
                        : Component.translatable("screen.sevenstars.skill_qi_cost", skill.qiCost());
                graphics.drawCenteredString(minecraft.font, info, centerX, centerY + 3, cd > 0 ? 0xff9966 : 0x81e8ec);
            }
        } else {
            graphics.drawCenteredString(minecraft.font, Component.translatable("screen.sevenstars.wheel_hint"), centerX, centerY - 4, 0xffda8a);
        }
        for (int slot = 0; slot < skills.size(); slot++) {
            double angle = -Math.PI / 2 + slot * (Math.PI * 2 / skills.size());
            int x = centerX + (int) Math.round(Math.cos(angle) * radius);
            int y = centerY + (int) Math.round(Math.sin(angle) * radius);
            boolean hovered = slot == focus;
            graphics.fill(x - cell / 2, y - 18, x + cell / 2, y + 18, hovered ? 0xf248433a : 0xe6172131);
            drawSlotOutline(graphics, x, y, cell, 36, hovered ? 0xffffd87b : 0xff6c8798);
            String id = skills.get(slot);
            if (id.isBlank()) {
                graphics.drawCenteredString(minecraft.font, Integer.toString(slot + 1), x, y - 4, 0x8090a1);
                continue;
            }
            SkillEntryHelper.parseSeriesEntry(id)
                    .flatMap(series -> SkillRegistry.getBySeriesRank(series, ClientSelectedSkillData.rankFor(series)))
                    .or(() -> SkillRegistry.get(ClientSelectedSkillData.resolved(id))).ifPresent(skill -> graphics.renderItem(skill.icon(), x - 8, y - 14));
            graphics.drawCenteredString(minecraft.font, minecraft.font.plainSubstrByWidth(
                    ClientSelectedSkillData.displayName(id).getString(), cell - 4), x, y + 5, hovered ? 0xffda8a : 0xd7e4ec);
        }
    }

    private static void drawCircleOutline(GuiGraphics graphics, int centerX, int centerY, int radius, int color) {
        int previousX = centerX + radius;
        int previousY = centerY;
        for (int degree = 3; degree <= 360; degree += 3) {
            double radians = Math.toRadians(degree);
            int x = centerX + (int) Math.round(Math.cos(radians) * radius);
            int y = centerY + (int) Math.round(Math.sin(radians) * radius);
            drawLine(graphics, previousX, previousY, x, y, color);
            previousX = x;
            previousY = y;
        }
    }

    private static void drawSlotOutline(GuiGraphics graphics, int centerX, int centerY, int width, int height, int color) {
        int left = centerX - width / 2;
        int top = centerY - height / 2;
        int right = left + width;
        int bottom = top + height;
        graphics.fill(left, top, right, top + 1, color);
        graphics.fill(left, bottom - 1, right, bottom, color);
        graphics.fill(left, top, left + 1, bottom, color);
        graphics.fill(right - 1, top, right, bottom, color);
    }

    private static void drawLine(GuiGraphics graphics, int x1, int y1, int x2, int y2, int color) {
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        int steps = Math.max(dx, dy);
        if (steps == 0) {
            graphics.fill(x1, y1, x1 + 1, y1 + 1, color);
            return;
        }
        for (int i = 0; i <= steps; i++) {
            int x = x1 + (x2 - x1) * i / steps;
            int y = y1 + (y2 - y1) * i / steps;
            graphics.fill(x, y, x + 1, y + 1, color);
        }
    }

    private static double scaledMouseX(Minecraft minecraft) {
        return minecraft.mouseHandler.xpos() * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth();
    }

    private static double scaledMouseY(Minecraft minecraft) {
        return minecraft.mouseHandler.ypos() * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight();
    }
}
