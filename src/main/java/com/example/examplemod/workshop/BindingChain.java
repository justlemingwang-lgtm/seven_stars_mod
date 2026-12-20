package com.example.examplemod.workshop;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.network.ChainPacket;
import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.skill.SkillSeries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import java.util.*;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class BindingChain extends Item {
    private static final String FIRST = "FirstVehicle", NEXT = "sevenstars_tow_next", PREV = "sevenstars_tow_prev";
    private static final Map<Entity, Pull> PULLS = new WeakHashMap<>();
    private static final Set<Entity> TOWING = Collections.newSetFromMap(new WeakHashMap<>());
    private record Pull(UUID owner, long end) {}

    public BindingChain() { super(new Properties().stacksTo(1)); }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.sevenstars.chain"));
    }
    private static boolean vehicle(Entity e) { return e instanceof Boat || e instanceof AbstractMinecart; }
    private static boolean clear(Entity a, Entity b) {
        return a.level().clip(new net.minecraft.world.level.ClipContext(a.getEyePosition(), b.getBoundingBox().getCenter(),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, a))
                .getType() == HitResult.Type.MISS;
    }
    private static boolean allowed(ServerPlayer p, Entity e) {
        return e != p && e.isAlive() && !e.isSpectator() && !p.isPassengerOfSameVehicle(e)
                && (!(e instanceof Player target) || !target.isCreative() && p.canHarmPlayer(target)
                && p.serverLevel().getServer().isPvpAllowed());
    }
    public static Entity aimed(ServerPlayer p) {
        Vec3 from = p.getEyePosition(), end = p.pick(32, 1, false).getLocation();
        Entity result = null;
        double best = from.distanceToSqr(end);
        for (Entity e : p.level().getEntities(p, new AABB(from, end).inflate(.4), e -> allowed(p, e))) {
            AABB box = e.getBoundingBox().inflate(.18);
            Vec3 hit = box.contains(from) ? from : box.clip(from, end).orElse(null);
            if (hit != null && from.distanceToSqr(hit) < best && clear(p, e)) {
                best = from.distanceToSqr(hit);
                result = e;
            }
        }
        return result;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level world, Player p, InteractionHand hand) {
        var stack = p.getItemInHand(hand);
        if (p instanceof ServerPlayer player) activate(player, stack, aimed(player));
        return InteractionResultHolder.sidedSuccess(stack, world.isClientSide);
    }

    // Vanilla boats and minecarts normally consume use before Item.use.
    @SubscribeEvent public static void direct(PlayerInteractEvent.EntityInteract event) {
        if (!event.getItemStack().is(Workshop.CHAIN.get())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        if (event.getEntity() instanceof ServerPlayer p) activate(p, event.getItemStack(), event.getTarget());
    }

    private static void tell(ServerPlayer p, String key) { p.displayClientMessage(Component.translatable("message.sevenstars." + key), true); }
    public static void activate(ServerPlayer p, ItemStack stack, Entity e) {
        if (p.getCooldowns().isOnCooldown(stack.getItem()) || p.isSpectator()) return;
        if (!SkillManager.getData(p).map(data -> data.isSeriesUnlocked(SkillSeries.IRON_CHAIN)).orElse(false)) {
            tell(p, "chain_learn");
            return;
        }
        if (e != null && (!allowed(p, e) || !clear(p, e) || e.getBoundingBox().distanceToSqr(p.getEyePosition()) > 1024)) return;
        if (p.isShiftKeyDown()) {
            var tag = stack.getOrCreateTag();
            Entity a = tag.hasUUID(FIRST) ? p.serverLevel().getEntity(tag.getUUID(FIRST)) : null;
            tag.remove(FIRST);
            if (e == null) { tell(p, "chain_cancel"); return; }
            if (!vehicle(e)) { tell(p, "chain_vehicle"); return; }
            if (a == e) {
                disconnect(p.serverLevel(), e);
                tell(p, "chain_detach");
            } else if (a == null || !vehicle(a)) {
                tag.putUUID(FIRST, e.getUUID());
                tell(p, "chain_first");
            } else if (!connect(a, e)) { tell(p, "chain_distance"); return; }
            else tell(p, "chain_join");
        } else {
            if (e == null) { tell(p, "chain_miss"); return; }
            PULLS.put(e, new Pull(p.getUUID(), p.level().getGameTime() + 45));
            p.getCooldowns().addCooldown(stack.getItem(), 12);
        }
        p.level().playSound(null, p.blockPosition(), SoundEvents.CHAIN_PLACE, p.getSoundSource(), 1, 1);
    }

    public static boolean connect(Entity a, Entity b) {
        if (!(a.level() instanceof ServerLevel level) || a.level() != b.level() || a == b || !vehicle(a) || !vehicle(b)
                || a.distanceToSqr(b) > 144 || !clear(a, b) || a.getPersistentData().hasUUID(NEXT)
                || b.getPersistentData().hasUUID(PREV)) return false;
        Set<UUID> seen = new HashSet<>();
        for (Entity node = b; node != null; node = neighbor(level, node, NEXT)) {
            if (node == a || !seen.add(node.getUUID())) return false;
        }
        a.getPersistentData().putUUID(NEXT, b.getUUID());
        b.getPersistentData().putUUID(PREV, a.getUUID());
        TOWING.add(a);
        return true;
    }
    private static Entity neighbor(ServerLevel level, Entity e, String key) {
        var tag = e.getPersistentData();
        return tag.hasUUID(key) ? level.getEntity(tag.getUUID(key)) : null;
    }
    private static void unlink(Entity a, Entity b) {
        if (a != null) { a.getPersistentData().remove(NEXT); TOWING.remove(a); }
        if (b != null) b.getPersistentData().remove(PREV);
    }
    private static void disconnect(ServerLevel level, Entity e) {
        Entity a = neighbor(level, e, PREV), b = neighbor(level, e, NEXT);
        unlink(a != null && neighbor(level, a, NEXT) == e ? a : null, e);
        unlink(e, b != null && neighbor(level, b, PREV) == e ? b : null);
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent event) {
        Entity e = event.getEntity();
        if (event.getLevel() instanceof ServerLevel && vehicle(e) && e.getPersistentData().hasUUID(NEXT)) TOWING.add(e);
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity e = event.getEntity();
        PULLS.remove(e);
        if (!vehicle(e)) return;
        TOWING.remove(e);
        if (e.getRemovalReason() != null && e.getRemovalReason().shouldDestroy()) disconnect(level, e);
    }
    private static void draw(Entity a, Entity b) {
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> a), new ChainPacket(a.getId(), b.getId()));
    }
    @SubscribeEvent public static void tick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        long now = level.getGameTime();
        PULLS.entrySet().removeIf(entry -> {
            Entity e = entry.getKey();
            if (e.level() != level) return false;
            if (!(level.getPlayerByUUID(entry.getValue().owner) instanceof ServerPlayer p) || !p.isAlive()
                    || !allowed(p, e) || !clear(p, e) || now >= entry.getValue().end || e.distanceToSqr(p) > 36 * 36) return true;
            Vec3 delta = p.position().add(0, .25, 0).subtract(e.position());
            if (delta.lengthSqr() < 1.5) {
                e.setDeltaMovement(e.getDeltaMovement().scale(.1));
                e.hurtMarked = true;
                return true;
            }
            if (now % 4 == 0) draw(p, e);
            e.setDeltaMovement(delta.normalize().scale(Math.min(1.3, delta.length() * .5)));
            e.hurtMarked = true;
            return false;
        });
        for (Entity a : List.copyOf(TOWING)) {
            if (a.level() != level) continue;
            Entity b = neighbor(level, a, NEXT);
            if (b == null) continue; // The other chunk may still be loading.
            if (neighbor(level, b, PREV) != a) { unlink(a, null); continue; }
            Vec3 delta = a.position().subtract(b.position());
            if (delta.lengthSqr() > 24 * 24) { unlink(a, b); continue; }
            if (now % 4 == 0) draw(a, b);
            if (delta.lengthSqr() > 9) {
                Vec3 direction = delta.normalize();
                double pull = Math.min(.12, (delta.length() - 3) * .05);
                if (b.getDeltaMovement().dot(direction) < .55) {
                    b.setDeltaMovement(b.getDeltaMovement().add(direction.scale(pull)));
                    b.hurtMarked = true;
                }
            }
        }
    }
}
