package com.example.examplemod.disorder;

import com.example.examplemod.light.Radiance;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalInfo;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;
import com.example.examplemod.disorder.DomainPortal.Frame;
import static com.example.examplemod.disorder.Disorder.*;

/** One persistent, bidirectional address per frame, including the original dimension. */
public final class GateLinks extends SavedData {
    private final Map<GlobalPos,GlobalPos> pairs=new HashMap<>();

    public static GateLinks get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(GateLinks::load,GateLinks::new,"sevenstars_gates");
    }

    private static GlobalPos read(CompoundTag tag) {
        var dimension=ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(tag.getString("level")));
        return GlobalPos.of(dimension,BlockPos.of(tag.getLong("pos")));
    }

    private static CompoundTag write(GlobalPos address) {
        var tag=new CompoundTag();
        tag.putString("level",address.dimension().location().toString());
        tag.putLong("pos",address.pos().asLong());
        return tag;
    }

    public static GateLinks load(CompoundTag data) {
        GateLinks links=new GateLinks();
        for (Tag item : data.getList("pairs",Tag.TAG_COMPOUND)) {
            CompoundTag pair=(CompoundTag)item;
            GlobalPos a=read(pair.getCompound("a")), b=read(pair.getCompound("b"));
            links.pairs.put(a,b);
            links.pairs.put(b,a);
        }
        return links;
    }

    @Override public CompoundTag save(CompoundTag data) {
        var list=new ListTag();
        pairs.forEach((a,b)->{
            if (a.dimension()!=DOMAIN) return;
            var pair=new CompoundTag();
            pair.put("a",write(a));
            pair.put("b",write(b));
            list.add(pair);
        });
        data.put("pairs",list);
        return data;
    }

    private static Frame active(ServerLevel world, BlockPos pos) {
        var state=world.getBlockState(pos);
        if (!state.is(PORTAL.get())) return null;
        Frame frame=Frame.find(world,pos,state.getValue(DomainPortal.AXIS),true);
        return frame!=null && frame.base().equals(pos)?frame:null;
    }

    public GlobalPos destination(ServerLevel level,Frame from) {
        GlobalPos start=GlobalPos.of(level.dimension(),from.base());
        GlobalPos saved=pairs.get(start);
        ResourceKey<Level> key=saved!=null?saved.dimension():level.dimension()==DOMAIN?Level.OVERWORLD:DOMAIN;
        ServerLevel target=level.getServer().getLevel(key);
        if (target==null) return null;
        if (saved!=null && target.getWorldBorder().isWithinBounds(saved.pos()) && active(target,saved.pos())!=null)
            return saved;
        // A broken return gate can be rebuilt close to the old address, including in the Nether.
        BlockPos origin=saved!=null?saved.pos():from.base();
        Frame exit=build(target,origin,from.along());
        if (exit==null) return null;
        GlobalPos end=GlobalPos.of(key,exit.base());
        if (saved!=null) pairs.remove(saved);
        GlobalPos previous=pairs.put(end,start);
        if (previous!=null) pairs.remove(previous);
        pairs.put(start,end);
        setDirty();
        return end;
    }

    private static BlockPos dryLand(IslandGenerator generator,int x,int z) {
        var region=generator.map().region(x,z);
        BlockPos best=null;
        double nearest=Double.MAX_VALUE;
        for (var island : region.islands()) {
            if (island.radius<28) continue;
            for (int dx=-island.radius; dx<=island.radius; dx+=12)
                for (int dz=-island.radius; dz<=island.radius; dz+=12) {
                    int px=island.x+dx, pz=island.z+dz;
                    double dist=(double)(px-x)*(px-x)+(double)(pz-z)*(pz-z);
                    if (dist>=nearest) continue;
                    var c=island.sample(px,pz);
                    if (c==null || c.wet() || c.edge()>.75) continue;
                    if (IslandSite.reserved(island,px,pz)) continue;
                    boolean safe=true;
                    for (int i=-6;i<=6;i+=6) for (int j=-6;j<=6;j+=6) {
                        var side=island.sample(px+i,pz+j);
                        if (side==null || side.wet() || Math.abs(side.top()-c.top())>5) safe=false;
                    }
                    if (safe) {
                        nearest=dist;
                        best=new BlockPos(px,c.top()+1,pz);
                    }
                }
        }
        return best;
    }

    private static Frame build(ServerLevel world,BlockPos origin,Direction along) {
        var border=world.getWorldBorder();
        BlockPos center=border.clampToBounds(origin.getX(),origin.getY(),origin.getZ());
        if (world.getChunkSource().getGenerator() instanceof IslandGenerator generator) {
            center=dryLand(generator,center.getX(),center.getZ());
            if (center==null) return null;
        }
        Direction side=along.getClockWise();
        for (int ring=0;ring<=12;ring+=3) {
            for (int dx=-ring;dx<=ring;dx+=3) for (int dz=-ring;dz<=ring;dz+=3) {
                if (Math.max(Math.abs(dx),Math.abs(dz))!=ring) continue;
                BlockPos p=center.offset(dx,0,dz);
                if (!border.isWithinBounds(p.offset(3,0,3)) || !border.isWithinBounds(p.offset(-3,0,-3))) continue;
                if (world.getChunkSource().getGenerator() instanceof IslandGenerator islands
                        && !supported(islands,p,along,side)) continue;
                // Level.getHeight returns minY for an unloaded chunk, which is the normal
                // case when a dimension is visited for the first time.
                var chunk=world.getChunkAt(p);
                int surface=chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,p.getX()&15,p.getZ()&15)+1;
                if (world.dimensionType().hasCeiling()) surface=center.getY()-1;
                if (surface<=world.getMinBuildHeight()) continue;
                for (int dy=0;dy<=4;dy++) {
                    BlockPos base=p.atY(surface+1+dy);
                    if (base.getY()+3>=world.getMaxBuildHeight() || !clear(world,base,along,side)) continue;
                    var brick=Radiance.BRICKS.get().defaultBlockState();
                    for (int i=-1;i<=2;i++) {
                        BlockPos col=base.relative(along,i);
                        for (int j=-1;j<=1;j++) {
                            BlockPos floor=col.below().relative(side,j);
                            if (world.isEmptyBlock(floor)) world.setBlockAndUpdate(floor,brick);
                        }
                        for (int k=0;k<=3;k++)
                            if (i==-1 || i==2 || k==3) world.setBlockAndUpdate(col.above(k),brick);
                    }
                    Frame frame=new Frame(base,along,2,3);
                    frame.light(world);
                    return frame;
                }
            }
        }
        return null;
    }

    // The last few blocks of the placement search may cross a fissure. Require
    // the whole landing pad to stand on the same piece of dry land.
    private static boolean supported(IslandGenerator islands,BlockPos p,Direction along,Direction side) {
        var region=islands.map().region(p.getX(),p.getZ());
        var center=region.column(p.getX(),p.getZ());
        if (center==null) return false;
        for (int i=-1;i<=2;i++) for (int j=-1;j<=1;j++) {
            var q=p.relative(along,i).relative(side,j);
            var c=region.column(q.getX(),q.getZ());
            if (c==null || c.wet() || c.island()!=center.island() || Math.abs(c.top()-center.top())>3) return false;
        }
        return true;
    }

    private static boolean clear(ServerLevel world,BlockPos base,Direction along,Direction side) {
        for (int i=-1;i<=2;i++) for (int j=-1;j<=1;j++) {
            BlockPos col=base.relative(along,i).relative(side,j);
            var floor=world.getBlockState(col.below());
            if (!floor.isAir() && !floor.is(Radiance.BRICKS.get())) return false;
            for (int h=0;h<=3;h++) {
                var state=world.getBlockState(col.above(h));
                if (!state.isAir() && !(state.is(Blocks.GRASS) || state.is(Blocks.FERN))) return false;
            }
        }
        return true;
    }

    static void travel(ServerLevel source,Entity entity,Frame frame) {
        GlobalPos end=get(source).destination(source,frame);
        entity.setPortalCooldown();
        if (end==null) return;
        ServerLevel dest=source.getServer().getLevel(end.dimension());
        Frame exit=active(dest,end.pos());
        if (exit==null) return;
        Vec3 landing=Vec3.atBottomCenterOf(exit.base()).relative(exit.along(),(exit.width()-1)*.5);
        dest.getChunkSource().addRegionTicket(net.minecraft.server.level.TicketType.PORTAL,
                new net.minecraft.world.level.ChunkPos(exit.base()),3,exit.base());
        Entity moved=entity.changeDimension(dest,new ITeleporter() {
            @Override public PortalInfo getPortalInfo(Entity who,ServerLevel target,Function<ServerLevel,PortalInfo> ignored) {
                return new PortalInfo(landing,Vec3.ZERO,who.getYRot(),who.getXRot());
            }
            @Override public Entity placeEntity(Entity who,ServerLevel current,ServerLevel target,float yaw,Function<Boolean,Entity> move) {
                return move.apply(false);
            }
        });
        if (moved!=null) {
            moved.setPortalCooldown();
            moved.fallDistance=0;
        }
    }
}
