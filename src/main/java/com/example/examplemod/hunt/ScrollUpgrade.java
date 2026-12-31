package com.example.examplemod.hunt;

import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.SevenStarScrollHelper;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;

/** The page itself fills the template slot. Only the one extension bit is written. */
public final class ScrollUpgrade extends SmithingTransformRecipe {
    public ScrollUpgrade(ResourceLocation id) {
        super(id,Ingredient.of(Hunt.PAGE.get()),Ingredient.of(ModItems.SEVEN_STAR_SCROLL.get()),
                Ingredient.of(ModItems.QI_CRYSTAL_SHARD.get()),extend(new ItemStack(ModItems.SEVEN_STAR_SCROLL.get())));
    }
    private static ItemStack extend(ItemStack source) {
        ItemStack copy=source.copyWithCount(1);
        copy.getOrCreateTag().putBoolean(SevenStarScrollHelper.EXTENDED,true);
        return copy;
    }
    @Override public boolean matches(Container grid,Level level) {
        return super.matches(grid,level) && !SevenStarScrollHelper.extended(grid.getItem(1));
    }
    @Override public ItemStack assemble(Container grid,RegistryAccess access) {
        return SevenStarScrollHelper.extended(grid.getItem(1))?ItemStack.EMPTY:extend(grid.getItem(1));
    }
    @Override public RecipeSerializer<?> getSerializer(){return Hunt.UPGRADE.get();}
    public static final class Codec implements RecipeSerializer<ScrollUpgrade> {
        public ScrollUpgrade fromJson(ResourceLocation id, JsonObject json){return new ScrollUpgrade(id);}
        public ScrollUpgrade fromNetwork(ResourceLocation id,FriendlyByteBuf buf){return new ScrollUpgrade(id);}
        public void toNetwork(FriendlyByteBuf buf,ScrollUpgrade recipe){}
    }
}
