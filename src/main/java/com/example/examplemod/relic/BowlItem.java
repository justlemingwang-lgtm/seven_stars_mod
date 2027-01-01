package com.example.examplemod.relic;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.stage2.QiDamageRules;
import com.example.examplemod.stage2.SkillDisableManager;
import com.example.examplemod.stage2.SkillIds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class BowlItem extends Item implements ICurioItem {
    private static final String CHARGES = "sevenstars_bowl_charges", GUARD = "sevenstars_guard_until",
            CHARGED = "sevenstars_guard_charged", CHANT = "sevenstars_chant_until";
    private static final int MAX_CHARGES = 3, GUARD_TICKS = 20, CHANT_TICKS = 30, BUFF_TICKS = 150;

    public BowlItem(Properties properties) { super(properties); }

    @Override public void onEquip(SlotContext slot, ItemStack previous, ItemStack stack) {
        if (slot.entity() instanceof ServerPlayer p && QiDamageRules.SLOT.equals(slot.identifier()))
            RelicEvents.learn(p, RelicSkill.BOWL);
    }

    @Override public void onUnequip(SlotContext slot, ItemStack next, ItemStack stack) {
        if (slot.entity() instanceof ServerPlayer p && QiDamageRules.SLOT.equals(slot.identifier())) cancel(p);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (player instanceof ServerPlayer p && hand == InteractionHand.MAIN_HAND && p.isShiftKeyDown()) {
            RelicEvents.locate(p, "sunken_warship");
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    // Keep the lock on the player across Curios swaps. Only announce an actual break, not refreshes.
    public static void disable(ServerPlayer p, boolean notify) {
        if (!p.isAlive() || p.isSpectator() || p.isCreative()) return;
        boolean broken = active(p);
        SkillDisableManager.disableSkill(p, SkillIds.FULL_BOWL, 15 * 20, broken && notify);
        cancel(p);
        if (broken) p.level().playSound(null, p.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, .8F, 1.2F);
    }

    private static boolean active(ServerPlayer p) {
        return QiDamageRules.wears(p, ModItems.POTTERY_BOWL.get()) && QiDamageRules.blocksRegularQiDrain(p);
    }

    public static boolean isChanting(ServerPlayer p) {
        return p.getPersistentData().contains(CHANT);
    }

    public static boolean guarding(ServerPlayer p) {
        return p.getPersistentData().getLong(GUARD) > p.level().getGameTime() && active(p);
    }

    static boolean canActivate(ServerPlayer p) {
        if (!active(p)) {
            p.displayClientMessage(Component.translatable("message.sevenstars.bowl_inactive"), true);
            return false;
        }
        return !isChanting(p) && !guarding(p);
    }

    static boolean activate(ServerPlayer p) {
        if (!active(p)) return false;
        var tag = p.getPersistentData();
        long now = p.level().getGameTime();
        SkillEffectEntity.cue(p, SkillEffectEntity.Art.BOWL, p.position(), 1.25, tag.getInt(CHARGES));
        if (tag.getInt(CHARGES) >= MAX_CHARGES) {
            tag.putLong(CHANT, now + CHANT_TICKS);
            p.displayClientMessage(Component.translatable("message.sevenstars.gold_chant"), true);
            p.playNotifySound(SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, .6F, 1.4F);
        } else {
            tag.putLong(GUARD, now + GUARD_TICKS);
            tag.remove(CHARGED);
            p.displayClientMessage(Component.translatable("message.sevenstars.bowl_guard", tag.getInt(CHARGES)), true);
            p.playNotifySound(SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, .7F, 1.6F);
        }
        return true;
    }

    static void charge(ServerPlayer p) {
        var tag = p.getPersistentData();
        if (tag.getBoolean(CHARGED)) return;
        tag.putBoolean(CHARGED, true);
        int n = Math.min(MAX_CHARGES, tag.getInt(CHARGES) + 1);
        tag.putInt(CHARGES, n);
        SkillEffectEntity.cue(p, SkillEffectEntity.Art.BOWL, p.position(), 1, n);
        p.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, .65F + n * .35F);
        p.displayClientMessage(Component.translatable(n == MAX_CHARGES ? "message.sevenstars.gold_ready"
                : "message.sevenstars.bowl_charge", n), true);
    }

    public static void cancel(ServerPlayer p) {
        var tag = p.getPersistentData();
        tag.remove(GUARD);
        tag.remove(CHARGED);
        if (isChanting(p)) {
            tag.remove(CHANT);
            tag.remove(CHARGES);
            p.displayClientMessage(Component.translatable("message.sevenstars.gold_interrupt"), true);
        }
    }

    static void tick(ServerPlayer p) {
        QiManager.syncGolden(p);
        var tag = p.getPersistentData();
        if (!tag.contains(GUARD) && !isChanting(p)) return;
        long now = p.level().getGameTime();
        if (!p.isAlive() || !active(p)) {
            cancel(p);
            return;
        }
        if (tag.contains(GUARD) && now >= tag.getLong(GUARD)) {
            tag.remove(GUARD);
            tag.remove(CHARGED);
        }
        if (!isChanting(p) || now < tag.getLong(CHANT)) return;
        tag.remove(CHANT);
        tag.remove(CHARGES);
        p.addEffect(new MobEffectInstance(ModEffects.GOLDEN_BOWL.get(), BUFF_TICKS, 0, false, false, true));
        QiManager.syncGolden(p);
        QiManager.setQi(p, QiManager.getMaxQi(p));
        SkillEffectEntity.cue(p, SkillEffectEntity.Art.REFILL, p.position(), 2, 1);
        p.level().playSound(null, p.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, .55F, 1.5F);
        p.displayClientMessage(Component.translatable("message.sevenstars.gold_success"), true);
    }
}
