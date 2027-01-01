package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.balance.Balance;
import com.example.examplemod.balance.Road;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.stage2.SkillIds;
import com.example.examplemod.stage2.QiDamageRules;
import com.example.examplemod.relic.RelicSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class QiHudOverlay {
    private static final IGuiOverlay OVERLAY = QiHudOverlay::render;

    @SubscribeEvent
    public static void registerOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAboveAll("qi", OVERLAY);
    }

    private static void render(ForgeGui gui, GuiGraphics graphics, float partialTick, int screenWidth, int screenHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.options.hideGui || SkillWheelOverlay.isActive()) {
            return;
        }

        int x = 10;
        int y = screenHeight - 58;
        graphics.drawString(minecraft.font,
                Component.translatable("hud.sevenstars.qi", ClientQiData.getSelfQi(), ClientQiData.getSelfMaxQi()),
                x, y, 0x66DDFF, true);
        graphics.drawString(minecraft.font,
                Component.translatable("hud.sevenstars.current_spell", ClientSelectedSkillData.getDisplayName()),
                x, y - 12, 0xFFE680, true);
        graphics.drawString(minecraft.font,
                Component.translatable("hud.sevenstars.current_rank", ClientSelectedSkillData.getRankDisplayName()),
                x, y - 24, 0xFFCC99, true);

        var defense = QiDamageRules.equipped(minecraft.player);
        int state = Balance.client;
        if (!defense.isEmpty()) {
            var label = Component.empty();
            boolean level = defense.is(Road.LEVEL.get());
            boolean reserve = level && (state & Balance.RESERVE_MODE) != 0;
            if (!reserve) label.append("[").append(SkillKeyMappings.CAST_DEFENSE.getTranslatedKeyMessage()).append("] ");
            label.append(defense.getHoverName());
            if (level) {
                boolean multi = ClientSelectedSkillData.rankTakesPriority(ClientSelectedSkillData.currentSeries(),
                        ClientSelectedSkillData.getSelectedRank(), (state & 512) != 0);
                label.append(Component.translatable(reserve ? "hud.sevenstars.reserve_mode" : "hud.sevenstars.guard_mode"))
                        .append(" [");
                if (multi) label.append(minecraft.options.keyShift.getTranslatedKeyMessage()).append("+");
                label.append(SkillKeyMappings.CYCLE_SKILL_RANK.getTranslatedKeyMessage()).append("]");
            }
            graphics.drawString(minecraft.font, label, x, y - 36, 0x87E6C8, true);
        }

        if ((state & 65535) != 0 || defense.is(com.example.examplemod.balance.Road.LEVEL.get())) {
            var status = Component.translatable("hud.sevenstars.level",state & 63,(state >> 6)&3);
            if ((state & 1024)!=0) status.append(" ◇");
            int sealed = (state >> 11) & 15;
            if (sealed > 0) status.append(" × " + sealed + "s");
            if ((state & 256)!=0) status.append(Component.translatable((state&512)!=0
                    ? "hud.sevenstars.fist" : "hud.sevenstars.balance", SkillKeyMappings.CYCLE_SKILL_RANK.getTranslatedKeyMessage()));
            graphics.drawString(minecraft.font,status,x,y-60,0x70e8ff,true);
        }
        var pack = com.example.examplemod.workshop.Jetpack.worn(minecraft.player);
        if (!pack.isEmpty()) {
            int fuel = com.example.examplemod.workshop.Jetpack.fuel(pack);
            graphics.drawString(minecraft.font, Component.literal("[").append(SkillKeyMappings.JETPACK.getTranslatedKeyMessage())
                    .append("] ").append(Component.translatable("message.sevenstars.pack_fuel", fuel)),
                    x, y - 48, fuel < 5 ? 0xFF5544 : 0x58DEC6, true);
        }
        HitResult hitResult = minecraft.hitResult;
        if (hitResult instanceof EntityHitResult entityHitResult && entityHitResult.getEntity() instanceof LivingEntity living
                && ClientQiData.hasTarget(living.getId())) {
            graphics.drawString(minecraft.font,
                    Component.translatable("hud.sevenstars.target_qi", ClientQiData.getTargetQi(), ClientQiData.getTargetMaxQi()),
                    screenWidth / 2 + 12, screenHeight / 2 + 12, 0xFFDD66, true);
            if ((state & 256) != 0 && ClientQiData.getSelfQi()>=20) {
                var hit=com.example.examplemod.balance.Balance.strike(ClientQiData.getSelfQi(), ClientQiData.getTargetQi());
                graphics.drawString(minecraft.font,Component.translatable("hud.sevenstars.estimate",
                        hit.drain()>20 ? "↗" : hit.cost()>20 ? "↘" : "=",hit.cost(),hit.drain()),
                        screenWidth/2+12,screenHeight/2+24,0xffce85,true);
            }
        }
        renderSkillStates(graphics, minecraft, screenWidth, screenHeight, defense.is(ModItems.POTTERY_BOWL.get()));
        if (ClientArmorDisableData.getRemainingTicks() > 0) {
            Component disabled = Component.translatable("hud.sevenstars.armor_disabled",
                    formatSeconds(ClientArmorDisableData.getRemainingTicks()));
            graphics.drawCenteredString(minecraft.font, disabled, screenWidth / 2, screenHeight - 82, 0xFF5544);
        }
    }

    private static void renderSkillStates(GuiGraphics graphics, Minecraft minecraft, int screenWidth, int screenHeight, boolean wearingBowl) {
        int y = screenHeight - 72;
        if(com.example.examplemod.disorder.FourfoldArmor.wears(minecraft.player)){
            var form=com.example.examplemod.disorder.FourfoldArmor.Form.values()[(com.example.examplemod.balance.Balance.client>>16)&3];
            int lock=ClientSkillStateData.getDisabledTicks("fourfold_armor");
            var label=form.displayName().copy().append("  "+form.qiCost());
            if(lock>0)label.append(" × "+formatSeconds(lock));
            y=drawLine(graphics,minecraft,screenWidth,y,label);
            y=drawCooldown(graphics,minecraft,screenWidth,y,"fourfold_armor",form.displayName());
        }
        y=drawCooldown(graphics,minecraft,screenWidth,y,"witchfire",Component.translatable("skill.sevenstars.witchfire"));
        y=drawCooldown(graphics,minecraft,screenWidth,y,"balance",Component.translatable("skill.sevenstars.balance"));
        y=drawCooldown(graphics,minecraft,screenWidth,y,"level_guard",Component.translatable("skill.sevenstars.level_guard"));
        if (ClientSkillStateData.getDisabledTicks(SkillIds.FULL_BOWL) > 0) {
            if (wearingBowl)
                y = drawDisabled(graphics, minecraft, screenWidth, y, SkillIds.FULL_BOWL, RelicSkill.BOWL.displayName());
        } else {
            y = drawCooldown(graphics, minecraft, screenWidth, y, SkillIds.FULL_BOWL, RelicSkill.BOWL.displayName());
        }
        y = drawDisabled(graphics, minecraft, screenWidth, y, SkillIds.GOAT_HORN, Component.translatable("skill.sevenstars.goat_horn"));
        y = drawCooldown(graphics, minecraft, screenWidth, y, SkillIds.GOAT_HORN, Component.translatable("skill.sevenstars.goat_horn"));
        int goatHornDisabled = ClientSkillStateData.getDisabledTicks(SkillIds.GOAT_HORN);
        if (goatHornDisabled > 0) {
            y = drawLine(graphics, minecraft, screenWidth, y,
                    Component.translatable("hud.sevenstars.skill_unavailable", Component.translatable("skill.sevenstars.goat_horn")));
        }
        y = drawCooldown(graphics, minecraft, screenWidth, y, SkillIds.CHOP, Component.translatable("skill.sevenstars.chop"));
        y = drawDisabled(graphics, minecraft, screenWidth, y, SkillIds.TRIANGLE, Component.translatable("skill.sevenstars.triangle"));
        int triangleDisabled = ClientSkillStateData.getDisabledTicks(SkillIds.TRIANGLE);
        if (triangleDisabled > 0) {
            y = drawLine(graphics, minecraft, screenWidth, y,
                    Component.translatable("hud.sevenstars.triangle_skill_unavailable", Component.translatable("skill.sevenstars.seven_scattered_strikes")));
        }
        drawCooldown(graphics, minecraft, screenWidth, y, SkillIds.SEVEN_SCATTERED_STRIKES, Component.translatable("skill.sevenstars.seven_scattered_strikes"));
    }

    private static int drawCooldown(GuiGraphics graphics, Minecraft minecraft, int screenWidth, int y, String skillId, Component name) {
        int ticks = ClientSkillStateData.getCooldownTicks(skillId);
        if (ticks <= 0) {
            return y;
        }
        return drawLine(graphics, minecraft, screenWidth, y,
                Component.translatable("hud.sevenstars.skill_cd", name, formatSeconds(ticks)));
    }

    private static int drawDisabled(GuiGraphics graphics, Minecraft minecraft, int screenWidth, int y, String skillId, Component name) {
        int ticks = ClientSkillStateData.getDisabledTicks(skillId);
        if (ticks <= 0) {
            return y;
        }
        return drawLine(graphics, minecraft, screenWidth, y,
                Component.translatable("hud.sevenstars.skill_disabled", name, formatSeconds(ticks)));
    }

    private static int drawLine(GuiGraphics graphics, Minecraft minecraft, int screenWidth, int y, Component text) {
        int width = minecraft.font.width(text);
        graphics.drawString(minecraft.font, text, screenWidth - width - 10, y, 0xFFE0AA, true);
        return y - 12;
    }

    private static String formatSeconds(int ticks) {
        return String.format(java.util.Locale.ROOT, "%.1f", ticks / 20.0D);
    }
}
