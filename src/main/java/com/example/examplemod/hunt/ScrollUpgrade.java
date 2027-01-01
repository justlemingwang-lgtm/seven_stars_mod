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

/** Each template extends exactly one rank. Upgrade the stack, including its written spells. */
public final class ScrollUpgrade extends SmithingTransformRecipe {
    private final int rank;
    public ScrollUpgrade(ResourceLocation id) {
        this(id,id.getPath().equals("extend_scroll_2") ? 2 : 1);
    }
    private ScrollUpgrade(ResourceLocation id,int rank) {
        super(id,Ingredient.of(rank==2?Hunt.PAGE_II.get():Hunt.PAGE.get()),Ingredient.of(ModItems.SEVEN_STAR_SCROLL.get()),
                Ingredient.of(ModItems.QI_CRYSTAL_SHARD.get()),extend(new ItemStack(ModItems.SEVEN_STAR_SCROLL.get()),rank));
        this.rank=rank;
    }
    private static ItemStack extend(ItemStack source,int rank) {
        ItemStack copy=source.copyWithCount(1);
        copy.getOrCreateTag().putByte(SevenStarScrollHelper.EXTENDED,(byte)rank);
        return copy;
    }
    @Override public boolean matches(Container grid,Level level) {
        return super.matches(grid,level) && SevenStarScrollHelper.extensions(grid.getItem(1))==rank-1;
    }
    @Override public ItemStack assemble(Container grid,RegistryAccess access) {
        return SevenStarScrollHelper.extensions(grid.getItem(1))!=rank-1?ItemStack.EMPTY:extend(grid.getItem(1),rank);
    }
    @Override public RecipeSerializer<?> getSerializer(){return Hunt.UPGRADE.get();}
    public static final class Codec implements RecipeSerializer<ScrollUpgrade> {
        public ScrollUpgrade fromJson(ResourceLocation id, JsonObject json){return new ScrollUpgrade(id);}
        public ScrollUpgrade fromNetwork(ResourceLocation id,FriendlyByteBuf buf){return new ScrollUpgrade(id);}
        public void toNetwork(FriendlyByteBuf buf,ScrollUpgrade recipe){}
    }
}
