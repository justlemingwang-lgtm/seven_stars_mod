package com.example.examplemod.item;

import com.example.examplemod.codex.CodexIndex;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.SyncCodexProgressPacket;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.impl.UnimplementedSkill;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.PacketDistributor;
import java.util.stream.Collectors;

/** Creative testing aid. Spells are learned permanently. Reading the guide never changes encounter progress. */
public final class CreativeCodexItem extends Item {
    public CreativeCodexItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    }
    private void teach(ServerPlayer player) {
        if (!player.isCreative()) return;
        SkillManager.getData(player).ifPresent(data -> {
            boolean changed = false;
            for (var skill : SkillRegistry.all()) {
                if (skill instanceof UnimplementedSkill) continue;
                if (!data.isUnlocked(skill.id())) {
                    data.unlock(skill.id());
                    changed = true;
                }
                if (skill.unlocksSeries() && !data.isSeriesUnlocked(skill.series())) {
                    data.unlockSeries(skill.series());
                    changed = true;
                }
            }
            if (changed) SkillManager.sync(player);
        });
    }
    @Override public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (entity instanceof ServerPlayer player) teach(player);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!player.isCreative()) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer server) {
            teach(server);
            var chapters = CodexIndex.CHAPTERS.stream().map(CodexIndex.Chapter::unlockKey).collect(Collectors.toSet());
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> server), new SyncCodexProgressPacket(chapters,true));
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
