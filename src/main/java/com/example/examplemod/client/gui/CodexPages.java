package com.example.examplemod.client.gui;

import com.example.examplemod.client.ClientCodexData;
import com.example.examplemod.client.SkillKeyMappings;
import com.example.examplemod.codex.CodexIndex;
import com.example.examplemod.codex.CodexIndex.Chapter;
import com.example.examplemod.codex.CodexIndex.Entry;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SpellScrollRecipes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.registries.ForgeRegistries;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

final class CodexPages {
    static final int LINE = 11;
    static final int GRID = 61;
    static final int STRIP = 25;

    record Diagram(List<ItemStack> cells, int columns, ItemStack result) {
        int height() { return cells.size() > columns ? GRID : STRIP; }
    }

    record Page(String topic, String heading, String subheading, List<FormattedCharSequence> lines, Diagram diagram,
                String searchable, boolean continuation) {}
    record Section(String stage, String title, ItemStack icon, boolean locked, List<Page> pages) {}

    private final Font font;
    private final ClientLevel level;
    private final int width;
    private final int height;

    CodexPages(Font font, ClientLevel level, int width, int height) {
        this.font = font;
        this.level = level;
        this.width = width;
        this.height = height;
    }

    static String tr(String suffix, Object... args) {
        return Component.translatable("codex.sevenstars." + suffix, args).getString();
    }

    private static ResourceLocation key(String path) {
        return ResourceLocation.fromNamespaceAndPath("sevenstars", path);
    }

    List<Section> build() {
        List<Section> sections = new ArrayList<>();
        boolean sealed = false;
        for (Chapter chapter : CodexIndex.CHAPTERS) {
            boolean locked = !ClientCodexData.isUnlocked(chapter.unlockKey());
            // All dragon and relic entries share the original scale discovery flag.
            if (locked && sealed) continue;
            List<Page> pages = new ArrayList<>();
            if (locked) {
                sealed = true;
                add(pages, tr("locked"), "", tr("locked.body"), null);
            } else {
                for (Entry entry : chapter.entries()) {
                    switch (entry.kind()) {
                        case TOPIC -> topic(pages, entry.id());
                        case SKILL -> skill(pages, entry.id());
                        case CRAFT -> craft(pages, entry.id());
                        case WRITE -> write(pages, entry.id());
                    }
                }
            }
            Item icon = locked ? Items.IRON_BARS : ForgeRegistries.ITEMS.getValue(key(chapter.icon()));
            sections.add(new Section(tr("stage" + chapter.stage()),
                    locked ? tr("locked") : tr("chapter." + chapter.id() + ".title"),
                    new ItemStack(icon == null ? Items.BOOK : icon), locked, pages));
        }
        return sections;
    }

    private void topic(List<Page> pages, String id) {
        String[] content = tr("topic." + id).split("\n", 2);
        String body = content.length > 1 ? content[1] : "";
        if (id.equals("controls")) {
            body = tr("keys", SkillKeyMappings.OPEN_SKILL_WHEEL.getTranslatedKeyMessage(),
                    SkillKeyMappings.CAST_SELECTED_SKILL.getTranslatedKeyMessage(),
                    SkillKeyMappings.CYCLE_SKILL_RANK.getTranslatedKeyMessage(),
                    SkillKeyMappings.CAST_DEFENSE.getTranslatedKeyMessage()) + "\n\n" + body;
        }
        var route = switch(id) {
            case "nether_route" -> "chain_waystation";
            case "foundry" -> "balance_foundry";
            case "sluice" -> "three_basin_sluice";
            case "depot" -> "tilted_depot";
            default -> "";
        };
        if (!route.isEmpty() && !ClientCodexData.visited(route).isEmpty())
            body += "\n\n◆ " + ClientCodexData.visited(route);
        if (id.equals("collapse")) body += "\n\n" + tr("default");
        add(pages, content[0], "", body, null, id);
    }

    private static String seconds(int ticks) {
        return BigDecimal.valueOf(5L * ticks, 2).stripTrailingZeros().toPlainString();
    }

    private void skill(List<Page> pages, String id) {
        Skill skill = SkillRegistry.get(id).orElseThrow();
        add(pages, skill.displayName().getString(), tr("stats", skill.qiCost(), seconds(skill.cooldownTicks())),
                tr("effect." + id), null);
    }

    private void write(List<Page> pages, String id) {
        var recipe = SpellScrollRecipes.get(id);
        diagram(pages, tr("write", recipe.tier()), new Diagram(recipe.cost(), recipe.cost().size(), recipe.output()));
    }

    private void craft(List<Page> pages, String id) {
        Recipe<?> recipe = level.getRecipeManager().byKey(key(id)).orElse(null);
        if (recipe == null) {
            add(pages, id, "", tr("missing"), null);
            return;
        }
        if (recipe instanceof net.minecraft.world.item.crafting.SmithingTransformRecipe smith) {
            var slots = switch (smith.getId().getPath()) {
                case "extend_scroll_2" -> {
                    var scroll=new ItemStack(com.example.examplemod.registry.ModItems.SEVEN_STAR_SCROLL.get());
                    scroll.getOrCreateTag().putByte(com.example.examplemod.skill.SevenStarScrollHelper.EXTENDED,(byte)1);
                    yield List.of(new ItemStack(com.example.examplemod.hunt.Hunt.PAGE_II.get()),scroll,
                            new ItemStack(com.example.examplemod.registry.ModItems.QI_CRYSTAL_SHARD.get()));
                }
                case "archmage_helmet","archmage_chestplate","archmage_leggings","archmage_boots" ->
                    List.of(new ItemStack(com.example.examplemod.hunt.Hunt.CORE.get()),
                            new ItemStack(ForgeRegistries.ITEMS.getValue(key(smith.getId().getPath().substring(4)))),
                            new ItemStack(ForgeRegistries.ITEMS.getValue(key("solar_ingot"))));
                case "extend_scroll" -> List.of(new ItemStack(com.example.examplemod.hunt.Hunt.PAGE.get()),
                        new ItemStack(com.example.examplemod.registry.ModItems.SEVEN_STAR_SCROLL.get()),
                        new ItemStack(com.example.examplemod.registry.ModItems.QI_CRYSTAL_SHARD.get()));
                case "winch_crossbow" -> List.of(new ItemStack(com.example.examplemod.balance.Road.HOOK.get()),
                        new ItemStack(Items.CROSSBOW),new ItemStack(com.example.examplemod.workshop.Workshop.COIL.get()));
                case "ferry_boots" -> List.of(new ItemStack(com.example.examplemod.balance.Road.SHORE.get()),
                        new ItemStack(Items.GOLDEN_BOOTS),new ItemStack(com.example.examplemod.workshop.Workshop.STEEL.get()));
                default -> List.of(new ItemStack(com.example.examplemod.workshop.Workshop.TEMPLATE.get()),
                        net.minecraftforge.registries.ForgeRegistries.ITEMS.getValues().stream().filter(i -> i instanceof net.minecraft.world.item.ArmorItem)
                            .map(ItemStack::new).filter(smith::isBaseIngredient).findFirst().orElse(ItemStack.EMPTY),
                        new ItemStack(com.example.examplemod.workshop.Workshop.SCALE.get()));
            };
            diagram(pages, tr("smithing"), new Diagram(slots, 3, smith.getResultItem(level.registryAccess())));
            return;
        }
        boolean cooking = recipe instanceof AbstractCookingRecipe;
        String type = recipe instanceof AbstractCookingRecipe furnace ? tr("smelt", seconds(furnace.getCookingTime()))
                : recipe instanceof ShapedRecipe ? tr("grid") : tr("loose");
        List<ItemStack> grid = new ArrayList<>(Collections.nCopies(cooking ? 1 : 9, ItemStack.EMPTY));
        int stride = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        for (int i = 0; i < recipe.getIngredients().size(); i++) {
            int cell = i / stride * 3 + i % stride;
            if (cell >= grid.size()) break;
            ItemStack[] options = recipe.getIngredients().get(i).getItems();
            if (options.length == 0) continue;
            ItemStack preview = options[0];
            if (options.length > 1 && java.util.Arrays.stream(options).allMatch(s -> s.is(net.minecraft.tags.ItemTags.PLANKS))) {
                preview = preview.copy().setHoverName(Component.literal(tr("any_planks")));
            }
            grid.set(cell, preview);
        }
        diagram(pages, type, new Diagram(grid, cooking ? 1 : 3, recipe.getResultItem(level.registryAccess())));
    }

    private void diagram(List<Page> pages, String type, Diagram diagram) {
        Map<String, Integer> amounts = new LinkedHashMap<>();
        for (ItemStack stack : diagram.cells()) {
            if (!stack.isEmpty()) amounts.merge(stack.getHoverName().getString(), stack.getCount(), Integer::sum);
        }
        String materials = amounts.entrySet().stream().map(e -> tr("materials", e.getKey(), e.getValue()))
                .collect(Collectors.joining("   "));
        add(pages, diagram.result().getHoverName().getString(), type, materials, diagram);
    }

    // Reflow with the current font, language and GUI scale rather than dropping overflow.
    private void add(List<Page> pages, String heading, String subheading, String body, Diagram diagram) {
        add(pages, heading, subheading, body, diagram, "");
    }

    private void add(List<Page> pages, String heading, String subheading, String body, Diagram diagram, String topic) {
        List<FormattedCharSequence> lines = font.split(Component.literal(body), width);
        String searchable = (heading + " " + subheading + " " + body).toLowerCase(Locale.ROOT);
        int room = height - (subheading.isEmpty() ? 0 : 15) - (diagram == null ? 0 : diagram.height());
        int capacity = Math.max(1, room / LINE);
        for (int first = 0; first < Math.max(1, lines.size()); first += capacity) {
            pages.add(new Page(topic, heading, subheading, lines.subList(first, Math.min(lines.size(), first + capacity)),
                    diagram, searchable, first > 0));
        }
    }
}
