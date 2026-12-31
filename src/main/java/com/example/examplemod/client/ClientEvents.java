package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.network.CastSkillPacket;
import com.example.examplemod.network.CastDefensePacket;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.RequestTargetQiPacket;
import com.example.examplemod.skill.SkillRank;
import com.example.examplemod.skill.SkillSeries;
import com.example.examplemod.balance.Balance;
import com.example.examplemod.skill.SevenStarScrollHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public class ClientEvents {
    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void mageTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        var stack=e.getItemStack();
        String key=null;
        if(stack.getItem() instanceof net.minecraft.world.item.ArmorItem armor &&
                armor.getMaterial()==com.example.examplemod.workshop.Workshop.Metal.MAGE) key="mage_set";
        else if(stack.is(com.example.examplemod.hunt.Hunt.FRUIT.get())) key="fruit";
        else if(stack.is(com.example.examplemod.hunt.Hunt.PAGE.get())) key="page";
        else if(com.example.examplemod.skill.SevenStarScrollHelper.extended(stack)) key="extra_slot";
        if(key!=null) e.getToolTip().add(net.minecraft.network.chat.Component.translatable("tooltip.sevenstars."+key)
                .withStyle(net.minecraft.ChatFormatting.AQUA));
    }

    @SubscribeEvent public static void miss(net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickEmpty event) {
        if ((com.example.examplemod.balance.Balance.client & 256) != 0)
            ModNetwork.CHANNEL.sendToServer(new com.example.examplemod.balance.Balance.Miss());
    }
    private static int requestCooldown;
    private static int lastTargetId = -1;
    private static boolean wasWheelKeyDown, thrusting;

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (SkillWheelOverlay.isActive() && Minecraft.getInstance().screen == null) {
            event.setCanceled(true);
            SkillWheelOverlay.scroll(event.getScrollDelta());
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) {
            wasWheelKeyDown = false;
            SkillWheelOverlay.cancel();
            return;
        }
        boolean fly = minecraft.screen == null && SkillKeyMappings.JETPACK.isDown();
        if (fly != thrusting || fly && minecraft.player.tickCount % 4 == 0) {
            ModNetwork.CHANNEL.sendToServer(new com.example.examplemod.workshop.Jetpack.Input(fly));
            thrusting = fly;
        }
        HitResult hitResult = minecraft.hitResult;
        if (hitResult instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() instanceof LivingEntity living) {
            int entityId = living.getId();
            if (entityId != lastTargetId) {
                lastTargetId = entityId;
                requestCooldown = 0;
            }
            if (requestCooldown-- <= 0) {
                ModNetwork.CHANNEL.sendToServer(new RequestTargetQiPacket(entityId));
                requestCooldown = 10;
            }
        } else {
            lastTargetId = -1;
            ClientQiData.clearTarget();
        }

        boolean wheelKeyDown = SkillKeyMappings.OPEN_SKILL_WHEEL.isDown() && minecraft.screen == null;
        if (wheelKeyDown && !wasWheelKeyDown) {
            if (minecraft.player.isShiftKeyDown()
                    && SevenStarScrollHelper.getSlotCount(SevenStarScrollHelper.Source.EQUIPPED.get(minecraft.player)) > 0) {
                SevenStarScrollClientHooks.open(SevenStarScrollHelper.Source.EQUIPPED);
                return;
            }
            ItemStack scroll = ClientSelectedSkillData.findClientScroll();
            if (scroll.isEmpty()) {
                minecraft.player.displayClientMessage(Component.translatable("message.sevenstars.no_scroll"), true);
            } else {
                SkillWheelOverlay.begin();
            }
        }
        if (wheelKeyDown) {
            SkillWheelOverlay.update();
        }
        if (!wheelKeyDown && wasWheelKeyDown) {
            if (minecraft.screen == null) SkillWheelOverlay.finish();
            else SkillWheelOverlay.cancel();
        }
        wasWheelKeyDown = wheelKeyDown;

        while (SkillKeyMappings.CAST_DEFENSE.consumeClick()) {
            if (minecraft.screen == null && minecraft.player.isAlive() && !minecraft.player.isSpectator())
                ModNetwork.CHANNEL.sendToServer(new CastDefensePacket());
        }

        while (SkillKeyMappings.CAST_SELECTED_SKILL.consumeClick()) {
            if (SkillWheelOverlay.isActive()) {
                continue;
            }
            int selectedSlot = ClientSelectedSkillData.getSelectedSlot();
            if (selectedSlot < 0) {
                minecraft.player.displayClientMessage(Component.translatable("message.sevenstars.no_selected_spell"), true);
            } else {
                ModNetwork.CHANNEL.sendToServer(new CastSkillPacket(selectedSlot, ClientSelectedSkillData.getSelectedRank()));
            }
        }

        while (SkillKeyMappings.CYCLE_SKILL_RANK.consumeClick()) {
            if (minecraft.screen != null || !minecraft.player.isAlive() || minecraft.player.isSpectator()) continue;
            int slot = ClientSelectedSkillData.getSelectedSlot();
            SkillSeries series = ClientSelectedSkillData.currentSeries();
            boolean forceLevel = minecraft.player.isShiftKeyDown();
            if (Balance.wears(minecraft.player) && (forceLevel || !ClientSelectedSkillData.rankTakesPriority(
                    series, ClientSelectedSkillData.getSelectedRank(), (Balance.client & 512) != 0))) {
                int comboSlot = !forceLevel && series == SkillSeries.BALANCE ? slot : -1;
                ModNetwork.CHANNEL.sendToServer(new Balance.ToggleLevel(comboSlot));
                continue;
            }
            SkillRank rank = ClientSelectedSkillData.cycleRank();
            if (rank == SkillRank.ULTIMATE && slot >= 0 && series == SkillSeries.BALANCE)
                ModNetwork.CHANNEL.sendToServer(new CastSkillPacket(slot, rank));
            minecraft.player.displayClientMessage(Component.translatable("message.sevenstars.current_rank",
                    ClientSelectedSkillData.getRankDisplayName()), true);
        }
    }
}
