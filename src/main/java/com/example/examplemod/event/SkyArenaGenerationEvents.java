package com.example.examplemod.event;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.registry.ModBlocks;
import com.example.examplemod.worldgen.structure.SkyArenaStructure;
import com.example.examplemod.worldgen.structure.SkyArenaStructurePiece;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Repairs located sky-arena starts whose templates were not written into their chunks. */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class SkyArenaGenerationEvents {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<ServerLevel, Map<Long, StructureStart>> PENDING = new ConcurrentHashMap<>();

    private SkyArenaGenerationEvents() {
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || level.dimension() != Level.OVERWORLD
                || !(event.getChunk() instanceof LevelChunk chunk)) {
            return;
        }
        Structure structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE)
                .get(SkyArenaStructure.ID);
        if (structure == null) return;
        StructureStart start = chunk.getStartForStructure(structure);
        if (start == null || !start.isValid() || !start.getChunkPos().equals(chunk.getPos())) return;

        // Server.execute can run inline inside ChunkEvent.Load. Reading the loading chunk
        // there can wait on the same chunk's unfinished future during spawn preparation.
        PENDING.computeIfAbsent(level, ignored -> new ConcurrentHashMap<>())
                .putIfAbsent(start.getChunkPos().toLong(), start);
    }

    @SubscribeEvent
    public static void afterLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        Map<Long, StructureStart> pending = PENDING.remove(level);
        if (pending == null) return;
        for (StructureStart start : pending.values()) {
            ChunkPos pos = start.getChunkPos();
            if (level.hasChunk(pos.x, pos.z)) ensureTemplatesPresent(level, start);
        }
    }

    @SubscribeEvent
    public static void onUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) PENDING.remove(level);
    }

    private static void ensureTemplatesPresent(ServerLevel level, StructureStart start) {
        BoundingBox bounds = start.getBoundingBox();
        BlockPos boundsCenter = bounds.getCenter();
        int floorY = bounds.minY() + SkyArenaStructure.FLOOR_LEVEL_IN_TEMPLATE;
        BlockPos centerAtFloor = new BlockPos(boundsCenter.getX(), floorY, boundsCenter.getZ());
        BlockPos containerPos = centerAtFloor.above();
        if (level.getBlockState(containerPos).is(ModBlocks.AZURE_SOUL_CONTAINER.get())) return;

        int originY = floorY - SkyArenaStructure.FLOOR_LEVEL_IN_TEMPLATE;
        int placed = 0;
        for (SkyArenaStructure.TemplatePlacement template : SkyArenaStructure.templates()) {
            BlockPos origin = new BlockPos(centerAtFloor.getX() + template.offsetX(), originY,
                    centerAtFloor.getZ() + template.offsetZ());
            if (SkyArenaStructurePiece.placeDirect(level, template.name(), origin)) placed++;
        }
        LOGGER.warn("Repaired empty sky arena start at {}: placed {}/9 templates", centerAtFloor, placed);
    }
}
