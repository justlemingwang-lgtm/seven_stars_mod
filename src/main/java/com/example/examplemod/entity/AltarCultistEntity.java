package com.example.examplemod.entity;

import com.example.examplemod.block.GoatHornAltarBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;

public class AltarCultistEntity extends AncientCultistEntity {
    private BlockPos altarPos;

    public AltarCultistEntity(EntityType<? extends AltarCultistEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 48.0D).add(Attributes.ARMOR, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.FOLLOW_RANGE, 28.0D).add(Attributes.KNOCKBACK_RESISTANCE, 0.2D);
    }

    public void guard(BlockPos pos) {
        altarPos = pos.immutable();
        setPersistenceRequired();
        restrictTo(altarPos, 9);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide() || altarPos == null || !isAlive() || !level().hasChunkAt(altarPos)) return;
        if (!(level().getBlockEntity(altarPos) instanceof GoatHornAltarBlockEntity altar)
                || !altar.guardsAltar(getUUID())) {
            discard();
        } else if (!altarPos.closerToCenterThan(position(), 14) || getY() < altarPos.getY() - 4) {
            getNavigation().stop();
            teleportTo(altarPos.getX() + 0.5, altarPos.getY() + 1, altarPos.getZ() + 0.5);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && !level().isClientSide() && altarPos != null
                && level().getBlockEntity(altarPos) instanceof GoatHornAltarBlockEntity altar) {
            altar.guardianDefeated(getUUID());
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (altarPos != null) tag.putLong("guarded_altar", altarPos.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("guarded_altar")) guard(BlockPos.of(tag.getLong("guarded_altar")));
    }

    @Override protected float rangedDamage() { return 8.0F; }
    @Override protected int rangedDelay() { return 120; }
}
