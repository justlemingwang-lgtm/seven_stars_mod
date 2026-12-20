package com.example.examplemod.relic;

import com.example.examplemod.registry.ModBlockEntities;
import com.example.examplemod.registry.ModBlocks;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.registry.ModEntities;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.skill.SkillSeries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import com.example.examplemod.stage2.QiDamageRules;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class ShipTrial extends BlockEntity {
    static final String SITE = "sevenstars_ship";
    static final ResourceLocation REWARD = ResourceLocation.fromNamespaceAndPath("sevenstars", "gameplay/warship_trial");
    private static final UUID FREE = new UUID(0, 0);
    private final Map<UUID, UUID> enemies = new LinkedHashMap<>();
    private final Map<UUID, UUID> mounts = new HashMap<>();
    private final Set<UUID> party = new HashSet<>();
    private final Map<UUID, Death> pending = new LinkedHashMap<>();
    private final Set<UUID> punished = new HashSet<>();
    private record Death(UUID attack, boolean credited) {}
    private int wave, wait, warmup;
    private boolean armed, cleared, duel, won;
    private UUID warden;
    private static final ResourceLocation TROPHY = ResourceLocation.fromNamespaceAndPath("sevenstars", "chests/warship/warden");

    public ShipTrial(BlockPos pos, BlockState state) { super(ModBlockEntities.SHIP_SEAL.get(), pos, state); }
    private ServerLevel world() { return (ServerLevel) level; }
    BlockPos local(int side, int forward, int height) {
        Direction dir = getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING);
        return worldPosition.relative(dir, forward).relative(dir.getClockWise(), side).above(height);
    }

    private AABB room() {
        return new AABB(local(-7,5,1).getCenter(), local(7,21,5).getCenter()).inflate(.5);
    }

    private void gate(boolean open) {
        for (int x = -1; x <= 1; x++) for (int y = 1; y <= 3; y++) {
            BlockPos cell = local(x,4,y);
            if (open && level.getBlockState(cell).is(ModBlocks.SEALED_RIB.get())) level.removeBlock(cell, false);
            if (!open && level.getBlockState(cell).isAir())
                level.setBlock(cell, ModBlocks.SEALED_RIB.get().defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    BlockPos center() { return local(0, TrialAltar.DISTANCE, 0); }

    private void ensureAltar() {
        // Upgrade older ships without replacing any player-placed blocks.
        fixture(local(0, 22, 2), ModBlocks.DUEL_BELL.get());
        for (int side : new int[]{-8, 8}) fixture(local(side, 13, 1), ModBlocks.MOORING_POST.get());
        BlockPos pos = center();
        if (!level.hasChunkAt(pos)) return;
        BlockState floor = level.getBlockState(pos);
        if (floor.is(ModBlocks.SEALED_HULL.get()) || floor.is(ModBlocks.SEALED_RIB.get()))
            level.setBlock(pos, ModBlocks.TRIAL_ALTAR.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    private void fixture(BlockPos pos, Block device) {
        if (!level.hasChunkAt(pos)) return;
        BlockState old = level.getBlockState(pos);
        if (old.is(ModBlocks.SEALED_RIB.get()) || old.is(ModBlocks.SEALED_HULL.get()))
            level.setBlock(pos, device.defaultBlockState(), Block.UPDATE_ALL);
    }

    void challenge(ServerPlayer player) {
        if (!room().contains(player.position()) || !RelicEvents.eligible(player)) return;
        if (won) {
            player.displayClientMessage(Component.translatable("message.sevenstars.duel_won"), true);
            return;
        }
        if (!cleared && !SkillManager.getData(player).map(data -> data.isSeriesUnlocked(SkillSeries.IRON_CHAIN)).orElse(false)) {
            player.displayClientMessage(Component.translatable("message.sevenstars.duel_locked"), true);
            return;
        }
        if (armed || !party.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.sevenstars.trial_busy"), true);
            return;
        }
        start(player, true);
    }

    void releasePost(ServerPlayer player, BlockPos pos) {
        if (warden != null && party.contains(player.getUUID()) && room().contains(player.position())
                && (pos.equals(local(-8, 13, 1)) || pos.equals(local(8, 13, 1)))
                && world().getEntity(warden) instanceof ChainWarden guard) guard.breakRing();
    }

    private void duelTick(List<ServerPlayer> present) {
        if (warden == null) {
            ChainWarden guard = ModEntities.CHAIN_WARDEN.get().create(world());
            if (guard == null) { reset(false); return; }
            prepare(guard, new int[]{0, 10});
            if (!world().noCollision(guard) || !world().addFreshEntity(guard)) { reset(false); return; }
            warden = guard.getUUID();
            warmup = 0;
            setChanged();
        }
        if (pending.containsKey(warden)) {
            won = true;
            BlockPos chest = local(2, 21, 1);
            if (level.isEmptyBlock(chest) && level.isEmptyBlock(chest.above())
                    && level.setBlock(chest, Blocks.CHEST.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING,
                    getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).getOpposite()), Block.UPDATE_ALL)
                    && level.getBlockEntity(chest) instanceof ChestBlockEntity box) {
                box.setLootTable(TROPHY, level.random.nextLong());
            } else {
                giveLoot(present.get(0), TROPHY);
            }
            present.forEach(p -> p.displayClientMessage(Component.translatable("message.sevenstars.duel_clear"), false));
            reset(false);
        } else if (world().getEntity(warden) instanceof ChainWarden guard && guard.isAlive()) {
            warmup = 0;
            if (!room().contains(guard.position())) move(guard, 0, 13);
            guard.fight(present);
        } else if (++warmup > 100) reset(false);
    }

    private boolean ready(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || !RelicEvents.eligible(p)) return false;
        if (!party.isEmpty() || armed) {
            p.displayClientMessage(Component.translatable("message.sevenstars.trial_busy"), true);
            return false;
        }
        if (!QiDamageRules.wears(p, ModItems.POTTERY_BOWL.get()) && !p.getMainHandItem().is(ModItems.POTTERY_BOWL.get())
                && !p.getOffhandItem().is(ModItems.POTTERY_BOWL.get())) {
            p.displayClientMessage(Component.translatable("message.sevenstars.need_bowl"), true);
            return false;
        }
        return true;
    }

    void open(ServerPlayer p) {
        if (!ready(p)) return;
        ensureAltar();
        gate(true);
        level.playSound(null, worldPosition, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1, 0.6F);
        p.displayClientMessage(Component.translatable("message.sevenstars.enter_trial"), false);
    }

    void activate(ServerPlayer p) {
        if (!room().contains(p.position()) || !ready(p)) return;
        start(p, false);
    }

    private void start(ServerPlayer p, boolean challenge) {
        if (level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            p.displayClientMessage(Component.translatable("message.sevenstars.peaceful"), true);
            return;
        }
        duel = challenge;
        if (duel) level.playSound(null, local(0,22,2), SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1, .65F);
        armed = true;
        warmup = 0;
        wait = 600;
        level.playSound(null, center(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1, 1.25F);
        players().forEach(member -> member.displayClientMessage(Component.translatable(duel ? "message.sevenstars.duel_start" : "message.sevenstars.trial_start"), true));
        setChanged();
    }

    static void reward(ServerPlayer player) {
        giveLoot(player, REWARD);
    }

    private static void giveLoot(ServerPlayer player, ResourceLocation loot) {
        var level = player.serverLevel();
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .create(LootContextParamSets.GIFT);
        var table = level.getServer().getLootData().getLootTable(loot);
        for (var stack : table.getRandomItems(params)) player.getInventory().placeItemBackInInventory(stack);
    }

    void death(LivingEntity victim, UUID attack, boolean credited) {
        if (victim.getUUID().equals(warden) || enemies.containsKey(victim.getUUID())) pending.put(victim.getUUID(), new Death(attack, credited));
    }

    boolean owns(UUID id) { return id.equals(warden) || enemies.containsKey(id) || mounts.containsValue(id); }

    private List<ServerPlayer> players() {
        return world().getEntitiesOfClass(ServerPlayer.class, room(), p -> p.isAlive() && !p.isSpectator()
                && RelicEvents.hasWon(p) && (party.isEmpty() || party.contains(p.getUUID())));
    }

    void tick() {
        if (!armed && party.isEmpty()) return;
        ServerLevel server = world();
        if (!server.hasChunkAt(local(-8, 22, 0)) || !server.hasChunkAt(local(8, 22, 0))
                || !server.hasChunkAt(local(-8, 2, 0)) || !server.hasChunkAt(local(8, 2, 0))) return;
        if (armed) {
            if (--wait <= 0) { armed = false; gate(true); setChanged(); return; }
            List<ServerPlayer> present = players();
            if (present.isEmpty()) { warmup = 0; return; }
            if (++warmup < 60) return;
            // Do not close the bulkhead on someone entering behind the group.
            if (!server.getEntitiesOfClass(ServerPlayer.class, new AABB(local(-1,4,1).getCenter(),
                    local(1,4,3).getCenter()).inflate(.5), p -> !p.isSpectator()).isEmpty()) return;
            if (server.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
                present.forEach(p -> p.displayClientMessage(Component.translatable("message.sevenstars.peaceful"), true));
                warmup = 0;
                return;
            }
            present.forEach(p -> party.add(p.getUUID()));
            armed = false;
            gate(false);
            wait = 10;
            setChanged();
        }
        List<ServerPlayer> present = players();
        if (present.isEmpty() || server.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            reset(false);
            return;
        }
        if (wait > 0 && --wait > 0) return;
        if (duel) { duelTick(present); return; }
        if (enemies.isEmpty()) {
            if (!spawn(present)) reset(false);
            return;
        }
        // Snapshot all deaths first. Never turn a second victim of the same sweep into a safe kill.
        int rewards = 0;
        boolean changed = false;
        for (var it = enemies.entrySet().iterator(); it.hasNext();) {
            var entry = it.next();
            Entity entity = server.getEntity(entry.getKey());
            Death death = pending.get(entry.getKey());
            if (entity instanceof LivingEntity mob && mob.isAlive()) continue;
            if (death == null) {
                // Wait for the entity section on reload. A missing mob cannot count as a kill.
                if (++warmup > 120) reset(false);
                return;
            }
            removeMount(entry.getKey());
            it.remove();
            changed = true;
            UUID owner = entry.getValue();
            if (FREE.equals(owner)) {
                if (death.credited) rewards++;
            } else if (death.credited && server.getPlayerByUUID(owner) instanceof ServerPlayer p
                    && present.contains(p) && backlash(p, death.attack)) {
                p.displayClientMessage(Component.translatable("message.sevenstars.backlash"), true);
            }
        }
        pending.clear();
        warmup = 0;
        present = players();
        if (present.isEmpty()) { reset(false); return; }
        Set<UUID> active = new HashSet<>();
        present.forEach(p -> active.add(p.getUUID()));
        for (var e : enemies.entrySet()) {
            if (!FREE.equals(e.getValue()) && !active.contains(e.getValue())) { e.setValue(FREE); changed = true; }
        }
        if (!enemies.isEmpty() && !enemies.containsValue(FREE)) rewards = Math.max(1, rewards);
        while (rewards-- > 0) {
            List<UUID> bound = enemies.keySet().stream().filter(k -> !FREE.equals(enemies.get(k))).toList();
            if (bound.isEmpty()) break;
            UUID freed = bound.get(server.random.nextInt(bound.size()));
            enemies.put(freed, FREE);
            if (server.getEntity(freed) instanceof Mob mob)
                server.playSound(null, mob.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1, 1.35F);
        }
        if (changed) setChanged();
        if (enemies.isEmpty()) {
            if (++wave == 3) {
                for (ServerPlayer p : present) {
                    RelicEvents.learn(p, RelicSkill.WHIP);
                    reward(p);
                    p.displayClientMessage(Component.translatable("message.sevenstars.trial_done"), false);
                }
                reset(true);
            } else {
                wait = 60;
                setChanged();
            }
            return;
        }
        long now = server.getGameTime();
        Vec3 center = Vec3.atBottomCenterOf(local(0,13,1));
        for (var pair : mounts.entrySet()) {
            if (!(server.getEntity(pair.getKey()) instanceof Mob rider)
                    || !(server.getEntity(pair.getValue()) instanceof Mob mount) || !mount.isAlive()) continue;
            if (!room().contains(mount.position())) move(mount, 0, 13);
            if (!rider.isPassenger() && mount.getPassengers().isEmpty()) rider.startRiding(mount, true);
            ServerPlayer target = rider.getTarget() instanceof ServerPlayer current && present.contains(current)
                    ? current : present.get(Math.floorMod(rider.getId(), present.size()));
            if (rider.getTarget() != target) rider.setTarget(target);
            TrialWave.steer(mount, rider, target, center, now);
        }
        if (wave == 1) {
            TrialWave.spread(enemies.keySet().stream().map(server::getEntity)
                    .filter(Mob.class::isInstance).map(Mob.class::cast).filter(Mob::isAlive).toList());
        }
        if (now % 4 == 0) {
            for (var e : enemies.entrySet()) {
                if (!(server.getEntity(e.getKey()) instanceof Mob mob)) continue;
                if (!mob.isPassenger() && !room().contains(mob.position())) move(mob, 0, 13);
                if (server.getPlayerByUUID(e.getValue()) instanceof ServerPlayer owner) ChainLinks.mark(server, owner, mob);
            }
        }
    }

    boolean backlash(LivingEntity victim, UUID attack) {
        if (!punished.add(attack)) return false;
        ChainLinks.lethal(victim, null);
        return true;
    }

    private void move(Mob mob, int x, int z) {
        Vec3 point = Vec3.atBottomCenterOf(local(x,z,1));
        mob.moveTo(point.x,point.y,point.z,0,0);
    }

    private void removeMount(UUID rider) {
        UUID id = mounts.remove(rider);
        if (id != null && world().getEntity(id) instanceof Mob mount && mount.isAlive()) mount.discard();
    }

    private void prepare(Mob mob, int[] point) {
        move(mob, point[0], point[1]);
        mob.setPersistenceRequired();
        mob.getPersistentData().putLong(SITE, worldPosition.asLong());
    }

    private boolean spawn(List<ServerPlayer> players) {
        ServerLevel server = world();
        // Stagger wave two along the outside of the hold. Slot four is the mounted captain.
        int[][] positions = wave == 1
                ? new int[][]{{-5,16},{5,16},{-5,10},{5,10},{0,20},{0,6}}
                : new int[][]{{-5,16},{5,16},{-4,10},{4,10},{0,18},{0,12},{-6,13},{6,13}};
        int count = 4 + 2 * wave;
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < count; i++) order.add(i);
        Collections.shuffle(order, new Random(server.random.nextLong()));
        for (int i = 0; i < count; i++) {
            int slot = order.get(i);
            Mob mob = TrialWave.fighter(server, wave, slot);
            if (mob == null) return false;
            prepare(mob, positions[slot]);
            Mob mount = TrialWave.mount(server, wave, slot);
            if (mount != null) {
                prepare(mount, positions[slot]);
                if (wave == 2) mount.setPos(mount.getX(), mount.getY() + 1.7, mount.getZ());
                if (!server.addFreshEntity(mount)) return false;
                mounts.put(mob.getUUID(), mount.getUUID());
                if (!mob.startRiding(mount, true)) return false;
            }
            ServerPlayer assigned = players.get(i % players.size());
            mob.setTarget(assigned);
            if (!server.addFreshEntity(mob)) return false;
            enemies.put(mob.getUUID(), i < 2 ? FREE : assigned.getUUID());
            if (i >= 2) ChainLinks.mark(server, assigned, mob);
        }
        warmup = 0;
        punished.clear();
        players.forEach(p -> p.displayClientMessage(Component.translatable("message.sevenstars.wave", wave + 1), false));
        setChanged();
        return true;
    }

    private void reset(boolean completed) {
        if (warden != null && world().getEntity(warden) instanceof ChainWarden guard) guard.discard();
        warden = null;
        duel = false;
        if (completed) cleared = true;
        for (UUID rider : List.copyOf(mounts.keySet())) removeMount(rider);
        for (UUID id : enemies.keySet()) if (world().getEntity(id) instanceof Mob mob) mob.discard();
        enemies.clear();
        pending.clear();
        party.clear();
        punished.clear();
        if (completed) wave = 0;
        ensureAltar();
        armed = false;
        wait = warmup = 0;
        gate(true);
        setChanged();
    }

    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putBoolean("Cleared", cleared);
        tag.putBoolean("Duel", duel);
        tag.putBoolean("WardenDefeated", won);
        if (warden != null) tag.putUUID("Warden", warden);
        tag.putInt("Wave", wave);
        tag.putInt("Wait", wait);
        tag.putBoolean("Armed", armed);
        ListTag roster = new ListTag();
        enemies.forEach((id, owner) -> {
            CompoundTag row = new CompoundTag();
            row.putUUID("Mob", id);
            row.putUUID("Owner", owner);
            if (mounts.containsKey(id)) row.putUUID("Mount", mounts.get(id));
            roster.add(row);
        });
        tag.put("Roster", roster);
        saveIds(tag, "Party", party);
    }
    private static void saveIds(CompoundTag tag, String name, Set<UUID> ids) {
        ListTag list = new ListTag();
        ids.forEach(id -> list.add(NbtUtils.createUUID(id)));
        tag.put(name, list);
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        cleared = tag.getBoolean("Cleared");
        won = tag.getBoolean("WardenDefeated");
        duel = tag.getBoolean("Duel");
        warden = tag.hasUUID("Warden") ? tag.getUUID("Warden") : null;
        wave = tag.getInt("Wave");
        wait = tag.getInt("Wait");
        armed = tag.getBoolean("Armed");
        enemies.clear();
        mounts.clear();
        for (Tag value : tag.getList("Roster", Tag.TAG_COMPOUND)) {
            CompoundTag row = (CompoundTag) value;
            enemies.put(row.getUUID("Mob"), row.getUUID("Owner"));
            if (row.hasUUID("Mount")) mounts.put(row.getUUID("Mob"), row.getUUID("Mount"));
        }
        party.clear();
        for (Tag id : tag.getList("Party", Tag.TAG_INT_ARRAY)) party.add(NbtUtils.loadUUID(id));
    }
}
