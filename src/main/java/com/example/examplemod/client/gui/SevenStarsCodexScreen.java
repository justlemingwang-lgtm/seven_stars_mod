package com.example.examplemod.client.gui;

import com.example.examplemod.client.gui.CodexPages.Diagram;
import com.example.examplemod.client.gui.CodexPages.Page;
import com.example.examplemod.client.gui.CodexPages.Section;
import net.minecraft.ChatFormatting;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.example.examplemod.client.gui.CodexPages.tr;

public class SevenStarsCodexScreen extends Screen {
    private static final int ROW = 23;
    private static final int INK = 0x382B20, GOLD = 0x79532E, TEAL = 0x21574E;
    private record Position(int section, int page) {}
    private record Slot(int x, int y, ItemStack stack, boolean ingredient) {
        boolean contains(double mx, double my) {
            return mx >= x && mx < x + 16 && my >= y && my < y + 16;
        }
    }

    private List<Section> book = List.of();
    private final List<Position> rows = new ArrayList<>();
    private final List<Slot> slots = new ArrayList<>();
    private final ArrayDeque<Position> trail = new ArrayDeque<>();
    private int left, top, split, right, bottom, contentX, contentWidth;
    private int scroll, section, page;
    private EditBox search;
    private Button prev, next, back;

    public SevenStarsCodexScreen() {
        super(Component.translatable("screen.sevenstars.codex"));
    }

    @Override
    protected void init() {
        int w = Math.min(500, width - 8), h = Math.min(302, height - 8);
        left = (width - w) / 2;
        top = (height - h) / 2;
        split = left + Mth.clamp(w / 3, 113, 157);
        right = left + w;
        bottom = top + h;
        contentX = split + 12;
        contentWidth = right - 12 - contentX;
        String query = search == null ? "" : search.getValue();
        search = addRenderableWidget(new EditBox(font, left + 9, top + 24, split - left - 18, 16,
                Component.literal(tr("search"))));
        search.setMaxLength(48);
        search.setHint(Component.literal(fit(tr("search"), search.getWidth() - 10)).withStyle(ChatFormatting.GRAY));
        search.setValue(query);
        search.setResponder(value -> {
            scroll = 0;
            filter();
            if (!rows.isEmpty() && !value.isBlank()) go(rows.get(0));
        });
        prev = button(contentX, "<", () -> turn(-1));
        next = button(right - 36, ">", () -> turn(1));
        back = button(contentX + 27, tr("back"), () -> {
            if (!trail.isEmpty()) go(trail.pop());
        });
        refreshUnlocks();
    }

    private Button button(int x, String label, Runnable action) {
        return addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(x, bottom - 25, 24, 18).build());
    }

    public void refreshUnlocks() {
        if (minecraft == null || minecraft.level == null || search == null) return;
        book = new CodexPages(font, minecraft.level, contentWidth, bottom - top - 91).build();
        trail.clear();
        filter();
        go(new Position(section, page));
    }

    private void filter() {
        rows.clear();
        String query = search.getValue().strip().toLowerCase(Locale.ROOT);
        for (int i = 0; i < book.size(); i++) {
            Section entry = book.get(i);
            if (query.isEmpty() || entry.title().toLowerCase(Locale.ROOT).contains(query)
                    || entry.stage().toLowerCase(Locale.ROOT).contains(query)) {
                rows.add(new Position(i, 0));
            } else if (!entry.locked()) {
                for (int j = 0; j < entry.pages().size(); j++) {
                    Page p = entry.pages().get(j);
                    if (!p.continuation() && p.searchable().contains(query)) rows.add(new Position(i, j));
                }
            }
        }
        scroll = Mth.clamp(scroll, 0, maxScroll());
    }

    private int visible() { return (bottom - top - 63) / ROW; }
    private int maxScroll() { return Math.max(0, rows.size() - visible()); }
    private Section current() { return book.get(section); }
    private Page leaf() { return current().pages().get(page); }

    private void go(Position pos) {
        section = Mth.clamp(pos.section(), 0, book.size() - 1);
        page = Mth.clamp(pos.page(), 0, current().pages().size() - 1);
        int selected = selectedRow();
        if (selected >= 0) {
            if (selected < scroll) scroll = selected;
            if (selected >= scroll + visible()) scroll = selected - visible() + 1;
        }
        slots.clear();
        prev.active = page > 0;
        next.active = page + 1 < current().pages().size();
        back.visible = !trail.isEmpty();
    }

    private int selectedRow() {
        int start = page;
        while (start > 0 && current().pages().get(start).continuation()) start--;
        int index = rows.indexOf(new Position(section, start));
        return index >= 0 ? index : rows.indexOf(new Position(section, 0));
    }

    private void turn(int amount) { go(new Position(section, page + amount)); }

    private String fit(String text, int limit) {
        return font.width(text) <= limit ? text : font.plainSubstrByWidth(text, limit - font.width("…")) + "…";
    }

    private void center(GuiGraphics g, String text, int x, int y, int available, int color) {
        String s = fit(text, available);
        g.drawString(font, s, x + (available - font.width(s)) / 2, y, color, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partialTick) {
        renderBackground(g);
        if (book.isEmpty()) return;
        g.fill(left, top, right, bottom, 0xFF593E2B);
        g.fill(left + 2, top + 2, right - 2, bottom - 2, 0xFFCCAE75);
        g.fill(left + 4, top + 4, split, bottom - 4, 0xFFECDCB5);
        g.fill(split + 2, top + 4, right - 4, bottom - 4, 0xFFFAEFCF);
        g.fill(split, top + 5, split + 2, bottom - 5, 0xFF967549);
        center(g, title.getString(), left + 5, top + 10, split - left - 10, GOLD);
        drawIndex(g, mx, my);
        drawPage(g);
        super.render(g, mx, my, partialTick);
        for (Slot slot : slots) {
            if (slot.contains(mx, my) && !slot.stack().isEmpty()) {
                g.renderTooltip(font, slot.stack(), mx, my);
                break;
            }
        }
    }

    private void drawIndex(GuiGraphics g, int mx, int my) {
        int selected = selectedRow();
        for (int i = scroll; i < Math.min(rows.size(), scroll + visible()); i++) {
            Position pos = rows.get(i);
            Section entry = book.get(pos.section());
            int y = top + 45 + (i - scroll) * ROW;
            boolean hover = mx >= left + 5 && mx < split - 5 && my >= y && my < y + ROW - 1;
            if (i == selected || hover) {
                g.fill(left + 6, y, split - 5, y + ROW - 1, i == selected ? 0xFFCECC9C : 0xFFDCCBA3);
                if (i == selected) g.fill(left + 6, y, left + 8, y + ROW - 1, 0xFF347463);
            }
            g.renderItem(entry.icon(), left + 10, y + 3);
            int max = split - left - 36;
            boolean result = !search.getValue().isBlank();
            String label = result ? entry.pages().get(pos.page()).heading() : entry.title();
            g.drawString(font, fit(result ? entry.title() : entry.stage(), max), left + 29, y + 2, GOLD, false);
            g.drawString(font, fit(label, max), left + 29, y + 12, entry.locked() ? 0x716854 : INK, false);
        }
        if (maxScroll() > 0) {
            int track = visible() * ROW;
            int size = Math.max(9, track * visible() / rows.size());
            int y = top + 45 + (track - size) * scroll / maxScroll();
            g.fill(split - 4, y, split - 2, y + size, 0xFF956F43);
        }
        String range = rows.isEmpty() ? tr("empty") : (scroll + 1) + "–" + Math.min(rows.size(), scroll + visible())
                + " / " + rows.size();
        center(g, range, left + 6, bottom - 15, split - left - 10, GOLD);
    }

    private void drawPage(GuiGraphics g) {
        Page p = leaf();
        slots.clear();
        center(g, current().stage() + " · " + current().title(), contentX, top + 11, contentWidth, GOLD);
        g.fill(contentX, top + 25, right - 12, top + 26, 0xFFCFAC71);
        center(g, p.heading(), contentX, top + 35, contentWidth, TEAL);
        int y = top + 56;
        if (!p.subheading().isEmpty()) {
            center(g, p.subheading(), contentX, y - 4, contentWidth, GOLD);
            y += 15;
        }
        if (p.diagram() != null) {
            drawRecipe(g, p.diagram(), y);
            y += p.diagram().height();
        }
        for (var line : p.lines()) {
            g.drawString(font, line, contentX, y, INK, false);
            y += CodexPages.LINE;
        }
        g.fill(contentX, bottom - 31, right - 12, bottom - 30, 0xFFCFAC71);
        center(g, tr("page", page + 1, current().pages().size()), contentX + 51, bottom - 20, contentWidth - 102, GOLD);
    }

    private void drawRecipe(GuiGraphics g, Diagram diagram, int y) {
        int w = diagram.columns() * 18;
        int start = contentX + (contentWidth - w - 51) / 2;
        for (int i = 0; i < diagram.cells().size(); i++) {
            drawSlot(g, start + i % diagram.columns() * 18, y + i / diagram.columns() * 18,
                    diagram.cells().get(i), true);
        }
        int middle = y + (diagram.height() == CodexPages.GRID ? 18 : 0);
        center(g, "→", start + w, middle + 5, 32, TEAL);
        drawSlot(g, start + w + 32, middle, diagram.result(), false);
    }

    private void drawSlot(GuiGraphics g, int x, int y, ItemStack stack, boolean ingredient) {
        g.fill(x, y, x + 18, y + 18, ingredient ? 0xFF94744C : 0xFF376653);
        g.fill(x + 1, y + 1, x + 17, y + 17, ingredient ? 0xFFE1C99B : 0xFFBBD3AD);
        if (stack.isEmpty()) return;
        slots.add(new Slot(x + 1, y + 1, stack, ingredient));
        g.renderItem(stack, x + 1, y + 1);
        g.renderItemDecorations(font, stack, x + 1, y + 1);
    }

    // Some materials have no recipe, or can only be unpacked from a block made of themselves.
    private static String sourceTopic(ItemStack stack) {
        var key = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (key == null || !key.getNamespace().equals("sevenstars")) return "";
        return switch (key.getPath()) {
            case "spell_fragment" -> "scrolls";
            case "qi_crystal_shard" -> "ore";
            case "complete_star_hoof", "pegasus_mane" -> "stable";
            case "frost_shell_fragment", "frost_marrow_crystal" -> "observatory";
            case "black_mane", "hound_fang" -> "kennel";
            case "ancient_cloth", "star_rune_shard" -> "temple";
            case "goat_horn_core", "complete_goat_horn" -> "altar";
            case "triangle_fragment", "triangle_core" -> "vault";
            case "triangle_stone_bricks" -> "town";
            case "soul_lamp_wick" -> "wraith";
            case "dull_blade_fragment", "shieldbreaker_bone" -> "butcher";
            case "magic_steel" -> "steel";
            case "azure_upgrade_smithing_template" -> "azure_forge";
            case "azure_dragon_scale", "lost_star_magic_token" -> "dragon_three";
            case "bowl_core" -> "clay";
            case "magic_pottery_sherd" -> "fire";
            default -> "";
        };
    }

    private void follow(ItemStack ingredient) {
        String source = sourceTopic(ingredient);
        for (int i = 0; i < book.size(); i++) {
            List<Page> pages = book.get(i).pages();
            for (int j = 0; j < pages.size(); j++) {
                Page target = pages.get(j);
                Diagram recipe = target.diagram();
                if (source.isEmpty() ? recipe != null && recipe.result().is(ingredient.getItem())
                        : target.topic().equals(source)) {
                    trail.push(new Position(section, page));
                    go(new Position(i, j));
                    return;
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            if (!search.isMouseOver(x, y)) setFocused(null);
            if (x >= left + 5 && x < split && y >= top + 45 && y < top + 45 + visible() * ROW) {
                int row = scroll + (int) (y - top - 45) / ROW;
                if (row < rows.size()) {
                    trail.clear();
                    go(rows.get(row));
                }
                return true;
            }
            for (Slot slot : slots) {
                if (slot.ingredient() && slot.contains(x, y)) {
                    follow(slot.stack());
                    return true;
                }
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        int direction = -(int) Math.signum(delta);
        if (x < split) scroll = Mth.clamp(scroll + direction, 0, maxScroll());
        else turn(direction);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!search.isFocused()) {
            if (key == GLFW.GLFW_KEY_RIGHT || key == GLFW.GLFW_KEY_PAGE_DOWN) { turn(1); return true; }
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_PAGE_UP) { turn(-1); return true; }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override public boolean isPauseScreen() { return false; }
}
