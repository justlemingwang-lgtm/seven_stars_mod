package com.example.examplemod.block;

import com.example.examplemod.ExampleMod;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;

/** Existing creative preview blocks place the same templates used by world generation. */
public final class FirstStarSiteBlock extends Block {
    private final ResourceLocation templateId;

    public FirstStarSiteBlock(String name, Properties properties) {
        super(properties);
        templateId = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, name);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (!(level instanceof ServerLevel server) || !(placer instanceof Player player) || !player.isCreative()) return;
        server.getStructureManager().get(templateId).ifPresent(template -> {
            var size = template.getSize();
            BlockPos origin = pos.offset(-size.getX() / 2, -1, 1 - size.getZ());
            BlockPos corner = origin.offset(size.getX() - 1, size.getY() - 1, size.getZ() - 1);
            // Leave room in front of the entrance and never overwrite existing builds or containers.
            for (BlockPos cell : BlockPos.betweenClosed(origin, corner)) {
                if (pos.equals(cell)) continue;
                BlockState existing = level.getBlockState(cell);
                if (level.isOutsideBuildHeight(cell) || !level.getWorldBorder().isWithinBounds(cell)
                        || existing.hasBlockEntity() || existing.getDestroySpeed(level, cell) < 0
                        || (!existing.canBeReplaced() && cell.getY() > origin.getY())) {
                    player.displayClientMessage(Component.translatable("message.sevenstars.site_obstructed",
                            size.getX(), size.getZ(), size.getY() - 1), true);
                    return;
                }
            }
            template.placeInWorld(server, origin, origin, new StructurePlaceSettings()
                    .setIgnoreEntities(false).setFinalizeEntities(true).setKeepLiquids(false),
                    server.random, Block.UPDATE_CLIENTS);
        });
    }
}
