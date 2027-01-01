package com.example.examplemod.disorder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

public final class IslandBiomes extends BiomeSource {
    public static final Codec<IslandBiomes> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Biome.CODEC.fieldOf("life").forGetter(s -> s.biomes.get(0)),
            Biome.CODEC.fieldOf("rain").forGetter(s -> s.biomes.get(1)),
            Biome.CODEC.fieldOf("shards").forGetter(s -> s.biomes.get(2)),
            Biome.CODEC.fieldOf("fire").forGetter(s -> s.biomes.get(3)),
            Biome.CODEC.fieldOf("canyon").forGetter(s -> s.biomes.get(4)),
            Biome.CODEC.fieldOf("waste").forGetter(s -> s.biomes.get(5)),
            // Worlds saved with six biomes have no "void" entry in level.dat.
            Biome.CODEC.optionalFieldOf("void").forGetter(s -> Optional.of(s.biomes.get(6))),
            RegistryOps.retrieveElement(Disorder.VOID_BIOME),
            Biome.CODEC.optionalFieldOf("wetland").forGetter(s -> Optional.of(s.biomes.get(7))),
            RegistryOps.retrieveElement(Disorder.WETLAND)
    ).apply(instance, (life,rain,shards,fire,canyon,waste,sky,fallback,wetland,marsh) ->
            new IslandBiomes(life,rain,shards,fire,canyon,waste,sky.orElse(fallback),wetland.orElse(marsh))));

    private final List<Holder<Biome>> biomes;
    private volatile Archipelago map = new Archipelago(0);
    private IslandBiomes(Holder<Biome> life, Holder<Biome> rain, Holder<Biome> shards,
                         Holder<Biome> fire, Holder<Biome> canyon, Holder<Biome> waste, Holder<Biome> sky,
                         Holder<Biome> wetland) {
        biomes = List.of(life,rain,shards,fire,canyon,waste,sky,wetland);
    }
    void seed(long seed) { map = new Archipelago(seed); }
    Archipelago map() { return map; }

    @Override protected Codec<? extends BiomeSource> codec() { return CODEC; }
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return biomes.stream(); }
    @Override public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return biomes.get(map.quartBiome(x,z).ordinal());
    }
}
