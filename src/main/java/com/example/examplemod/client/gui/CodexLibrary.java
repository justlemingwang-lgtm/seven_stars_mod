package com.example.examplemod.client.gui;

import com.example.examplemod.client.ClientCodexData;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SpellScrollRecipes;
import com.google.gson.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

import static com.example.examplemod.client.gui.CodexPages.tr;

/** A reading map separate from the persistent discovery keys. One target per registry entry. */
final class CodexLibrary {
    static final int APPENDIX=5;
    static final int LINK=0x14645f;
    record Group(String title,String era,ItemStack icon) {}
    record Article(String id,int group,String title,ItemStack icon,List<String> leaves,boolean locked) {}
    record Hit(Article article,int part,String label,String index) {}
    record Link(int start,int end,String id) {}
    private record Alias(String name,String id) {}
    final List<Group> groups=new ArrayList<>();
    final Map<String,Article> articles=new LinkedHashMap<>();
    private final List<Hit> titles=new ArrayList<>(),text=new ArrayList<>();
    private final Map<Character,List<Alias>> lexicon=new HashMap<>();
    private final Map<String,List<String>> recipes=new HashMap<>();
    private final Map<String,Set<String>> stations=new HashMap<>();
    private final Map<String,String> writing=new HashMap<>();
    private final Map<String,String> aliases=new LinkedHashMap<>();
    private final Map<String,String> captions=new HashMap<>();

    static ResourceLocation key(String id) {
        return id.contains(":")?ResourceLocation.parse(id):ResourceLocation.fromNamespaceAndPath("sevenstars",id);
    }
    static ItemStack icon(String id){
        var item=ForgeRegistries.ITEMS.getValue(key(id));
        return new ItemStack(item==null||item==Items.AIR?Items.BOOK:item);
    }
    static String itemId(ItemStack stack){
        var id=ForgeRegistries.ITEMS.getKey(stack.getItem());
        return id!=null&&id.getNamespace().equals("sevenstars")?id.getPath():"";
    }
    private static List<String> strings(JsonElement element){
        List<String> values=new ArrayList<>();
        element.getAsJsonArray().forEach(v->values.add(v.getAsString()));
        return values;
    }
    CodexLibrary(ClientLevel world){
        var data=readData();
        for (var el:data.getAsJsonArray("groups")){
            var g=strings(el);
            groups.add(new Group(g.get(0),g.get(1),icon(g.get(2))));
        }
        data.getAsJsonObject("captions").entrySet().forEach(e->captions.put(e.getKey(),e.getValue().getAsString()));
        // Use the recipes actually synchronized by the server, including alternate conversions.
        for(Recipe<?> recipe:world.getRecipeManager().getRecipes()){
            var id=recipe.getId();
            if(!id.getNamespace().equals("sevenstars"))continue;
            var stack=recipe.getResultItem(world.registryAccess());
            String item=itemId(stack);
            if(!item.isEmpty()){
                recipes.computeIfAbsent(item,k->new ArrayList<>()).add(id.getPath());
                var type=recipe.getType();
                stations.computeIfAbsent(item,k->new TreeSet<>()).add(
                        type==RecipeType.SMITHING?"锻造台":type==RecipeType.STONECUTTING?"切石机":
                        type==RecipeType.BLASTING?"高炉":type==RecipeType.SMELTING?"熔炉":"工作台");
            }
        }
        recipes.values().forEach(Collections::sort);
        for(var recipe:SpellScrollRecipes.all())writing.put(itemId(recipe.output()),recipe.skillId());
        for(var row:data.getAsJsonObject("paths").entrySet()){
            var values=strings(row.getValue());
            int group=Integer.parseInt(values.get(0));
            boolean locked=!ClientCodexData.canReadPath(row.getKey());
            List<String> leaves=locked?List.of(tr("locked")+"|"+tr("locked.body")):values.subList(3,values.size());
            put(new Article("path/"+row.getKey(),group,values.get(1),icon(values.get(2)),leaves,locked));
        }
        for (var row:data.getAsJsonObject("items").entrySet()){
            String id=row.getKey();
            var details=strings(row.getValue());
            var stack=icon(id);
            String title=stack.getHoverName().getString();
            if(!id.equals(itemId(stack))){
                var block=ForgeRegistries.BLOCKS.getValue(key(id));
                title=details.get(3);
                stack=icon(details.get(4));
                if(block==null)continue;
            }
            List<String> pages=new ArrayList<>();
            String source=details.get(0);
            if(source.isBlank())source=stations.containsKey(id)
                    ?String.join("、",stations.get(id))+"制作。详见本条配方。":tr("missing");
            pages.add("图鉴|来源　"+source+"\n\n用途　"+details.get(1)+"\n\n「"+details.get(2)+"」");
            for(int ix=5;ix<details.size();ix++)pages.add(details.get(ix));
            if(writing.containsKey(id))pages.add("write:"+writing.get(id));
            for(String recipe:recipes.getOrDefault(id,List.of()))pages.add("craft:"+recipe);
            put(new Article("item/"+id,5,title,stack,pages,false));
        }
        for(var row:data.getAsJsonObject("entries").entrySet()){
            var values=strings(row.getValue());
            int group=Integer.parseInt(values.get(0));
            put(new Article(row.getKey(),group,values.get(1),icon(values.get(2)),values.subList(3,values.size()),false));
        }
        SkillRegistry.all().forEach(skill->{
            String id=skill.id();
            put(new Article("skill/"+id,10,skill.displayName().getString(),skill.icon(),
                    List.of("skill:"+id),false));
        });
        for(var a:articles.values())if(a.group>=APPENDIX)aliases.putIfAbsent(a.title,a.id);
        data.getAsJsonObject("aliases").entrySet().forEach(e->aliases.put(e.getKey(),e.getValue().getAsString()));
        aliases.forEach((s,id)->{
            if(!s.isEmpty()&&articles.containsKey(id))lexicon.computeIfAbsent(s.charAt(0),k->new ArrayList<>()).add(new Alias(s,id));
        });
        // Keep dimension names inside vanilla material names out of the index links.
        for(String name:List.of("下界合金","下界石英","下界疣","下界岩","下界砖","末地石","末地烛","末地城"))
            lexicon.computeIfAbsent(name.charAt(0),k->new ArrayList<>()).add(new Alias(name,""));
        lexicon.values().forEach(group->group.sort(Comparator.comparingInt((Alias a)->a.name.length()).reversed()));
        // Group spawn eggs after the survival entries, keeping the editorial order otherwise.
        articles.values().stream().sorted(Comparator.comparing(a->a.id.endsWith("_spawn_egg"))).forEach(this::index);
    }
    private void put(Article a){articles.put(a.id,a);}
    private static JsonObject readData(){
        try(var r=Minecraft.getInstance().getResourceManager().openAsReader(key("codex/atlas.json"))){
            return JsonParser.parseReader(r).getAsJsonObject();
        }catch(IOException e){throw new IllegalStateException("Unable to load sevenstars codex",e);}
    }
    String caption(String id,String fallback){return captions.getOrDefault(id,fallback);}
    private void index(Article a){
        String alias=aliases.entrySet().stream().filter(e->e.getValue().equals(a.id))
                .map(Map.Entry::getKey).collect(Collectors.joining(" "));
        String path=a.id.substring(a.id.indexOf('/')+1);
        String keys=a.title+" "+alias+" "+a.id+" sevenstars:"+path;
        titles.add(new Hit(a,0,a.title,keys.toLowerCase(Locale.ROOT)));
        if(a.locked)return;
        for(int i=0;i<a.leaves.size();i++){
            String raw=a.leaves.get(i);
            String label=a.title,value=raw;
            if(raw.startsWith("topic:")){
                String k=raw.substring(6);
                value=tr("topic."+k);
                label=caption(k,value.split("\n",2)[0]);
            }else if(raw.startsWith("skill:")){
                var id=raw.substring(6);
                label=SkillRegistry.get(id).orElseThrow().displayName().getString();
                value=tr("effect."+id);
            }else if(raw.startsWith("layer:")){
                label=raw.substring(6,raw.indexOf('|'));
                value=raw.substring(raw.lastIndexOf('|')+1);
            }else if(raw.contains("|")){
                label=raw.substring(0,raw.indexOf('|'));
            }else if(raw.startsWith("write:")){
                var rec=SpellScrollRecipes.get(raw.substring(6));
                value=rec.cost().stream().map(s->s.getHoverName().getString()).collect(Collectors.joining(" "));
                label=rec.output().getHoverName().getString();
            }else if(raw.startsWith("craft:")){
                var recipe=Minecraft.getInstance().level.getRecipeManager().byKey(key(raw.substring(6))).orElse(null);
                if(recipe==null)continue;
                StringBuilder names=new StringBuilder();
                for(var input:recipe.getIngredients()){
                    var options=input.getItems();
                    if(options.length>0)names.append(' ').append(options[0].getHoverName().getString());
                }
                value=names.toString();
            }else continue;
            text.add(new Hit(a,i,a.group<APPENDIX?label:a.title,(label+" "+value).toLowerCase(Locale.ROOT)));
        }
    }
    List<Hit> results(int group,String search){
        String q=search.strip().toLowerCase(Locale.ROOT);
        if(q.isEmpty())return titles.stream().filter(h->h.article.group==group).toList();
        Map<String,Hit> matches=new LinkedHashMap<>();
        for(Hit h:titles)if(h.article.title.equalsIgnoreCase(q))matches.put(h.article.id,h);
        for(Hit h:titles)if(h.index.contains(q))matches.putIfAbsent(h.article.id,h);
        for(Hit h:text)if(h.index.contains(q))matches.putIfAbsent(h.article.id,h);
        return List.copyOf(matches.values());
    }
    // Match before typesetting so both halves of a wrapped name have the same target.
    List<Link> links(String input,String self){
        List<Link> result=new ArrayList<>();
        for(int i=0;i<input.length();){
            List<Alias> candidates=lexicon.get(input.charAt(i));
            Alias match=null;
            if(candidates!=null)for(Alias candidate:candidates)
                if(input.startsWith(candidate.name,i)){match=candidate;break;}
            if(match==null){i++;continue;}
            if(!match.id.isEmpty()&&!self.equals(match.id))
                result.add(new Link(i,i+match.name.length(),match.id));
            i+=match.name.length();
        }
        return result;
    }
}
