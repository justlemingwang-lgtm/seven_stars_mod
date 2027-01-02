package com.example.examplemod.client.gui;

import com.example.examplemod.client.ClientSkillData;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.RemoveSkillFromScrollPacket;
import com.example.examplemod.network.UnlockSkillPacket;
import com.example.examplemod.network.WriteSkillToScrollPacket;
import com.example.examplemod.skill.*;
import com.example.examplemod.client.ClientSelectedSkillData;
import com.example.examplemod.light.SunArt;
import com.example.examplemod.skill.impl.AzureDragonSkill;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import com.example.examplemod.skill.SevenStarScrollHelper.Source;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class SkillTreeScreen extends Screen {
    private final Source source;
    private Skill selectedSkill;
    private int selectedSlot, pageTier, left, top, span;
    private int revision;
    private List<String> slots = List.of();

    public SkillTreeScreen(Component title, Source source) {
        super(title);
        this.source = source;
    }

    @Override
    protected void init() {
        span = Math.min(422, width - 10);
        left = (width - span) / 2;
        top = (height - 218) / 2;
        rebuild();
    }

    @Override
    public void tick() {
        // Read the current stack, including server slot replacements and equipped scroll writes.
        if (revision != ClientSkillData.revision() || !slots.equals(currentSlots())) rebuild();
    }

    private List<String> currentSlots() {
        return minecraft.player == null ? List.of() : SevenStarScrollHelper.getSkills(source.get(minecraft.player));
    }

    private boolean unlocked(Skill skill) {
        return skill.unlocksSeries() ? ClientSkillData.isSeriesUnlocked(skill.series()) : ClientSkillData.isUnlocked(skill.id());
    }

    private void changePage(int delta) {
        int page = Math.max(0, Math.min(maxTier(), pageTier + delta));
        if (page == pageTier) return;
        pageTier = page;
        selectedSkill = null;
        rebuild();
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (delta != 0) changePage(delta > 0 ? -1 : 1);
        return true;
    }

    private void rebuild() {
        clearWidgets();
        slots = currentSlots();
        revision = ClientSkillData.revision();
        if (selectedSlot >= slots.size()) selectedSlot = 0;
        int i = 0;
        for (Skill skill : pageSkills()) {
            if (selectedSkill == null) selectedSkill = skill;
            Component name = skill.unlocksSeries()
                    ? SkillEntryHelper.seriesDisplayName(skill.series()) : ClientSelectedSkillData.luminous(skill.id()) ? SunArt.RAY.displayName() : skill.displayName();
            Component label = Component.literal(font.plainSubstrByWidth(name.getString(), 90))
                    .withStyle(unlocked(skill) ? net.minecraft.ChatFormatting.GREEN : net.minecraft.ChatFormatting.GRAY);
            addRenderableWidget(Button.builder(label, button -> {
                selectedSkill = skill;
                rebuild();
            }).tooltip(Tooltip.create(name)).bounds(left + 32, top + 33 + i * 26, 102, 20).build());
            i++;
        }
        addRenderableWidget(Button.builder(Component.literal("<"), b -> changePage(-1))
                .bounds(left + 8, top + 6, 18, 18).build()).active = pageTier > 0;
        addRenderableWidget(Button.builder(Component.literal(">"), b -> changePage(1))
                .bounds(left + 116, top + 6, 18, 18).build()).active = pageTier < maxTier();

        int action = (span - 24) / 3;
        boolean learned = selectedSkill != null && unlocked(selectedSkill);
        addRenderableWidget(Button.builder(Component.translatable("button.sevenstars.unlock"),
                b -> ModNetwork.CHANNEL.sendToServer(new UnlockSkillPacket(selectedSkill.id())))
                .bounds(left + 8, top + 189, action, 20).build()).active = selectedSkill != null && !learned;
        addRenderableWidget(Button.builder(Component.translatable("button.sevenstars.write"),
                b -> ModNetwork.CHANNEL.sendToServer(new WriteSkillToScrollPacket(source, selectedSlot, selectedSkill.id())))
                .bounds(left + 12 + action, top + 189, action, 20).build()).active = learned && selectedSkill != com.example.examplemod.balance.BalanceArt.GUARD && !slots.isEmpty();
        addRenderableWidget(Button.builder(Component.translatable("button.sevenstars.clear"),
                b -> ModNetwork.CHANNEL.sendToServer(new RemoveSkillFromScrollPacket(source, selectedSlot)))
                .bounds(left + 16 + 2 * action, top + 189, action, 20).build()).active =
                !slots.isEmpty() && !slots.get(selectedSlot).isBlank();

        for (int slot = 0; slot < slots.size(); slot++) {
            int cell = (span - 16) / slots.size();
            int index = slot;
            String id = slots.get(slot);
            Component name = id.isBlank() ? Component.translatable("screen.sevenstars.empty_slot") : ClientSelectedSkillData.luminous(id) ? SunArt.RAY.displayName() : SkillEntryHelper.displayName(id);
            String label = id.isBlank() ? "-" : font.plainSubstrByWidth(name.getString(), cell - 10);
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                selectedSlot = index;
                rebuild();
            }).tooltip(Tooltip.create(name)).bounds(left + 10 + slot * cell, top + 160, cell - 4, 20).build());
        }
    }

    static void frame(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, 0xff171621);
        g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xffb88a52);
        g.fill(x + 3, y + 3, x + w - 3, y + h - 3, 0xff293445);
        g.fill(x + 5, y + 5, x + w - 5, y + 26, 0xff172131);
        for (int dx : new int[]{1, w - 5}) {
            for (int dy : new int[]{1, h - 5}) g.fill(x + dx, y + dy, x + dx + 4, y + dy + 4, 0xffffd87b);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g);
        frame(g, left, top, span, 218);
        g.drawCenteredString(font, Component.translatable("screen.sevenstars.tier_page", pageTier), left + 71, top + 11, 0xffda8a);
        g.drawCenteredString(font, title, left + (span + 134) / 2, top + 11, 0xffefba);
        int i = 0;
        for (Skill skill : pageSkills()) {
            int y = top + 33 + i++ * 26;
            if (skill == selectedSkill) g.fill(left + 8, y - 2, left + 136, y + 22, 0xffa98043);
            g.renderItem(skill.icon(), left + 11, y + 2);
        }
        int x = left + 148, available = span - 162;
        g.fill(x - 6, top + 31, left + span - 8, top + 140, 0xff172131);
        Component hover = null;
        if (selectedSkill != null) {
            boolean sun = ClientSelectedSkillData.luminous(selectedSkill.id());
            boolean early = com.example.examplemod.skill.EarlyArt.find(selectedSkill.id(), SkillRank.MEDIUM) != null;
            boolean ranked = early || sun || selectedSkill.series() == SkillSeries.RED_DRAGON || selectedSkill instanceof AzureDragonSkill
                    || selectedSkill.series() == SkillSeries.EARTHQUAKE
                    || selectedSkill.series() == SkillSeries.BALANCE || selectedSkill.series() == SkillSeries.IRON_CHAIN;
            if (ranked) {
                g.drawString(font, early ? selectedSkill.displayName() : SkillEntryHelper.seriesDisplayName(sun ? SkillSeries.RADIANCE : selectedSkill.series()), x, top + 37, 0xffda8a);
                int row = top + 53;
                for (SkillRank rank : SkillRank.values()) {
                    Skill art = early ? (rank == SkillRank.NORMAL ? selectedSkill : com.example.examplemod.skill.EarlyArt.find(selectedSkill.id(), rank))
                            : sun ? SunArt.at(rank) : SkillRegistry.getBySeriesRank(selectedSkill.series(), rank).orElse(null);
                    if (art == null) continue;
                    g.renderItem(art.icon(), x, row);
                    String stats = art.qiCost() + " / " + String.format(java.util.Locale.ROOT, "%.1fs", art.cooldownTicks() / 20F);
                    int statX = x + available - font.width(stats);
                    g.drawString(font, fit(art.displayName(), statX - x - 24), x + 19, row + 4, 0xf2dbb9);
                    g.drawString(font, stats, statX, row + 4, 0x81e8ec);
                    if (mouseX >= x && mouseX < x + available && mouseY >= row && mouseY < row + 20)
                        hover = Component.empty().append(art.displayName()).append("\n").append(art.description());
                    row += 20;
                }
            } else {
                g.drawString(font, selectedSkill.displayName(), x, top + 37, 0xffda8a);
                g.drawString(font, Component.translatable("screen.sevenstars.skill_qi_cost", selectedSkill.qiCost()), x, top + 50, 0x81e8ec);
                g.drawString(font, Component.translatable("screen.sevenstars.skill_cooldown", selectedSkill.cooldownTicks()), x, top + 61, 0xb2c7e1);
                int y = top + 76;
                for (var line : font.split(selectedSkill.description(), available)) {
                    if (y > top + 103) break;
                    g.drawString(font, line, x, y, 0xe4e7ed);
                    y += 10;
                }
            }
            if (unlocked(selectedSkill)) {
                g.drawString(font, Component.translatable("screen.sevenstars.mastered"), x, top + 120, 0x99ebaa);
            } else if (selectedSkill == com.example.examplemod.disorder.Witchfire.ART) {
                g.drawString(font,fit(Component.translatable("message.sevenstars.fire_trial"),available),x,top+120,0xffda8a);
            } else if (selectedSkill.series() == SkillSeries.RED_DRAGON) {
                g.drawString(font,fit(Component.translatable("message.sevenstars.red_trial"), available),x,top+120,0xffda8a);
            } else if (selectedSkill.series() == SkillSeries.IRON_CHAIN) {
                g.drawString(font, Component.translatable("screen.sevenstars.chain_trial"), x, top + 120, 0xffda8a);
            } else {
                var costLabel = Component.translatable(selectedSkill instanceof AzureDragonSkill
                        ? "screen.sevenstars.azure_proof" : "screen.sevenstars.unlock_cost");
                var costs = selectedSkill.unlockCost();
                int iconX = x + available - 18 * costs.size();
                g.drawString(font, fit(costLabel, iconX - x - 3), x, top + 120, 0xffda8a);
                if (mouseY >= top + 116 && mouseY < top + 134 && mouseX >= x && mouseX < iconX) hover = costLabel;
                for (ItemStack cost : costs) {
                    g.renderItem(cost, iconX, top + 116);
                    if (mouseY >= top + 116 && mouseY < top + 134 && mouseX >= iconX && mouseX < iconX+16)
                        hover = cost.getHoverName();
                    iconX += 18;
                }
            }
            if (!ranked && mouseX >= x && mouseX < x + available && mouseY >= top + 76 && mouseY < top + 113)
                hover = selectedSkill.description();
        }
        if (!slots.isEmpty()) {
            int cell = (span - 16) / slots.size(), sx = left + 8 + selectedSlot * cell;
            g.fill(sx, top + 158, sx + cell, top + 182, 0xffffcf75);
            g.drawString(font, Component.translatable("screen.sevenstars.selected_slot", selectedSlot + 1),
                    left + 10, top + 145, 0xffda8a);
        }
        super.render(g, mouseX, mouseY, partial);
        if (hover != null) g.renderTooltip(font, font.split(hover, Math.min(width - 24, 210)), mouseX, mouseY);
    }

    private String fit(Component text, int limit) {
        String label = text.getString();
        return font.width(label) <= limit ? label : font.plainSubstrByWidth(label, Math.max(0, limit - font.width("…"))) + "…";
    }

    private List<Skill> pageSkills() {
        return SkillRegistry.all().stream().filter(s -> !(s instanceof com.example.examplemod.light.SunArt) && s.tier() == pageTier && s.rank() == SkillRank.NORMAL).toList();
    }

    private int maxTier() {
        return SkillRegistry.all().stream().mapToInt(Skill::tier).max().orElse(0);
    }

    @Override public boolean isPauseScreen() { return false; }
}
