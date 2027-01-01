package com.example.examplemod.disorder;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import static com.example.examplemod.disorder.IslandMaterials.*;

/** A low raft of radial roots and a spreading canopy with trailing fronds. */
final class FloatingGrove {
    static Map<BlockPos,BlockState> shape(BlockPos root,long seed) {
        var blocks=new LinkedHashMap<BlockPos,BlockState>();
        var log=DRIFT_LOG.get().defaultBlockState();
        var leaves=DRIFT_LEAVES.get().defaultBlockState();
        int height=5+(int)(seed>>>20&3);
        for(int i=0;i<=height;i++)blocks.put(root.above(i),log);
        BlockPos crown=root.above(height);
        for(var dir:Direction.Plane.HORIZONTAL){
            var limb=log.setValue(RotatedPillarBlock.AXIS,dir.getAxis());
            blocks.put(root.relative(dir),limb);
            blocks.put(crown.relative(dir),limb);
            blocks.put(crown.relative(dir,2),limb);
        }
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            int r=x*x+z*z;
            long h=Archipelago.hash(seed,x,z);
            if(r>10+(h&3))continue;
            int top=r<=2?2:r<=8?1:0;
            int bottom=r>=8&&(h&4)==0?-(1+(int)(h>>>4&3)):0;
            for(int y=bottom;y<=top;y++){
                // A leaf is at most six face-adjacent steps from its nearest limb.
                int reach=Math.min(Math.abs(x),Math.abs(z))+Math.max(0,Math.max(Math.abs(x),Math.abs(z))-2);
                int distance=reach+Math.abs(y);
                if(distance>6)continue;
                blocks.putIfAbsent(crown.offset(x,y,z),leaves.setValue(LeavesBlock.DISTANCE,Math.max(1,distance)));
            }
        }
        return blocks;
    }

    static void wild(ChunkAccess chunk,int x,int y,int z,long seed){
        var cp=chunk.getPos();
        shape(new BlockPos(x,y,z),seed).forEach((pos,state)->{
            if((pos.getX()>>4)!=cp.x||(pos.getZ()>>4)!=cp.z||chunk.isOutsideBuildHeight(pos))return;
            var old=chunk.getBlockState(pos);
            if(old.isAir()||old.is(Blocks.LILY_PAD)||old.is(DRIFT_LEAVES.get())&&state.is(DRIFT_LOG.get()))
                chunk.setBlockState(pos,state,false);
        });
    }
}
