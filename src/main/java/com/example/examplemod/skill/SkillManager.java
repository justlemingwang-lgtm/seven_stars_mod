package com.example.examplemod.skill;

import com.example.examplemod.Config;
import com.example.examplemod.balance.*;
import com.example.examplemod.relic.BowlItem;
import com.example.examplemod.relic.RelicSkill;
import com.example.examplemod.stage2.QiDamageRules;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.skill.impl.UnimplementedSkill;
import net.minecraft.world.entity.player.Player;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.SyncPlayerSkillDataPacket;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModBlocks;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.stage2.SkillDisableManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import com.example.examplemod.skill.SevenStarScrollHelper.Source;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.network.PacketDistributor;

import com.example.examplemod.light.SunArt;
import com.example.examplemod.disorder.*;
import java.util.Optional;
import java.util.Set;

public class SkillManager {
    private static final ResourceKey<DamageType> QI_COLLAPSE = ResourceKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath("sevenstars", "qi_collapse"));
    private static final ThreadLocal<LivingEntity> SKILL_VICTIM = new ThreadLocal<>();

    public static Optional<PlayerSkillData> getData(ServerPlayer player) {
        return player.getCapability(PlayerSkillProvider.SKILL_CAPABILITY).resolve();
    }

    public static void sync(ServerPlayer player) {
        getData(player).ifPresent(data -> ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncPlayerSkillDataPacket(data.getUnlockedSkills(), data.getUnlockedSeries())));
    }

    public static void unlock(ServerPlayer player, String skillId) {
        if (SkillRegistry.get(skillId).orElse(null) instanceof SunArt || SkillRegistry.get(skillId).orElse(null) instanceof EarlyArt) return;
        Optional<Skill> skillOptional = SkillRegistry.get(skillId);
        if (skillOptional.isEmpty()) {
            return;
        }
        Skill skill = skillOptional.get();
        if(skill==Witchfire.ART) {
            if(player.isCreative()||Witchfire.completed(player)) grantSkillDirect(player,skillId);
            else player.displayClientMessage(Component.translatable("message.sevenstars.fire_trial"),true);
            return;
        }
        getData(player).ifPresent(data -> {
            if (data.isUnlocked(skillId)) {
                player.displayClientMessage(Component.translatable("message.sevenstars.skill_already_unlocked"), true);
                return;
            }
            if (skill.unlocksSeries() && data.isSeriesUnlocked(skill.series())) {
                player.displayClientMessage(Component.translatable("message.sevenstars.skill_already_unlocked"), true);
                return;
            }
            if (skill == BalanceArt.GUARD || skill == BalanceArt.FIST) {
                if (skill == BalanceArt.GUARD) Balance.learn(player);
                return;
            }
            if (skill instanceof RelicSkill relic) {
                if (relic != RelicSkill.BOWL && !player.isCreative()) {
                    player.displayClientMessage(Component.translatable("screen.sevenstars.chain_trial"), true);
                    return;
                }
                if (hasMaterials(player, skill) || QiDamageRules.wears(player, ModItems.POTTERY_BOWL.get()))
                    com.example.examplemod.relic.RelicEvents.learn(player, relic);
                else player.displayClientMessage(Component.translatable("message.sevenstars.need_relic"), true);
                return;
            }
            if (skill.series() == SkillSeries.RED_DRAGON) {
                if (player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("sevenstars_red_victory"))
                    grantSkillDirect(player,skillId);
                else player.displayClientMessage(Component.translatable("message.sevenstars.red_trial"),true);
                return;
            }
            if (skill.series() == SkillSeries.AZURE_DRAGON) {
                // The first-clear token is unique. Keep it and accept the permanent reward flag on older saves.
                if (player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("sevenstars_azure_dragon_reward")
                        || hasMaterials(player, skill)) {
                    grantSkillDirect(player, skillId);
                    player.displayClientMessage(unlockSuccessMessage(skill), true);
                } else {
                    player.displayClientMessage(Component.translatable("message.sevenstars.azure_proof"), true);
                }
                return;
            }
            if (!SkillTierManager.canAccessTier(data, skill.tier())) {
                player.displayClientMessage(Component.translatable(skill.tier()==5?"message.sevenstars.need_chain":"message.sevenstars.need_unlock_all_basic"), true);
                return;
            }
            if (!hasMaterials(player, skill)) {
                player.displayClientMessage(Component.translatable("message.sevenstars.missing_spell_scroll"), true);
                return;
            }
            consumeMaterials(player, skill);
            unlockResolved(data, skill);
            sync(player);
            player.displayClientMessage(unlockSuccessMessage(skill), true);
        });
    }

    public static void unlockWithScroll(ServerPlayer player, String skillId, ItemStack scrollStack) {
        if(Witchfire.ART.id().equals(skillId))return;
        if (SkillRegistry.get(skillId).orElse(null) instanceof SunArt || SkillRegistry.get(skillId).orElse(null) instanceof EarlyArt) return;
        SkillRegistry.get(skillId).ifPresent(skill -> getData(player).ifPresent(data -> {
            if (data.isUnlocked(skillId) || (skill.unlocksSeries() && data.isSeriesUnlocked(skill.series()))) {
                player.displayClientMessage(Component.translatable("message.sevenstars.skill_already_unlocked"), true);
                return;
            }
            if (skill.series() != SkillSeries.AZURE_DRAGON && !SkillTierManager.canAccessTier(data, skill.tier())) {
                player.displayClientMessage(Component.translatable(skill.tier()==5?"message.sevenstars.need_chain":"message.sevenstars.need_unlock_all_basic"), true);
                return;
            }
            unlockResolved(data, skill);
            if (!player.isCreative()) {
                scrollStack.shrink(1);
            }
            sync(player);
            player.displayClientMessage(unlockSuccessMessage(skill), true);
        }));
    }

    public static void writeSkill(ServerPlayer player, Source source, int slot, String skillId) {
        ItemStack stack = source.get(player);
        if (!stack.is(ModItems.SEVEN_STAR_SCROLL.get())) {
            return;
        }
        getData(player).ifPresent(data -> {
            Optional<Skill> skill = SkillRegistry.get(skillId);
            if (skill.isEmpty()) {
                return;
            }
            if (skill.get() instanceof EarlyArt || skill.get() instanceof SunArt || skill.get() == BalanceArt.GUARD) return;
            String entry = skill.get().unlocksSeries() ? SkillEntryHelper.seriesEntry(skill.get().series()) : skillId;
            if (skill.get().unlocksSeries() ? !data.isSeriesUnlocked(skill.get().series()) : !data.isUnlocked(skillId)) {
                player.displayClientMessage(Component.translatable("message.sevenstars.write_locked"), true);
                return;
            }
            if (slot < 0 || slot >= SevenStarScrollHelper.getSlotCount(stack)) return;
            SevenStarScrollHelper.setSkill(stack, slot, entry);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
            player.displayClientMessage(Component.translatable("message.sevenstars.skill_written"), true);
        });
    }

    public static void removeSkill(ServerPlayer player, Source source, int slot) {
        ItemStack stack = source.get(player);
        if (!stack.is(ModItems.SEVEN_STAR_SCROLL.get())) {
            return;
        }
        if (slot < 0 || slot >= SevenStarScrollHelper.getSlotCount(stack)) return;
        SevenStarScrollHelper.setSkill(stack, slot, "");
        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
        player.displayClientMessage(Component.translatable("message.sevenstars.skill_slot_cleared"), true);
    }

    public static void castSlot(ServerPlayer player, int slot, SkillRank rank) {
        ItemStack scroll = findUsableScroll(player);
        if (scroll.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.sevenstars.no_scroll"), true);
            return;
        }
        String entry = SevenStarScrollHelper.getSkill(scroll, slot);
        if (entry.isBlank()) {
            player.displayClientMessage(Component.translatable("message.sevenstars.skill_slot_empty"), true);
            return;
        }
        Optional<SkillSeries> series = SkillEntryHelper.parseSeriesEntry(entry);
        var early = EarlyArt.find(entry, rank);
        try (var attack = com.example.examplemod.relic.TrialAttack.begin()) {
            if (entry.equals(SkillRegistry.LIGHT_WAVE) && getData(player).map(data ->
                    data.isUnlocked(entry) && data.isUnlocked(SunArt.RAY.id())).orElse(false))
                castLearned(player, SunArt.at(rank).id());
            else if (series.isPresent()) castSeries(player, scroll, entry, series.get(), rank);
            else if (early != null) {
                getData(player).filter(data -> data.isUnlocked(entry)).ifPresent(data -> performCast(player, data, early));
            } else castSkill(player, scroll, entry);
        }
    }

    public static void castSlot(ServerPlayer player, int slot) {
        castSlot(player, slot, SkillRank.NORMAL);
    }

    // The client never chooses an item or a skill id for the defense key.
    public static void castDefense(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator()) return;
        ItemStack stack = QiDamageRules.equipped(player);
        if(stack.is(DisorderCombat.ARMOR.get())){
            try(var attack=com.example.examplemod.relic.TrialAttack.begin()){
                getData(player).ifPresent(data->performCast(player,data,FourfoldArmor.form(player)));
            }
            return;
        }
        String id;
        if (stack.is(Road.LEVEL.get())) { Balance.learn(player); id = "level_guard"; }
        else if (stack.is(ModItems.POTTERY_BOWL.get())) id = RelicSkill.BOWL.id();
        else if (stack.is(ModItems.GOAT_HORN_ARMOR.get())) id = SkillRegistry.GOAT_HORN;
        else if (stack.is(ModItems.TRIANGLE_ARMOR.get())) id = SkillRegistry.SEVEN_SCATTERED_STRIKES;
        else {
            player.displayClientMessage(Component.translatable("message.sevenstars.no_defense"), true);
            return;
        }
        try (var attack = com.example.examplemod.relic.TrialAttack.begin()) {
            castLearned(player, id);
        }
    }

    public static void castSkill(ServerPlayer player, ItemStack scroll, String skillId) {
        if (!SevenStarScrollHelper.containsSkill(scroll, skillId)) {
            player.displayClientMessage(Component.translatable("message.sevenstars.skill_not_written"), true);
            return;
        }
        castLearned(player, skillId);
    }

    private static void castLearned(ServerPlayer player, String skillId) {
        Optional<Skill> skillOptional = SkillRegistry.get(skillId);
        if (skillOptional.isEmpty()) {
            return;
        }
        Skill skill = skillOptional.get();
        getData(player).ifPresent(data -> {
            if (!data.isUnlocked(skillId)) {
                player.displayClientMessage(Component.translatable("message.sevenstars.skill_locked"), true);
                return;
            }
            performCast(player, data, skill);
        });
    }

    private static void castSeries(ServerPlayer player, ItemStack scroll, String entry, SkillSeries series, SkillRank rank) {
        getData(player).ifPresent(data -> {
            if (!SevenStarScrollHelper.containsSkill(scroll, entry)) {
                player.displayClientMessage(Component.translatable("message.sevenstars.skill_not_written"), true);
                return;
            }
            if (!data.isSeriesUnlocked(series)) {
                player.displayClientMessage(Component.translatable("message.sevenstars.skill_locked"), true);
                return;
            }
            Optional<Skill> skillOptional = SkillRegistry.getBySeriesRank(series,
                    (series == SkillSeries.IRON_CHAIN || series == SkillSeries.BALANCE) && rank == SkillRank.MEDIUM ? SkillRank.NORMAL : rank);
            if (skillOptional.isEmpty() || skillOptional.get() instanceof UnimplementedSkill) {
                player.displayClientMessage(Component.translatable("message.sevenstars.rank_not_implemented"), true);
                return;
            }
            performCast(player, data, skillOptional.get());
        });
    }

    private static void performCast(ServerPlayer player, PlayerSkillData data, Skill skill) {
        // isBlocking() waits five ticks. Block new casts from the first tick of shield use.
        if (player.isUsingItem() && player.getUseItem().canPerformAction(ToolActions.SHIELD_BLOCK)) {
            return;
        }
        long gameTime = player.serverLevel().getGameTime();
        if (skill == EarlyArt.MINE && com.example.examplemod.workshop.Fieldwork.mining(player)) return;
        if (QiManager.getQi(player) < skill.qiCost()) {
            player.displayClientMessage(Component.translatable("message.sevenstars.not_enough_qi"), true);
            return;
        }
        if (!hasCooldownOverride(player) && data.isOnCooldown(skill.id(), gameTime)) {
            player.displayClientMessage(Component.translatable("message.sevenstars.skill_cooldown"), true);
            return;
        }
        if (Witchfire.busy(player) || com.example.examplemod.ember.RedArt.busy(player) || EarlyArt.busy(player) || SunArt.busy(player) || BowlItem.isChanting(player) || CastStateManager.isCasting(player) || AzureEchoEntity.busy(player) || player.hasEffect(ModEffects.TREMBLING.get())) {
            player.displayClientMessage(Component.translatable("message.sevenstars.cannot_cast_now"), true);
            return;
        }
        if (skill instanceof BalanceArt art) { Balance.cast(player, data, art, hasCooldownOverride(player)); return; }
        // Aimed casts charge the condenser instead of creating damaging spell entities.
        var condenser = skill.qiCost() > 0 && !(skill instanceof FourfoldArmor.Form) && skill != RelicSkill.BOND && skill != EarlyArt.MINE
                ? com.example.examplemod.workshop.Reservoir.aimed(player) : null;
        if (condenser != null && !condenser.canConvert(skill.qiCost())) {
            player.displayClientMessage(Component.translatable("message.sevenstars.tank_full"), true);
            return;
        }
        if ((condenser == null || skill != RelicSkill.WHIP) && !skill.canCast(player)) return;
        if (skill == SunArt.STAR && condenser == null) { SunArt.begin(player); return; }
        // Mining settles once at the first actual block break, after protection checks.
        if (skill != EarlyArt.MINE && !QiManager.consumeQi(player, skill.qiCost())) {
            player.displayClientMessage(Component.translatable("message.sevenstars.not_enough_qi"), true);
            return;
        }
        if (condenser != null) condenser.convert(player, skill.qiCost());
        if (condenser != null || skill.cast(player)) {
            int cooldown = effectiveCooldown(player, skill);
            if (cooldown > 0) {
                data.setCooldown(skill.id(), gameTime + cooldown);
                SkillDisableManager.setCooldown(player, skill.id(), cooldown);
            }
        }
    }

    public static boolean applySkillQiDrain(ServerPlayer caster, LivingEntity target, int amount) {
        return applyFormalQiDrain(caster, target, amount);
    }

    public static void applyCombatQiDrain(LivingEntity target, int amount) {
        applyFormalQiDrain(null, target, amount);
    }

    public static boolean hasExplicitQiDamage(LivingEntity target, DamageSource source) {
        return Balance.explicit(target, source) || source.is(QI_COLLAPSE) || SKILL_VICTIM.get() == target;
    }

    // Synchronous Forge hurt callbacks must not add the random normal-hit penalty to a skill hit.
    public static boolean hurtWithExplicitQi(LivingEntity target, DamageSource source, float damage) {
        LivingEntity previous = SKILL_VICTIM.get();
        SKILL_VICTIM.set(target);
        try {
            return target.hurt(source, damage);
        } finally {
            if (previous == null) SKILL_VICTIM.remove();
            else SKILL_VICTIM.set(previous);
        }
    }

    private static boolean applyFormalQiDrain(ServerPlayer notifier, LivingEntity target, int amount) {
        return drain(notifier, target, amount, 0);
    }

    public static boolean drain(ServerPlayer notifier, LivingEntity target, int amount, int penetration) {
        return resolveDrain(notifier, target, amount, penetration).applied();
    }

    public static Balance.DrainResult resolveDrain(ServerPlayer notifier, LivingEntity target, int amount, int penetration) {
        if (amount <= 0 || !target.isAlive() || target.level().isClientSide()
                || notifier != null && notifier.hasEffect(ModEffects.TREMBLING.get())
                || target instanceof Player player && (player.isCreative() || player.isSpectator())) return Balance.DrainResult.NONE;
        var result = Balance.absorb(target, amount, penetration);
        if (result.qi() <= 0) return result;
        int after = QiManager.getQi(target) - result.qi();
        if (Config.enableNegativeQiPenalty && after <= 0) {
            if(target instanceof Warform form && !form.collapse()){
                QiManager.setQi(target,1);
                return result;
            }
            if (target instanceof com.example.examplemod.ember.RedDragon dragon && !dragon.collapse()) {
                QiManager.setQi(target, 1);
                return result;
            }
            if (target instanceof com.example.examplemod.light.LightMob mob && !mob.collapse()) {
                QiManager.setQi(target, 1);
                return result;
            }
            if (target instanceof com.example.examplemod.ember.NestMob mob && mob.mage()) mob.stagger();
            float damage = (float) (target.getMaxHealth() * Config.negativeQiHealthPercentDamage);
            var type = target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(QI_COLLAPSE);
            target.hurt(new DamageSource(type), damage);
            int protectedQi = Math.max(1, (int) Math.floor(QiManager.getMaxQi(target) * Config.negativeQiProtectionRecoverPercent));
            QiManager.setQi(target, protectedQi);
            if (notifier != null) {
                notifier.displayClientMessage(Component.translatable("message.sevenstars.qi_break_protected"), true);
            }
        } else {
            QiManager.setQi(target, Math.max(0, after));
        }
        return result;
    }

    public static boolean applySkillDamage(ServerPlayer caster, LivingEntity target, float damage) {
        if (caster.hasEffect(ModEffects.TREMBLING.get())) return false;
        // The source identifies both boss contributors and the recipient of reflected damage.
        var source = target instanceof Warform || target instanceof Player player && FourfoldArmor.wears(player)
                || target instanceof com.example.examplemod.entity.AzureDragonEntity || target instanceof com.example.examplemod.ember.RedDragon || target instanceof com.example.examplemod.light.LightMob
                ? caster.damageSources().indirectMagic(caster, caster) : caster.damageSources().magic();
        // Unattributed magic cannot be traced to its caster in LivingHurtEvent.
        if (source.getEntity() == null) {
            damage *= com.example.examplemod.hunt.WanderingMage.power(caster);
            var power = caster.getEffect(ModEffects.ARCANE_POWER.get());
            if (power != null) damage *= 1 + .1F * (power.getAmplifier() + 1);
        }
        return hurtWithExplicitQi(target, source, AdvancedSkillStateManager.applyHoundMarkBonus(caster, target, damage));
    }

    public static ItemStack findUsableScroll(ServerPlayer player) {
        return SevenStarScrollHelper.active(player);
    }

    public static void writeSpellScroll(ServerPlayer player, String skillId, BlockPos tablePos) {
        if (!player.level().getBlockState(tablePos).is(ModBlocks.WRITING_TABLE.get()) || player.distanceToSqr(tablePos.getCenter()) > 64.0D) {
            return;
        }
        SpellScrollRecipes.Recipe recipe = SpellScrollRecipes.get(skillId);
        if (recipe == null) {
            return;
        }
        Optional<Skill> skill = SkillRegistry.get(skillId);
        if (skill.isEmpty()) {
            return;
        }
        Optional<PlayerSkillData> skillData = getData(player);
        if (skillData.isEmpty()) {
            return;
        }
        if (!SkillTierManager.canAccessTier(skillData.get(), recipe.requiredTier())) {
            player.displayClientMessage(Component.translatable("message.sevenstars.need_unlock_all_basic"), true);
            return;
        }
        if (recipe.tier() != 5 && (skillData.get().isUnlocked(skillId) || (skill.get().unlocksSeries() && skillData.get().isSeriesUnlocked(skill.get().series())))) {
            player.displayClientMessage(Component.translatable("message.sevenstars.skill_already_unlocked"), true);
            return;
        }
        if (!hasMaterials(player, recipe.cost())) {
            player.displayClientMessage(Component.translatable("message.sevenstars.write_scroll_not_enough"), true);
            return;
        }
        consumeMaterials(player, recipe.cost().stream()
                .filter(cost -> !cost.is(ModItems.LOST_STAR_MAGIC_TOKEN.get()) && !cost.is(Road.SEAL.get())).toList());
        if (!player.getInventory().add(recipe.output().copy())) {
            player.drop(recipe.output().copy(), false);
        }
        player.inventoryMenu.broadcastChanges();
        player.displayClientMessage(Component.translatable("message.sevenstars.write_scroll_success", recipe.displayName()), true);
    }

    private static boolean hasMaterials(ServerPlayer player, Skill skill) {
        return hasMaterials(player, skill.unlockCost());
    }

    private static boolean hasMaterials(ServerPlayer player, Iterable<ItemStack> costs) {
        for (ItemStack cost : costs) {
            if (player.getInventory().countItem(cost.getItem()) < cost.getCount()) {
                return false;
            }
        }
        return true;
    }

    private static void consumeMaterials(ServerPlayer player, Skill skill) {
        consumeMaterials(player, skill.unlockCost());
    }

    private static void consumeMaterials(ServerPlayer player, Iterable<ItemStack> costs) {
        if (player.isCreative()) {
            return;
        }
        for (ItemStack cost : costs) {
            player.getInventory().clearOrCountMatchingItems(stack -> stack.is(cost.getItem()), cost.getCount(), player.inventoryMenu.getCraftSlots());
        }
    }

    public static void copyUnlocked(PlayerSkillData target, Set<String> skills) {
        skills.forEach(target::unlock);
    }

    private static void unlockResolved(PlayerSkillData data, Skill skill) {
        data.unlock(skill.id());
        if (skill.unlocksSeries()) {
            data.unlockSeries(skill.series());
            SkillRegistry.skillsForSeries(skill.series()).forEach(seriesSkill -> data.unlock(seriesSkill.id()));
        }
    }

    private static Component unlockSuccessMessage(Skill skill) {
        if (skill.unlocksSeries()) {
            return Component.translatable("message.sevenstars.unlock_series_success", SkillEntryHelper.seriesDisplayName(skill.series()));
        }
        return Component.translatable("message.sevenstars.unlock_success", skill.displayName());
    }

    private static int effectiveCooldown(ServerPlayer player, Skill skill) {
        if (hasCooldownOverride(player)) {
            return 0;
        }
        return skill.cooldownTicks();
    }

    public static boolean hasCooldownOverride(ServerPlayer player) {
        return player.isCreative() && !player.hasEffect(ModEffects.ARMOR_BREAK.get()) && player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.COOLDOWN_CHESTPLATE.get());
    }

    public static boolean grantSkillDirect(ServerPlayer player, String skillId) {
        Optional<Skill> skillOptional = SkillRegistry.get(skillId);
        if (skillOptional.isEmpty()) return false;
        Skill skill = skillOptional.get();
        final boolean[] changed = {false};
        getData(player).ifPresent(data -> {
            if (!data.isUnlocked(skillId)) {
                unlockResolved(data, skill);
                sync(player);
                changed[0] = true;
            }
        });
        return changed[0];
    }
}
