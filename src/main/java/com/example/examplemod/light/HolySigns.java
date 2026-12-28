package com.example.examplemod.light;

import com.example.examplemod.qi.QiManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import static com.example.examplemod.light.Radiance.*;

import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraftforge.registries.RegistryObject;

final class HolySigns {
    static final RegistryObject<Block> SIGN=BLOCKS.register("holy_sign",()->new StandingSignBlock(
            Properties.copy(Blocks.BIRCH_SIGN),WoodType.BIRCH){
        public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new SignBlockEntity(NORMAL.get(),p,s);}
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
            return createTickerHelper(t,NORMAL.get(),SignBlockEntity::tick);
        }
    });
    static final RegistryObject<Block> WALL=BLOCKS.register("holy_wall_sign",()->new WallSignBlock(
            Properties.copy(Blocks.BIRCH_WALL_SIGN).dropsLike(SIGN.get()),WoodType.BIRCH){
        public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new SignBlockEntity(NORMAL.get(),p,s);}
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
            return createTickerHelper(t,NORMAL.get(),SignBlockEntity::tick);
        }
    });
    static final RegistryObject<Block> HANG=BLOCKS.register("holy_hanging_sign",()->new CeilingHangingSignBlock(
            Properties.copy(Blocks.BIRCH_HANGING_SIGN),WoodType.BIRCH){
        public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new HangingSignBlockEntity(HANGING.get(),p,s);}
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
            return createTickerHelper(t,HANGING.get(),SignBlockEntity::tick);
        }
    });
    static final RegistryObject<Block> HANG_WALL=BLOCKS.register("holy_wall_hanging_sign",()->new WallHangingSignBlock(
            Properties.copy(Blocks.BIRCH_WALL_HANGING_SIGN).dropsLike(HANG.get()),WoodType.BIRCH){
        public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new HangingSignBlockEntity(HANGING.get(),p,s);}
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l,BlockState s,BlockEntityType<T> t){
            return createTickerHelper(t,HANGING.get(),SignBlockEntity::tick);
        }
    });
    static final RegistryObject<BlockEntityType<SignBlockEntity>> NORMAL=TILES.register("holy_sign",()->BlockEntityType.Builder.of(
        (BlockPos p,BlockState s)->new SignBlockEntity(HolySigns.NORMAL.get(),p,s),SIGN.get(),WALL.get()).build(null));
    static final RegistryObject<BlockEntityType<HangingSignBlockEntity>> HANGING=TILES.register("holy_hanging_sign",()->BlockEntityType.Builder.of(
        (BlockPos p,BlockState s)->new HangingSignBlockEntity(HolySigns.HANGING.get(),p,s),HANG.get(),HANG_WALL.get()).build(null));
    static void register(){
        ITEMS.register("holy_sign",()->new SignItem(new Item.Properties().stacksTo(16).fireResistant(),SIGN.get(),WALL.get()));
        ITEMS.register("holy_hanging_sign",()->new HangingSignItem(HANG.get(),HANG_WALL.get(),new Item.Properties().stacksTo(16).fireResistant()));
    }
}
