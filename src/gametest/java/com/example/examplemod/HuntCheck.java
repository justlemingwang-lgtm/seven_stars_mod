package com.example.examplemod;

import com.example.examplemod.block.SoulCalmingLampBlock;
import com.example.examplemod.event.Stage2RaidEvents;
import com.example.examplemod.hunt.*;
import com.example.examplemod.registry.*;
import com.example.examplemod.skill.SevenStarScrollHelper;
import com.example.examplemod.qi.QiManager;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.PoweredRailBlock;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.*;
import java.util.UUID;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class HuntCheck {
    private static ServerPlayer player(GameTestHelper t) {
        var p=FakePlayerFactory.get(t.getLevel(),new GameProfile(UUID.randomUUID(),"HuntCheck"));
        p.moveTo(t.absolutePos(new BlockPos(3,2,3)),0,0);
        return p;
    }
    @GameTest(template="spellcheck")
    public static void scrollPage(GameTestHelper t) {
        var l=t.getLevel();
        var scroll=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        int base=SevenStarScrollHelper.getSlotCount(scroll);
        SevenStarScrollHelper.setSkill(scroll,0,"light_wave");
        scroll.setHoverName(net.minecraft.network.chat.Component.literal("Preserve me"));
        var grid=new net.minecraft.world.SimpleContainer(new ItemStack(Hunt.PAGE.get()),scroll,
                new ItemStack(ModItems.QI_CRYSTAL_SHARD.get()));
        var recipe=l.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING,grid,l).orElseThrow();
        var upgraded=recipe.assemble(grid,l.registryAccess());
        t.assertTrue(SevenStarScrollHelper.getSlotCount(upgraded)==base+1
                && !SevenStarScrollHelper.extended(scroll) && "light_wave".equals(SevenStarScrollHelper.getSkill(upgraded,0))
                && upgraded.getHoverName().getString().equals("Preserve me"),"Smithing lost data");
        SevenStarScrollHelper.setSkill(upgraded,base,"chop");
        grid.setItem(1,upgraded);
        t.assertTrue(!recipe.matches(grid,l) && "chop".equals(SevenStarScrollHelper.getSkill(upgraded,base)),"Extra slot");
        t.succeed();
    }

    @GameTest(template="spellcheck")
    public static void mageStock(GameTestHelper t) {
        var mage=Hunt.MAGE.get().create(t.getLevel());
        mage.setUUID(new UUID(0,1));
        var customer=player(t);
        var novice=player(t);
        mage.prepareOffers(customer);
        int stock=mage.getOffers().size();
        t.assertTrue(stock==8,"Basic stock");
        Stage2RaidEvents.unlock(customer);
        customer.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
                .putBoolean("sevenstars_azure_dragon_reward",true);
        mage.prepareOffers(customer);
        t.assertTrue(mage.getOffers().size()==stock+1,"Dragon reward");
        mage.prepareOffers(novice);
        t.assertTrue(mage.getOffers().size()==stock,"Novice saw armor");
        mage.prepareOffers(customer);
        mage.notifyTrade(mage.getOffers().get(stock));
        mage.prepareOffers(customer);
        t.assertTrue(mage.getOffers().size()==stock,"Infinite stock");
        t.succeed();
    }

    @GameTest(template="spellcheck")
    public static void mageSetAndFruit(GameTestHelper t) {
        var p=player(t);
        var l=t.getLevel();
        QiManager.setMaxQi(p,100,true);
        new ItemStack(Hunt.FRUIT.get()).finishUsingItem(l,p);
        QiManager.syncGolden(p);
        t.assertTrue(QiManager.getMaxQi(p)==120,"Magic Fruit");
        p.removeEffect(ModEffects.MANA_FRUIT.get());
        QiManager.syncGolden(p);
        t.assertTrue(QiManager.getMaxQi(p)==100,"Fruit expiration");
        for(var type:net.minecraft.world.item.ArmorItem.Type.values()) {
            var item=net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sevenstars","mage_"+type.getName()));
            p.setItemSlot(type.getSlot(),new ItemStack(item));
        }
        var foe=Hunt.CULTIST.get().create(l);
        var hit=new net.minecraftforge.event.entity.living.LivingHurtEvent(foe,p.damageSources().indirectMagic(p,p),10);
        WanderingMage.magic(hit);
        t.assertTrue(hit.getAmount()==12,"Mage damage");
        var magic=new net.minecraftforge.event.entity.living.LivingHurtEvent(p,p.damageSources().magic(),10);
        WanderingMage.magic(magic);
        t.assertTrue(magic.getAmount()==7,"Mage resistance");
        var normal=new net.minecraftforge.event.entity.living.LivingHurtEvent(p,p.damageSources().mobAttack(foe),10);
        WanderingMage.magic(normal);
        t.assertTrue(normal.getAmount()==10,"Physical damage");
        var pos=t.absolutePos(new BlockPos(3,2,3));
        var bush=Hunt.BUSH.get();
        l.setBlockAndUpdate(pos.below(),net.minecraft.world.level.block.Blocks.DIRT.defaultBlockState());
        l.setBlockAndUpdate(pos,bush.defaultBlockState().setValue(ManaBush.AGE,3));
        bush.use(l.getBlockState(pos),l,pos,p,InteractionHand.MAIN_HAND,null);
        t.assertTrue(l.getBlockState(pos).getValue(ManaBush.AGE)==1,"Bush harvest");
        t.succeed();
    }

    @GameTest(template="spellcheck")
    public static void huntGate(GameTestHelper t) {
        var p=player(t);
        t.assertTrue(!Stage2RaidEvents.eligible(p),"Premature hunt");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.COMPLETE_GOAT_HORN.get()));
        t.assertTrue(Stage2RaidEvents.eligible(p) && Stage2RaidEvents.carrying(p),"Horn missing");
        p.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        t.assertTrue(Stage2RaidEvents.eligible(p) && !Stage2RaidEvents.carrying(p),"Lost progress");
        for(var type:java.util.List.of(Hunt.MIRAGE,Hunt.DOG,Hunt.APPRENTICE,Hunt.WARLOCK,Hunt.CULTIST)) {
            var m=type.get().create(t.getLevel());
            t.assertTrue(m!=null && m.getHealth()>0 && m.canAttack(p),"Hunter "+type.getId());
        }
        t.succeed();
    }

    @GameTest(template="spellcheck")
    public static void huntingParty(GameTestHelper t) {
        var level=t.getLevel();
        var p=player(t);
        p.setPos(p.getX(),level.getMaxBuildHeight()-16,p.getZ());
        var rng=net.minecraft.util.RandomSource.create(125);
        rng.nextBoolean();
        rng.nextInt(4);
        int dogs=2+rng.nextInt(2);
        double angle=rng.nextDouble()*Math.PI*2;
        var center=p.blockPosition().offset((int)(26*Math.cos(angle)),-1,(int)(26*Math.sin(angle)));
        var ground=BlockPos.betweenClosedStream(center.offset(-5,0,-5),center.offset(5,0,5))
                .map(BlockPos::immutable).toList();
        t.assertTrue(ground.stream().allMatch(level::isEmptyBlock),"Expected clear sky");
        try {
            ground.forEach(pos->level.setBlock(pos,net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(),2));
            p.getRandom().setSeed(125);
            t.assertTrue(Stage2RaidEvents.start(p),"No hunt deployed");
            var mobs=level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new AABB(center).inflate(9),
                    m->m.getPersistentData().getBoolean("SevenStarsHunt"));
            t.assertTrue(mobs.size()==4+dogs && mobs.stream().filter(m->m.getType()==Hunt.DOG.get()).count()==dogs,
                    "Party roster");
            t.assertTrue(mobs.stream().allMatch(m->m.getTarget()==p),"Tracking");
        } finally {
            level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class,new AABB(center).inflate(9),
                    m->m.getPersistentData().getBoolean("SevenStarsHunt")).forEach(net.minecraft.world.entity.Entity::discard);
            ground.forEach(pos->level.removeBlock(pos,false));
        }
        t.succeed();
    }

    @GameTest(template="spellcheck")
    public static void raidWaves(GameTestHelper t) {
        var p=player(t);
        var level=t.getLevel();
        var raid=new net.minecraft.world.entity.raid.Raid(10000,level,p.blockPosition());
        var raider=net.minecraft.world.entity.EntityType.VINDICATOR.create(level);
        raider.moveTo(p.position());
        raider.setCurrentRaid(raid);
        var defenders=java.util.List.of(p);
        raider.setWave(3);
        Stage2RaidEvents.reinforce(level,raider,defenders);
        t.assertTrue(raid.getAllRaiders().isEmpty(),"Before horn");
        Stage2RaidEvents.unlock(p);
        raider.setWave(2);
        Stage2RaidEvents.reinforce(level,raider,defenders);
        t.assertTrue(raid.getAllRaiders().isEmpty(),"Early raid");
        raider.setWave(3);
        Stage2RaidEvents.reinforce(level,raider,defenders);
        Stage2RaidEvents.reinforce(level,raider,defenders);
        t.assertTrue(raid.getAllRaiders().size()==1 && raid.getAllRaiders().iterator().next().getWave()==3,"Third wave");
        raid.getAllRaiders().forEach(net.minecraft.world.entity.Entity::discard);
        t.succeed();
    }

    @GameTest(template="spellcheck")
    public static void magicEngineering(GameTestHelper t) {
        var l=t.getLevel();
        var pos=t.absolutePos(new BlockPos(3,4,3));
        var rail=Hunt.RAIL.get().defaultBlockState().setValue(PoweredRailBlock.POWERED,true);
        var cart=new Minecart(l,0,0,0);
        t.assertTrue(!((PoweredRailBlock)rail.getBlock()).isActivatorRail() &&
                ((MagicRail)Hunt.RAIL.get()).getRailMaxSpeed(rail,l,pos,cart)>.8F,"Rail cap");
        var head=Hunt.HEAD.get();
        l.setBlockAndUpdate(pos,head.defaultBlockState());
        for(var p:java.util.List.of(pos.below(),pos.below(2),pos.below().east()))
            l.setBlockAndUpdate(p,Hunt.STEEL.get().defaultBlockState());
        head.setPlacedBy(l,pos,head.defaultBlockState(),null,ItemStack.EMPTY);
        t.assertTrue(l.getBlockState(pos).is(head),"Incomplete pattern consumed");
        l.setBlockAndUpdate(pos.below().west(),Hunt.STEEL.get().defaultBlockState());
        head.setPlacedBy(l,pos,head.defaultBlockState(),null,ItemStack.EMPTY);
        var spawned=l.getEntitiesOfClass(SpellGolem.class,new AABB(pos).inflate(3));
        t.assertTrue(spawned.size()==1 && !spawned.get(0).canAttack(player(t)) && l.isEmptyBlock(pos),"Golem assembly");
        t.succeed();
    }

    @GameTest(template="spellcheck")
    public static void heartAndMount(GameTestHelper t) {
        var p=player(t);
        var l=t.getLevel();
        var hand=InteractionHand.MAIN_HAND;
        var horse=ModEntities.STAR_MANE_PEGASUS.get().create(l);
        horse.moveTo(p.position());
        p.setItemInHand(hand,new ItemStack(ModItems.STAR_MANE_APPLE.get()));
        horse.mobInteract(p,hand);
        p.setItemInHand(hand,ItemStack.EMPTY);
        horse.mobInteract(p,hand);
        t.assertTrue(horse.getControllingPassenger()==p && !horse.causeFallDamage(50,1,l.damageSources().fall()),"Mount");
        p.stopRiding();
        p.setItemInHand(hand,new ItemStack(Hunt.HEART.get()));
        Hunt.HEART.get().use(l,p,hand);
        // Forge FakePlayer ignores even regular damage. Check the actual attack event instead.
        var hidden=new net.minecraftforge.event.entity.living.LivingAttackEvent(p,l.damageSources().magic(),3);
        WraithHeart.evade(hidden);
        t.assertTrue(hidden.isCanceled(),"Intangible");
        l.setBlockAndUpdate(p.blockPosition().east(),ModBlocks.SOUL_CALMING_LAMP.get().defaultBlockState().setValue(SoulCalmingLampBlock.ACTIVE,true));
        var revealed=new net.minecraftforge.event.entity.living.LivingAttackEvent(p,l.damageSources().magic(),3);
        WraithHeart.evade(revealed);
        t.assertTrue(!revealed.isCanceled(),"Revealed");
        p.getPersistentData().putLong("SevenStarsGhost",l.getGameTime());
        float hp=p.getHealth();
        WraithHeart.tick(new net.minecraftforge.event.TickEvent.PlayerTickEvent(net.minecraftforge.event.TickEvent.Phase.END,p));
        t.assertTrue(p.getHealth()==hp-2,"Heart cost");
        Hunt.HEART.get().use(l,p,hand);
        t.assertTrue(p.getCooldowns().isOnCooldown(Hunt.HEART.get()),"No cooldown");
        t.succeed();
    }
}
