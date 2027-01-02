package com.example.examplemod.relic;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.MissingMappingsEvent;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class RelicEvents {
    // Old worlds stored a short-lived mob effect. New hits only use the skill disable timer.
    @SubscribeEvent public static void retiredBowlEffect(MissingMappingsEvent event) {
        for (var mapping : event.getMappings(Registries.MOB_EFFECT, ExampleMod.MODID)) {
            if (mapping.getKey().getPath().equals("bowl_sealed")) mapping.ignore();
        }
    }

    public static boolean hasWon(ServerPlayer player) {
        return player.isCreative() || player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG)
                .getBoolean("sevenstars_azure_dragon_reward");
    }

    public static void locate(ServerPlayer p, String name) {
        if (!eligible(p) || p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD
                || p.getCooldowns().isOnCooldown(p.getMainHandItem().getItem())) return;
        var tag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, name));
        p.getCooldowns().addCooldown(p.getMainHandItem().getItem(), 60);
        BlockPos target = p.serverLevel().findNearestMapStructure(tag, p.blockPosition(), 100, false);
        p.displayClientMessage(target == null ? Component.translatable("message.sevenstars.no_site")
                : Component.translatable("message.sevenstars.locate_" + name, target.getX(), target.getZ()), false);
    }

    static boolean eligible(ServerPlayer p) {
        if (hasWon(p)) return true;
        p.displayClientMessage(Component.translatable("message.sevenstars.defeat_first"), true);
        return false;
    }

    public static void grantScales(ServerPlayer p) {
        grantScales(p,p.getInventory()::placeItemBackInInventory);
    }

    public static void grantScales(ServerPlayer p, java.util.function.Consumer<ItemStack> give) {
        CompoundTag tag = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!tag.getBoolean("sevenstars_azure_dragon_reward")) return;
        if (!tag.getBoolean("sevenstars_kiln_scales")) {
            tag.putBoolean("sevenstars_kiln_scales", true);
            give.accept(new ItemStack(ModItems.AZURE_DRAGON_SCALE.get(), 3));
        }
        if (!tag.getBoolean("sevenstars_workshop_reward")) {
            tag.putBoolean("sevenstars_workshop_reward", true);
            give.accept(new ItemStack(ModItems.AZURE_DRAGON_SCALE.get(), 6));
            give.accept(new ItemStack(com.example.examplemod.workshop.Workshop.TEMPLATE.get()));
        }
    }

    public static boolean learn(ServerPlayer player, RelicSkill skill) {
        if (!eligible(player)) return false;
        if (SkillManager.grantSkillDirect(player, skill.id()))
            player.displayClientMessage(Component.translatable("message.sevenstars.unlock_success", skill.displayName()), false);
        return true;
    }

    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) grantScales(p);
    }

    @SubscribeEvent public static void player(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer p) BowlItem.tick(p);
    }

    @SubscribeEvent public static void world(TickEvent.LevelTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.level instanceof ServerLevel level) ChainLinks.tick(level);
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) ChainLinks.unload(level);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void guard(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && p.isAlive() && event.getAmount() > 0
                && !p.isInvulnerableTo(event.getSource()) && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)
                && BowlItem.guarding(p)) {
            BowlItem.charge(p);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void interrupt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer p && event.getAmount() > 0 && BowlItem.isChanting(p))
            BowlItem.cancel(p);
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) BowlItem.cancel(p);
    }

    @SubscribeEvent public static void trialGear(LivingDropsEvent event) {
        if (event.getEntity().getPersistentData().contains(ShipTrial.SITE))
            event.getDrops().removeIf(drop -> drop.getItem().getItem() instanceof net.minecraft.world.item.ArmorItem);
    }

    @SubscribeEvent public static void friendlyFire(LivingAttackEvent event) {
        if (!(event.getSource().getEntity() instanceof Mob shooter)) return;
        var target = event.getEntity().getPersistentData();
        var attacker = shooter.getPersistentData();
        if (target.contains(ShipTrial.SITE) && attacker.contains(ShipTrial.SITE)
                && target.getLong(ShipTrial.SITE) == attacker.getLong(ShipTrial.SITE)) event.setCanceled(true);
    }

    @SubscribeEvent public static void staleTrialMob(LivingEvent.LivingTickEvent event) {
        var e = event.getEntity();
        if (e.tickCount % 40 != 0 || !(e instanceof Mob) || !(e.level() instanceof ServerLevel level)
                || !e.getPersistentData().contains(ShipTrial.SITE)) return;
        var seal = BlockPos.of(e.getPersistentData().getLong(ShipTrial.SITE));
        if (level.hasChunkAt(seal) && (!(level.getBlockEntity(seal) instanceof ShipTrial trial) || !trial.owns(e.getUUID())))
            e.discard();
    }

    @SubscribeEvent public static void spawn(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && (event.getEntity() instanceof Projectile
                || event.getEntity() instanceof AzureEchoEntity || event.getEntity() instanceof SkillEffectEntity))
            TrialAttack.inherit(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST) public static void death(LivingDeathEvent event) {
        LivingEntity mob = event.getEntity();
        if (!(mob.level() instanceof ServerLevel level) || !mob.getPersistentData().contains(ShipTrial.SITE)) return;
        BlockPos seal = BlockPos.of(mob.getPersistentData().getLong(ShipTrial.SITE));
        if (!(level.getBlockEntity(seal) instanceof ShipTrial trial)) return;
        var source = event.getSource();
        Entity attacker = source.getEntity();
        UUID key = TrialAttack.current();
        boolean credit = key != null || attacker instanceof ServerPlayer
                || attacker instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer;
        if (key == null && source.getDirectEntity() instanceof Projectile shot) key = shot.getUUID();
        if (key == null) key = new UUID(level.getGameTime(), attacker == null ? 0 : attacker.getId());
        trial.death(mob, key, credit);
    }
}
