package com.example.examplemod.disorder;

import com.example.examplemod.Config;
import com.example.examplemod.workshop.LiquidQi;
import com.example.examplemod.workshop.QiContainerItem;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraftforge.registries.ForgeRegistries;

public final class GeologicalSurveyor extends QiContainerItem {
    static final int COST=100;
    GeologicalSurveyor(){super(new Properties().stacksTo(1));}

    static Set<Block> survey(LevelChunk chunk){
        var whitelist=Config.surveyOreWhitelist;
        Set<Block> ores=new LinkedHashSet<>();
        Predicate<BlockState> sought=s->!s.isAir()&&whitelist.contains(ForgeRegistries.BLOCKS.getKey(s.getBlock()));
        for(var section:chunk.getSections()){
            if(section.hasOnlyAir()||!section.maybeHas(sought))continue;
            // Palettes retain mined entries. Only count states still used by at least one block.
            section.getStates().count((state,count)->{
                if(count>0&&sought.test(state))ores.add(state.getBlock());
            });
        }
        return ores;
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(!level.isClientSide){
            var tank=stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElseThrow();
            var payment=new FluidStack(LiquidQi.SOURCE.get(),COST);
            if(tank.drain(payment,FluidAction.SIMULATE).getAmount()!=COST){
                player.displayClientMessage(Component.translatable("message.sevenstars.survey_low",COST),true);
                return InteractionResultHolder.fail(stack);
            }
            tank.drain(payment,FluidAction.EXECUTE);
            var ores=survey(level.getChunkAt(player.blockPosition()));
            Component list=ores.isEmpty()?Component.translatable("message.sevenstars.survey_empty")
                    :ComponentUtils.formatList(ores,Block::getName);
            player.displayClientMessage(Component.translatable("message.sevenstars.survey",list),false);
            player.getCooldowns().addCooldown(this,20);
            level.playSound(null,player.blockPosition(),SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.PLAYERS,.8f,.71f);
        }
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
}
