package com.example.examplemod.balance;

import com.example.examplemod.skill.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public enum BalanceArt implements Skill {
    SCALE("balance", 20, 120), FIST("balance_fist", 30, 120), GUARD("level_guard", 0, 60);
    private final String id;
    private final int cost, ticks;
    BalanceArt(String id, int cost, int ticks) { this.id=id; this.cost=cost; this.ticks=ticks; }
    public String id() { return id; }
    public int tier() { return 5; }
    public int qiCost() { return cost; }
    public int cooldownTicks() { return ticks; }
    public SkillRank rank() { return this == FIST ? SkillRank.ULTIMATE : SkillRank.NORMAL; }
    public SkillSeries series() { return this == GUARD ? SkillSeries.BASIC : SkillSeries.BALANCE; }
    public Component displayName() { return Component.translatable("skill.sevenstars."+id); }
    public Component description() { return Component.translatable("skill.sevenstars."+id+".desc"); }
    public ItemStack icon() { return new ItemStack(this==GUARD ? Road.LEVEL.get() : this==FIST ? Road.CORE.get() : Road.SEAL.get()); }
    public List<ItemStack> unlockCost() { return List.of(new ItemStack(this==GUARD ? Road.LEVEL.get() : Road.SCROLL.get())); }
    public boolean cast(ServerPlayer p) { return false; } // SkillManager routes these through the deferred payment path.
}
