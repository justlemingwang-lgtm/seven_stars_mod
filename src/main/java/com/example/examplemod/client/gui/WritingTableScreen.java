package com.example.examplemod.client.gui;

import com.example.examplemod.client.ClientSkillData;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.WriteScrollPacket;
import com.example.examplemod.skill.SpellScrollRecipes;
import com.example.examplemod.skill.SkillTierManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class WritingTableScreen extends Screen {
    private static final int IMAGE_WIDTH = 296;
    private static final int IMAGE_HEIGHT = 214;
    private final BlockPos tablePos;
    private final List<SpellScrollRecipes.Recipe> allRecipes = new ArrayList<>(SpellScrollRecipes.all());
    private SpellScrollRecipes.Recipe selected;
    private Button previousPageButton;
    private Button nextPageButton;
    private Button writeButton;
    private int leftPos;
    private int topPos;
    private int pageTier;

    public WritingTableScreen(BlockPos tablePos) {
        super(Component.translatable("screen.sevenstars.writing_table"));
        this.tablePos = tablePos;
        List<SpellScrollRecipes.Recipe> recipes = pageRecipes();
        if (!recipes.isEmpty()) {
            selected = recipes.get(0);
        }
    }

    @Override
    protected void init() {
        clearWidgets();
        leftPos = (width - IMAGE_WIDTH) / 2;
        topPos = (height - IMAGE_HEIGHT) / 2;
        previousPageButton = addRenderableWidget(Button.builder(Component.literal("<"), button -> {
            if (pageTier > 0) {
                pageTier = pageTier == 5 ? 3 : pageTier - 1;
                selectFirstOnPage();
                init();
            }
        }).bounds(leftPos + 14, topPos + 174, 20, 20).build());
        nextPageButton = addRenderableWidget(Button.builder(Component.literal(">"), button -> {
            if (canTurnToNextPage()) {
                pageTier = pageTier == 3 ? 5 : pageTier + 1;
                selectFirstOnPage();
                init();
            }
        }).bounds(leftPos + 56, topPos + 174, 20, 20).build());
        writeButton = addRenderableWidget(Button.builder(Component.translatable("button.sevenstars.write_scroll"), button -> {
            if (selected != null) {
                ModNetwork.CHANNEL.sendToServer(new WriteScrollPacket(selected.skillId(), tablePos));
            }
        }).bounds(leftPos + 182, topPos + 174, 102, 20).build());
        updateButtonState();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        renderPanel(graphics);
        graphics.drawString(font, title, leftPos + 8, topPos + 11, 0xffda8a, false);
        graphics.drawString(font, Component.translatable("screen.sevenstars.tier_page", pageTier), leftPos + 12, topPos + 36, 0xffda8a, false);
        updateButtonState();
        renderRecipeSlots(graphics, mouseX, mouseY);
        renderOutputAndMaterials(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        List<SpellScrollRecipes.Recipe> recipes = pageRecipes();
        for (int i = 0; i < recipes.size(); i++) {
            int slotX = leftPos + 16 + (i % 2) * 34;
            int slotY = topPos + 62 + (i / 2) * 33;
            if (mouseX >= slotX && mouseX < slotX + 22 && mouseY >= slotY && mouseY < slotY + 22) {
                selected = recipes.get(i);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void renderPanel(GuiGraphics graphics) {
        SkillTreeScreen.frame(graphics, leftPos, topPos, IMAGE_WIDTH, IMAGE_HEIGHT);
        graphics.fill(leftPos + 8, topPos + 30, leftPos + 84, topPos + 166, 0xff172131);
        graphics.fill(leftPos + 90, topPos + 30, leftPos + 288, topPos + 166, 0xff172131);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        if (delta > 0 && pageTier > 0) pageTier = pageTier == 5 ? 3 : pageTier - 1;
        else if (delta < 0 && canTurnToNextPage()) pageTier = pageTier == 3 ? 5 : pageTier + 1;
        else return true;
        selectFirstOnPage();
        updateButtonState();
        return true;
    }

    private void renderRecipeSlots(GuiGraphics graphics, int mouseX, int mouseY) {
        List<SpellScrollRecipes.Recipe> recipes = pageRecipes();
        for (int i = 0; i < recipes.size(); i++) {
            SpellScrollRecipes.Recipe recipe = recipes.get(i);
            int slotX = leftPos + 16 + (i % 2) * 34;
            int slotY = topPos + 62 + (i / 2) * 33;
            boolean isSelected = recipe == selected;
            boolean locked = isLocked(recipe);
            boolean mastered = recipe.unlocksSeries() ? ClientSkillData.isSeriesUnlocked(recipe.series()) : ClientSkillData.isUnlocked(recipe.skillId());
            int border = isSelected ? 0xFFFFE080 : locked || mastered ? 0xFF777777 : 0xFF555555;
            graphics.fill(slotX - 2, slotY - 2, slotX + 24, slotY + 24, border);
            graphics.fill(slotX, slotY, slotX + 22, slotY + 22, locked || mastered ? 0xFF777777 : 0xFF8B8B8B);
            graphics.fill(slotX + 2, slotY + 2, slotX + 20, slotY + 20, locked || mastered ? 0xFFB0B0B0 : 0xFFEFEFEF);
            graphics.renderItem(recipe.output(), slotX + 3, slotY + 3);
            if (locked) {
                graphics.drawCenteredString(font, Component.literal("X"), slotX + 11, slotY + 7, 0xCC3030);
            } else if (mastered) {
                graphics.drawCenteredString(font, Component.literal("+"), slotX + 11, slotY + 7, 0x309030);
            }
            if (mouseX >= slotX && mouseX < slotX + 22 && mouseY >= slotY && mouseY < slotY + 22) {
                graphics.renderTooltip(font, recipe.displayName(), mouseX, mouseY);
            }
        }
    }

    private void renderOutputAndMaterials(GuiGraphics graphics) {
        if (selected == null) return;
        int x = leftPos + 98;
        graphics.renderItem(selected.output(), x, topPos + 35);
        graphics.drawString(font, font.plainSubstrByWidth(selected.displayName().getString(), 125),
                x + 22, topPos + 39, 0xffda8a);
        graphics.drawString(font, "×" + count(selected.output()), leftPos + 256, topPos + 39, 0x81e8ec);
        boolean mastered = selected.unlocksSeries() ? ClientSkillData.isSeriesUnlocked(selected.series())
                : ClientSkillData.isUnlocked(selected.skillId());
        graphics.drawString(font, Component.translatable(mastered ? "screen.sevenstars.mastered"
                : "screen.sevenstars.required_materials"), x, topPos + 55, mastered ? 0x91e3af : 0xb2c7e1);
        if (selected.series() == com.example.examplemod.skill.SkillSeries.AZURE_DRAGON) {
            graphics.drawWordWrap(font, selected.unlockRequirementText(), x, topPos + 115, 180, 0xffda8a);
        }
        int y = topPos + 68;
        for (ItemStack cost : selected.cost()) {
            int owned = count(cost);
            graphics.renderItem(cost, x, y);
            graphics.drawString(font, font.plainSubstrByWidth(cost.getHoverName().getString(), 112),
                    x + 20, y + 4, 0xe4e7ed);
            String amount = owned + " / " + cost.getCount();
            graphics.drawString(font, amount, leftPos + 281 - font.width(amount), y + 4,
                    owned >= cost.getCount() ? 0x91e3af : 0xff9279);
            y += 19;
        }
        if (!canTurnToNextPage() && pageTier < maxTier()) {
            graphics.drawCenteredString(font, Component.translatable("screen.sevenstars.need_master_page"),
                    leftPos + IMAGE_WIDTH / 2, topPos + 198, 0xffb37b);
        }
    }

    private int count(ItemStack target) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }
        return minecraft.player.getInventory().countItem(target.getItem());
    }

    private boolean isLocked(SpellScrollRecipes.Recipe recipe) {
        return !SkillTierManager.canAccessTier(ClientSkillData.getUnlockedSkills(), recipe.requiredTier());
    }

    private List<SpellScrollRecipes.Recipe> pageRecipes() {
        return allRecipes.stream().filter(recipe -> recipe.tier() == pageTier).toList();
    }

    private void selectFirstOnPage() {
        List<SpellScrollRecipes.Recipe> recipes = pageRecipes();
        selected = recipes.isEmpty() ? null : recipes.get(0);
    }

    private boolean canTurnToNextPage() {
        return pageTier < maxTier() && (isPageMastered(pageTier) || count(new ItemStack(com.example.examplemod.balance.Road.SEAL.get())) > 0 || ClientSkillData.isSeriesUnlocked(com.example.examplemod.skill.SkillSeries.IRON_CHAIN));
    }

    private boolean isPageMastered(int tier) {
        List<SpellScrollRecipes.Recipe> recipes = allRecipes.stream().filter(recipe -> recipe.tier() == tier).toList();
        if (recipes.isEmpty()) {
            return true;
        }
        for (SpellScrollRecipes.Recipe recipe : recipes) {
            boolean mastered = recipe.unlocksSeries() ? ClientSkillData.isSeriesUnlocked(recipe.series()) : ClientSkillData.isUnlocked(recipe.skillId());
            if (!mastered) {
                return false;
            }
        }
        return true;
    }

    private int maxTier() {
        return allRecipes.stream().mapToInt(SpellScrollRecipes.Recipe::tier).max().orElse(0);
    }

    private void updateButtonState() {
        if (previousPageButton != null) {
            previousPageButton.active = pageTier > 0;
        }
        if (nextPageButton != null) {
            nextPageButton.active = canTurnToNextPage();
        }
        if (writeButton != null) {
            writeButton.active = selected != null && !isLocked(selected)
                    && selected.cost().stream().allMatch(cost -> count(cost) >= cost.getCount())
                    && (selected.tier() == 5 || !(selected.unlocksSeries() ? ClientSkillData.isSeriesUnlocked(selected.series()) : ClientSkillData.isUnlocked(selected.skillId())));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
