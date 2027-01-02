package com.example.examplemod.client.gui;

import com.example.examplemod.client.ClientCodexData;
import com.example.examplemod.client.SkillKeyMappings;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SpellScrollRecipes;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraftforge.registries.ForgeRegistries;

import java.math.BigDecimal;
import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class CodexPages {
    static final int LINE = 13;
    static final int GRID = 61;
    static final int STRIP = 25;

    record Material(String label,String target) {}
    record Diagram(List<ItemStack> cells, int columns, ItemStack result, List<Material> legend) {
        Diagram(List<ItemStack> cells, int columns, ItemStack result) {
            this(cells,columns,result,List.of());
        }
        int height() { return cells.size() > columns ? GRID : STRIP; }
    }
    static int lineHeight(FormattedCharSequence line) {
        return line==FormattedCharSequence.EMPTY ? 4 : LINE;
    }

    record Page(int part, String topic, String heading, String subheading, List<FormattedCharSequence> lines, Diagram diagram,
                boolean continuation) {}
    private final CodexLibrary library;
    private int part;
    private String self;

    private final Font font;
    private final ClientLevel level;
    private final int width;
    private final int height;

    CodexPages(Font font, ClientLevel level, int width, int height, CodexLibrary library) {
        this.library = library;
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

    List<Page> build(CodexLibrary.Article article) {
        self=article.id();
        List<Page> pages=new ArrayList<>();
        for(part=0;part<article.leaves().size();part++){
            String page=article.leaves().get(part);
            if(page.startsWith("topic:"))topic(pages,page.substring(6));
            else if(page.startsWith("skill:"))skill(pages,page.substring(6));
            else if(page.startsWith("write:"))write(pages,page.substring(6));
            else if(page.startsWith("craft:"))craft(pages,page.substring(6));
            else if(page.startsWith("layer:")){
                String[] args=page.substring(6).split("[|]",3);
                var cells=java.util.Arrays.stream(args[1].split(" ")).map(i->i.equals("-")?ItemStack.EMPTY:CodexLibrary.icon(i)).toList();
                add(pages,args[0],"",args[2],new Diagram(cells,3,ItemStack.EMPTY));
            }else{
                // Journal pages have a title, prose, and an optional quick navigation label.
                String[] fields=page.split("[|]",3);
                add(pages,fields[0].equals("图鉴")?article.title():fields[0],"",fields[1],null);
            }
        }
        return pages;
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
        add(pages, library.caption(id,content[0]), "", body, null, id);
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
        boolean cooking = recipe instanceof AbstractCookingRecipe || recipe instanceof net.minecraft.world.item.crafting.StonecutterRecipe;
        String type = recipe instanceof AbstractCookingRecipe furnace ? tr("smelt", seconds(furnace.getCookingTime()))
                : cooking ? "切石机" : recipe instanceof ShapedRecipe ? tr("grid") : tr("loose");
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
        List<Material> legend=new ArrayList<>();
        for(var entry:amounts.entrySet()){
            String label=tr("materials",entry.getKey(),entry.getValue());
            String target=diagram.cells().stream().filter(s->!s.isEmpty()&&s.getHoverName().getString().equals(entry.getKey()))
                    .map(CodexLibrary::itemId).findFirst().orElse("");
            legend.add(new Material(label,"item/"+target));
        }
        String materials=String.join("   ",legend.stream().map(Material::label).toList());
        if(diagram.height()==GRID && legend.size()<=5 && legend.stream().allMatch(m->font.width(m.label())<=width-106)){
            diagram=new Diagram(diagram.cells(),diagram.columns(),diagram.result(),legend);
            materials="";
        }
        add(pages, diagram.result().getHoverName().getString(), type, materials, diagram);
    }

    // The vanilla splitter prefers spaces even in CJK text, leaving long gaps after a number.
    // Use legal line breaks for punctuation, but measure each line with the active resource pack.
    private List<FormattedCharSequence> wrap(String text) {
        var links=library.links(text,self);
        var breaks=BreakIterator.getLineInstance(Locale.CHINESE);
        breaks.setText(text);
        List<FormattedCharSequence> lines=new ArrayList<>();
        int start=0;
        while(start<text.length()){
            int stop=text.indexOf('\n',start);
            if(stop<0)stop=text.length();
            int end=start+font.getSplitter().plainIndexAtWidth(text.substring(start,stop),width,Style.EMPTY);
            if(end<stop){
                if(end==start)end=text.offsetByCodePoints(start,1);
                int cut=breaks.preceding(end+1);
                if(cut>start)end=cut;
                for(var link:links){
                    if(link.start()>start&&link.start()<end&&link.end()>end&&breaks.isBoundary(link.start()))
                        end=link.start();
                }
            }
            var line=Component.empty();
            int cursor=start;
            for(var link:links){
                if(link.start()>=end)break;
                if(link.end()<=start)continue;
                if(cursor<link.start())line.append(text.substring(cursor,link.start()));
                cursor=Math.min(end,link.end());
                line.append(Component.literal(text.substring(Math.max(start,link.start()),cursor))
                        .withStyle(s->s.withColor(CodexLibrary.LINK).withInsertion(link.id())));
            }
            if(cursor<end)line.append(text.substring(cursor,end));
            lines.add(end==start?FormattedCharSequence.EMPTY:line.getVisualOrderText());
            start=end==stop?stop+1:end;
            while(start<text.length()&&text.charAt(start)==' ')start++;
        }
        return lines;
    }

    private void add(List<Page> pages, String heading, String subheading, String body, Diagram diagram) {
        add(pages, heading, subheading, body, diagram, "");
    }

    private void add(List<Page> pages, String heading, String subheading, String body, Diagram diagram, String topic) {
        List<FormattedCharSequence> lines = wrap(body);
        int first=0;
        do {
            int room = height - (subheading.isEmpty() || diagram != null && height < GRID+15+LINE ? 0 : 15)
                    - (diagram == null ? 0 : diagram.height());
            int end=first;
            while(end<lines.size() && room>=lineHeight(lines.get(end)))room-=lineHeight(lines.get(end++));
            if(end==first && first<lines.size())end++;
            if(diagram==null && end<lines.size() && end-first>=3){
                // Keep a paragraph together when only its last line would spill to the next page.
                if(lines.size()==end+1) {
                    int cut=end-1;
                    while(cut>first+1 && lines.get(cut)!=FormattedCharSequence.EMPTY)cut--;
                    end=lines.get(cut)==FormattedCharSequence.EMPTY?cut:end-1;
                }
                if(end-first>=3&&lines.get(end-2)==FormattedCharSequence.EMPTY)end--;
            }
            pages.add(new Page(part,topic,heading,subheading,lines.subList(first,end),diagram,first>0));
            first=end;
            while(first<lines.size() && lines.get(first)==FormattedCharSequence.EMPTY)first++;
            diagram=null;
        } while(first<lines.size());
    }
}
