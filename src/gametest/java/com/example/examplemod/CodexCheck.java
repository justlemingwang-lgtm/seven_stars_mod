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
    public static void codexCoverage(GameTestHelper test) {
        var level = test.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "CodexCheck"));
        var initial = CodexProgress.getUnlocked(player);
        Set<CodexIndex.Entry> entries = new HashSet<>();
        Set<String> chapters = new HashSet<>();
        for (var chapter : CodexIndex.CHAPTERS) {
            test.assertTrue(chapters.add(chapter.id()) && !chapter.entries().isEmpty(), chapter.id());
            test.assertTrue(initial.contains(chapter.unlockKey()) == (chapter.stage() < 3), chapter.id());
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
        test.assertTrue(CodexIndex.CHAPTERS.stream().allMatch(c -> all.contains(c.unlockKey())),
                "The original discovery flag should reveal all late chapters");
        test.succeed();
    }

    private static ResourceLocation key(String id) {
        return ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, id);
    }
}
