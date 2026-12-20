package com.example.examplemod.client;

import com.example.examplemod.client.gui.SkillTreeScreen;
import net.minecraft.client.Minecraft;
import com.example.examplemod.skill.SevenStarScrollHelper.Source;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;

public class SevenStarScrollClientHooks {
    public static void open(InteractionHand hand) {
        open(hand == InteractionHand.MAIN_HAND ? Source.MAIN_HAND : Source.OFF_HAND);
    }

    public static void open(Source hand) {
        Minecraft.getInstance().setScreen(new SkillTreeScreen(Component.translatable("screen.sevenstars.seven_star_scroll"), hand));
    }
}
