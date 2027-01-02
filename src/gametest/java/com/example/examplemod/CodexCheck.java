package com.example.examplemod;

import com.example.examplemod.codex.CodexIndex;
import com.example.examplemod.codex.CodexProgress;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SpellScrollRecipes;
import com.example.examplemod.skill.impl.UnimplementedSkill;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class CodexCheck {
    @GameTest(template = "spellcheck")
    public static void creativeBook(GameTestHelper test) {
        var world=test.getLevel();
        var book=new net.minecraft.world.item.ItemStack(com.example.examplemod.registry.ModItems.CREATIVE_SEVEN_STARS_TOME.get());
        test.assertTrue(key("creative_seven_stars_tome").equals(ForgeRegistries.ITEMS.getKey(book.getItem())), "Creative tome registry id");
        var player=new net.minecraftforge.common.util.FakePlayer(world,new GameProfile(UUID.randomUUID(),"BookTest")){
            boolean creative;
            @Override public boolean isCreative(){return creative;}
        };
        var data=com.example.examplemod.skill.SkillManager.getData(player).orElseThrow();
        var chapters=CodexProgress.getUnlocked(player);
        var initial=data.getUnlockedSkills();
        book.inventoryTick(world,player,4,false);
        test.assertTrue(initial.equals(data.getUnlockedSkills()),"non-creative carrier learned spells");
        player.creative=true;
        data.setCooldown("light_wave",1234567);
        book.inventoryTick(world,player,4,false);
        var learned=data.serializeNBT();
        for(var skill:SkillRegistry.all()){
            if(skill instanceof UnimplementedSkill)continue;
            test.assertTrue(data.isUnlocked(skill.id())&&(!skill.unlocksSeries()||data.isSeriesUnlocked(skill.series())),
                    "book skipped "+skill.id());
        }
        book.inventoryTick(world,player,4,false);
        player.creative=false;
        test.assertTrue(learned.equals(data.serializeNBT())&&data.isOnCooldown("light_wave",0),"cooldown or skill data changed");
        test.assertTrue(CodexProgress.getUnlocked(player).equals(chapters),"book advanced progression");
        test.assertTrue(world.getRecipeManager().getRecipes().stream().noneMatch(r->r.getResultItem(world.registryAccess()).is(book.getItem())),
                "creative book craftable");
        test.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void codexCoverage(GameTestHelper test) {
        var level = test.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "CodexCheck"));
        var initial = CodexProgress.getUnlocked(player);
        for (String path : Set.of("bowl", "chain", "balance", "level", "red", "radiance",
                "threshold", "witch", "armor", "quake", "after")) {
            test.assertTrue(CodexProgress.canReadPath(path, Set.of()) && CodexProgress.canReadPath(path, initial),
                    "Journal entry hidden before scale discovery: " + path);
        }
        test.assertTrue(!CodexProgress.canReadPath("azure", initial), "Azure entry revealed too early");
        Set<CodexIndex.Entry> entries = new HashSet<>();
        Set<String> chapters = new HashSet<>();
        for (var chapter : CodexIndex.CHAPTERS) {
            test.assertTrue(chapters.add(chapter.id()) && !chapter.entries().isEmpty(), chapter.id());
            test.assertTrue(initial.contains(chapter.unlockKey()) == (chapter.stage() != 3), chapter.id());
            test.assertTrue(ForgeRegistries.ITEMS.containsKey(key(chapter.icon())), chapter.icon());
            for (var entry : chapter.entries()) {
                test.assertTrue(entries.add(entry), "Duplicate " + entry);
                switch (entry.kind()) {
                    case CRAFT -> {
                        var recipe = level.getRecipeManager().byKey(key(entry.id())).orElseThrow();
                        test.assertTrue(!recipe.getResultItem(level.registryAccess()).isEmpty()
                                && recipe.getIngredients().size() <= 9, "Invalid diagram " + entry);
                    }
                    case WRITE -> test.assertTrue(SpellScrollRecipes.get(entry.id()) != null, entry.id());
                    case SKILL -> test.assertTrue(SkillRegistry.get(entry.id()).isPresent(), entry.id());
                    case TOPIC -> {}
                }
            }
        }
        for (var recipe : level.getRecipeManager().getRecipes()) {
            if (recipe.getId().getNamespace().equals(ExampleMod.MODID))
                test.assertTrue(entries.contains(new CodexIndex.Entry(CodexIndex.Kind.CRAFT,
                        recipe.getId().getPath())), "Missing recipe " + recipe.getId());
        }
        for (var recipe : SpellScrollRecipes.all())
            test.assertTrue(entries.contains(new CodexIndex.Entry(CodexIndex.Kind.WRITE, recipe.skillId())), recipe.skillId());
        for (var skill : SkillRegistry.all()) {
            if (!(skill instanceof UnimplementedSkill))
                test.assertTrue(entries.contains(new CodexIndex.Entry(CodexIndex.Kind.SKILL, skill.id())), skill.id());
        }
        CodexProgress.unlock(player, CodexProgress.AZURE_DRAGON);
        var all = CodexProgress.getUnlocked(player);
        test.assertTrue(CodexProgress.canReadPath("azure", all)
                && CodexIndex.CHAPTERS.stream().allMatch(c -> all.contains(c.unlockKey()))
                && all.size() == initial.size() + 1, "Scale discovery should only add the Azure entry");
        test.succeed();
    }

    private static ResourceLocation key(String id) {
        return ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, id);
    }
}
