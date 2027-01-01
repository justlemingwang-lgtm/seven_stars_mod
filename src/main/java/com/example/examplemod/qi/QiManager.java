package com.example.examplemod.qi;

import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.SyncSelfQiPacket;
import com.example.examplemod.network.SyncTargetQiPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.PacketDistributor;

import java.util.Optional;

public class QiManager {
    public static Optional<IQiData> getData(LivingEntity entity) {
        return entity.getCapability(QiProvider.QI_CAPABILITY).resolve();
    }

    public static int getQi(LivingEntity entity) {
        return getData(entity).map(IQiData::getQi).orElse(0);
    }

    public static int getMaxQi(LivingEntity entity) {
        return getData(entity).map(IQiData::getMaxQi).orElse(IQiData.DEFAULT_MAX_QI);
    }

    public static int collapseTicks(LivingEntity entity) {
        return getData(entity).map(IQiData::collapseTicks).orElse(0);
    }

    public static boolean collapsed(LivingEntity entity) {
        return collapseTicks(entity) > 0;
    }

    public static void setQi(LivingEntity entity, int value) {
        if (entity.level().isClientSide()) {
            return;
        }
        getData(entity).ifPresent(data -> {
            data.setQi(value);
            syncChanged(entity);
        });
    }

    public static void setMaxQi(LivingEntity entity, int value, boolean fillToMax) {
        if (entity.level().isClientSide()) {
            return;
        }
        getData(entity).ifPresent(data -> {
            data.setMaxQi(value);
            if (fillToMax) {
                data.setQi(data.getMaxQi());
            }
            syncChanged(entity);
        });
    }

    public static int addQi(LivingEntity entity, int amount) {
        if (entity.level().isClientSide()) {
            return 0;
        }
        return getData(entity).map(data -> {
            int added = data.addQi(amount);
            if (added > 0) {
                syncChanged(entity);
            }
            return added;
        }).orElse(0);
    }

    public static boolean consumeQi(LivingEntity entity, int amount) {
        if (entity.level().isClientSide()) {
            return false;
        }
        return getData(entity).map(data -> {
            boolean consumed = data.consumeQi(amount);
            if (consumed && amount > 0) {
                syncChanged(entity);
            }
            return consumed;
        }).orElse(false);
    }

    public static int drainQi(LivingEntity entity, int amount) {
        if (entity.level().isClientSide() || collapsed(entity)
                || entity instanceof com.example.examplemod.disorder.Warform boss && boss.impactWard()) {
            return 0;
        }
        return getData(entity).map(data -> {
            int drained = data.drainQi(com.example.examplemod.balance.Balance.directDrain(entity, amount));
            if (drained > 0) {
                syncChanged(entity);
            }
            return drained;
        }).orElse(0);
    }

    public static void syncGolden(ServerPlayer player) {
        boolean active = player.hasEffect(com.example.examplemod.registry.ModEffects.GOLDEN_BOWL.get());
        getData(player).ifPresent(data -> {
            boolean steel = com.example.examplemod.workshop.Workshop.steelSet(player)
                    && !com.example.examplemod.stage3.ArmorDisableManager.isArmorDisabled(player);
            boolean changed = data.setSteel(steel);
            changed |= data.setFruit(player.hasEffect(com.example.examplemod.registry.ModEffects.MANA_FRUIT.get()));
            if (data.setGolden(active) || changed) syncChanged(player);
        });
    }

    public static void syncSelf(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncSelfQiPacket(getQi(player), getMaxQi(player), collapseTicks(player)));
    }

    public static void syncTarget(ServerPlayer player, LivingEntity target) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncTargetQiPacket(target.getId(), getQi(target), getMaxQi(target), collapseTicks(target)));
    }

    static void syncChanged(LivingEntity entity) {
        if (entity instanceof ServerPlayer player) {
            syncSelf(player);
        }
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity),
                new SyncTargetQiPacket(entity.getId(), getQi(entity), getMaxQi(entity), collapseTicks(entity)));
    }
}
