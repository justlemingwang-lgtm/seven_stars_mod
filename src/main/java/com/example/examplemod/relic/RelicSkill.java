package com.example.examplemod.relic;

import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.*;
import com.example.examplemod.stage2.SkillIds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public enum RelicSkill implements Skill {
    BOWL(SkillIds.FULL_BOWL, SkillRank.NORMAL, 100), WHIP("chain_whip", SkillRank.NORMAL, 14),
    BOND("chain_bond", SkillRank.ULTIMATE, 600);

    private final String id;
    private final SkillRank rank;
    private final int ticks;
    RelicSkill(String id, SkillRank rank, int ticks) { this.id = id; this.rank = rank; this.ticks = ticks; }
    public String id() { return id; }
    public int tier() { return 4; }
    public SkillRank rank() { return rank; }
    public SkillSeries series() { return this == BOWL ? SkillSeries.BASIC : SkillSeries.IRON_CHAIN; }
    public Component displayName() { return Component.translatable("skill.sevenstars." + id); }
    public Component description() { return Component.translatable("skill.sevenstars." + id + ".desc"); }
    public ItemStack icon() { return new ItemStack(this == BOWL ? ModItems.POTTERY_BOWL.get() : ModItems.IRON_CHAIN.get()); }
    public List<ItemStack> unlockCost() { return this == BOWL ? List.of(icon()) : List.of(); }
    public int qiCost() { return switch (this) { case BOWL -> 0; case WHIP -> 12; case BOND -> 68; }; }
    public int cooldownTicks() { return ticks; }

    public boolean canCast(ServerPlayer player) {
        if (this == BOWL) return BowlItem.canActivate(player);
        return this == WHIP ? ChainLinks.canWhip(player, ChainLinks.aim(player, 3.5)) : ChainLinks.select(player);
    }

    public boolean cast(ServerPlayer player) {
        return switch (this) {
            case BOWL -> BowlItem.activate(player);
            case WHIP -> ChainLinks.whip(player, ChainLinks.aim(player, 3.5));
            case BOND -> ChainLinks.bind(player);
        };
    }
}
