package com.example.examplemod.hunt;

import com.example.examplemod.registry.ModItems;
import com.example.examplemod.stage3.ArmorDisableManager;
import com.example.examplemod.workshop.Workshop;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.npc.WanderingTrader;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class WanderingMage extends WanderingTrader {
    public WanderingMage(EntityType<? extends WanderingTrader> type, Level level) {
        super(type,level);
    }
    private void sell(int price,Item item,int count,int limit) {
        getOffers().add(new MerchantOffer(new ItemStack(Items.EMERALD,price),new ItemStack(item,count),limit,1,0));
    }
    @Override protected void updateTrades() {
        sell(32,Hunt.PAGE.get(),1,2);
        sell(12,Workshop.STEEL.get(),1,6);
        sell(28,ModItems.MAGIC_KILN.get(),1,1);
        sell(6,Hunt.FRUIT.get(),2,4);
        sell(8,ModItems.STAR_REIN_BELL.get(),1,1);
        getOffers().add(new MerchantOffer(new ItemStack(ModItems.QI_CRYSTAL_SHARD.get(),8),new ItemStack(Items.EMERALD,2),8,1,0));
        getOffers().add(new MerchantOffer(new ItemStack(ModItems.STAR_RUNE_SHARD.get(),3),new ItemStack(Items.EMERALD,5),6,1,0));
        getOffers().add(new MerchantOffer(new ItemStack(ModItems.SPELL_FRAGMENT.get(),2),new ItemStack(Items.EMERALD,4),6,1,0));
    }
    private static boolean robe(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem armor && armor.getMaterial()==Workshop.Metal.MAGE;
    }
    // One fixed roll per trader, checked for the current customer, even after a reload.
    public void prepareOffers(Player customer) {
        if (isTrading()) return;
        getOffers().removeIf(o->robe(o.getResult()));
        int roll=Math.floorMod(getUUID().hashCode(),8);
        if(roll>=4 || getPersistentData().getBoolean("MageSold")
                || !customer.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean("sevenstars_azure_dragon_reward"))return;
        var piece=ArmorItem.Type.values()[roll];
        Item item=ForgeRegistries.ITEMS.getValue(ResourceLocation.fromNamespaceAndPath("sevenstars","mage_"+piece.getName()));
        if(item!=null) sell(36,item,1,1);
    }
    @Override public InteractionResult mobInteract(Player player,InteractionHand hand) {
        if(!level().isClientSide())prepareOffers(player);
        return super.mobInteract(player,hand);
    }
    @Override public void notifyTrade(MerchantOffer offer) {
        if(robe(offer.getResult()))getPersistentData().putBoolean("MageSold",true);
        super.notifyTrade(offer);
    }
    public static boolean fullSet(Player player) {
        if(ArmorDisableManager.isArmorDisabled(player))return false;
        for(ArmorItem.Type type:ArmorItem.Type.values()) {
            ItemStack piece=player.getItemBySlot(type.getSlot());
            if(!robe(piece) || ((ArmorItem)piece.getItem()).getType()!=type)return false;
        }
        return true;
    }
    @SubscribeEvent public static void magic(LivingHurtEvent e) {
        var source=e.getSource();
        if(!source.is(DamageTypes.MAGIC) && !source.is(DamageTypes.INDIRECT_MAGIC)) return;
        if (source.getEntity() instanceof net.minecraft.world.entity.LivingEntity caster) {
            var power = caster.getEffect(com.example.examplemod.registry.ModEffects.ARCANE_POWER.get());
            if (power != null) e.setAmount(e.getAmount() * (1 + .1F * (power.getAmplifier() + 1)));
        }
        if(source.getEntity() instanceof Player p && fullSet(p))e.setAmount(e.getAmount()*1.2F);
        if(e.getEntity() instanceof Player p && fullSet(p))e.setAmount(e.getAmount()*.7F);
    }

    @SubscribeEvent public static void visit(TickEvent.LevelTickEvent e) {
        if(e.phase!=TickEvent.Phase.END || !(e.level instanceof ServerLevel l) || l.dimension()!=Level.OVERWORLD
                || l.getGameTime()%12000!=0 || !l.getGameRules().getBoolean(GameRules.RULE_DO_TRADER_SPAWNING)
                || !l.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING) || !l.random.nextBoolean()) return;
        var p=l.getRandomPlayer();
        if(p==null || !p.isAlive() || p.isSpectator() || !l.getEntitiesOfClass(WanderingMage.class,p.getBoundingBox().inflate(96)).isEmpty())return;
        for(int i=0;i<12;i++) {
            BlockPos at=p.blockPosition().offset(l.random.nextInt(65)-32,0,l.random.nextInt(65)-32);
            if(!l.hasChunkAt(at) || at.closerThan(p.blockPosition(),12) || !l.getWorldBorder().isWithinBounds(at))continue;
            at=l.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,at);
            if(Math.abs(p.getY()-at.getY())>15 || !l.getBlockState(at.below()).isValidSpawn(l,at.below(),Hunt.MAGE.get()))continue;
            var mage=Hunt.MAGE.get().create(l);
            if(mage==null)return;
            mage.moveTo(at,0,0);
            if(!l.noCollision(mage) || l.containsAnyLiquid(mage.getBoundingBox()))continue;
            mage.setDespawnDelay(48000);
            mage.setWanderTarget(p.blockPosition());
            mage.restrictTo(p.blockPosition(),16);
            l.addFreshEntity(mage);
            return;
        }
    }
}
