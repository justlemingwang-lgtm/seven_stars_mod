package com.example.examplemod.disorder;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

/** Shared by biome sampling, terrain, decoration and portal placement. No chunk-order RNG. */
public final class Archipelago {
    public enum Kind { LIFE, RAIN, SHARDS, FIRE, CANYON, WASTE, VOID, WETLAND }
    public record Column(Island island, int bottom, int top, int water, double edge, double band,
                         double patch) {
        public Kind biome() { return island.kind; }
        public boolean wet() { return water > top; }
        public boolean warped() { return biome()==Kind.FIRE && patch>0; }
    }

    private static final int STEP = 832;
    private final long seed;
    private final LoadingCache<Long, Region> regions = CacheBuilder.newBuilder().maximumSize(512)
            .build(new CacheLoader<>() {
                public Region load(Long key) { return make(ChunkPos.getX(key), ChunkPos.getZ(key)); }
            });

    public Archipelago(long seed) { this.seed = seed; }

    // All vertical samples in the same column have the same weather. Cache the
    // 4 x 4 horizontal biome samples once per chunk, including the empty ones.
    private final LoadingCache<Long,Kind[]> quartColumns=CacheBuilder.newBuilder().maximumSize(2048)
            .build(new CacheLoader<>() {
                public Kind[] load(Long key) {
                    int x=ChunkPos.getX(key)*16,z=ChunkPos.getZ(key)*16;
                    Region region=region(x+8,z+8);
                    Kind[] samples=new Kind[16];
                    // BiomeManager centres its jittered quart lattice at 4q+2.
                    // Using the NW corner here would shift every shore southeast.
                    for(int i=0;i<16;i++) samples[i]=region.biomeAt(x+2+4*(i&3),z+2+4*(i>>2));
                    return samples;
                }
            });

    Kind quartBiome(int x,int z) {
        return quartColumns.getUnchecked(ChunkPos.asLong(x>>2,z>>2))[(x&3)+4*(z&3)];
    }

    public static long hash(long salt, int x, int z) {
        long v = salt + x * 0x632be59bd9b4e019L + z * 0x9e3779b97f4a7c15L;
        v = (v ^ v >>> 30) * 0xbf58476d1ce4e5b9L;
        v = (v ^ v >>> 27) * 0x94d049bb133111ebL;
        return v ^ v >>> 31;
    }

    // Regions are only a spatial index. Their edges never define a biome boundary.
    private int shift(int row) { return row == 0 ? 0 : (int)(hash(seed, 7, row) & 511) - 256; }
    private int cx(int a, int b) { return a * STEP + shift(b) + (int)(hash(seed, a, b) & 31) - 16; }
    private int cz(int a, int b) { return b * STEP + (int)(hash(~seed, a, b) & 31) - 16; }

    public Region region(int x, int z) {
        int row = Math.floorDiv(z + STEP / 2, STEP);
        long nearest = 0;
        int best = Integer.MAX_VALUE;
        for (int b = row-1; b <= row+1; b++) {
            if (Math.abs(z - b * STEP) - 16 > 630) continue;
            int col = Math.floorDiv(x - shift(b) + STEP / 2, STEP);
            for (int a = col-1; a <= col+1; a++) {
                int dx = x - cx(a,b), dz = z - cz(a,b);
                int dist = dx * dx + dz * dz;
                if (dist < best) {
                    best = dist;
                    nearest = ChunkPos.asLong(a,b);
                }
            }
        }
        return regions.getUnchecked(nearest);
    }

    private Region make(int a, int b) {
        var random = new SplittableRandom(hash(seed,a,b));
        Kind kind = Kind.values()[random.nextInt(6)];
        // Keep the original six guaranteed islands and the RNG stream of unchanged regions.
        if (a == 0 && b == 0) kind = Kind.LIFE;
        else if (a == 1 && b == 0) kind = Kind.RAIN;
        else if (a == -1 && b == 0) kind = Kind.FIRE;
        else if (a == 0 && b == 1) kind = Kind.CANYON;
        else if (a == 0 && b == -1) kind = Kind.SHARDS;
        else if (a == 1 && b == 1) kind = Kind.WASTE;
        else if (a == -1 && b == -1 || Math.floorMod(hash(seed+913,a,b),7)==0) kind = Kind.WETLAND;
        int x = cx(a,b), z = cz(a,b);
        int radius = switch(kind) {
            case LIFE -> random.nextInt(9)==0 ? 384 : random.nextInt(222,337);
            case RAIN -> random.nextInt(128,233);
            case SHARDS -> random.nextInt(238,300);
            case VOID -> throw new IllegalStateException("Void cannot be an island");
            case FIRE -> random.nextInt(154,249);
            case CANYON -> random.nextInt(182,280);
            case WASTE -> random.nextInt(252,357);
            case WETLAND -> random.nextInt(155,233);
        };
        var list = new ArrayList<Island>();
        Island main = new Island(random,kind,x,z,radius,null);
        list.add(main);

        // Keep the old primary centres and slopes. Fill the surrounding space with
        // independently themed islands, placing the widest ones first.
        for (int n=0;n<38;n++) {
            int size=n<5 ? random.nextInt(72,104) : n<15 ? random.nextInt(44,72) :
                    n<29 ? random.nextInt(28,45) : random.nextInt(17,28);
            for (int attempt=0;attempt<48;attempt++) {
                int px=x+random.nextInt(-500,501), pz=z+random.nextInt(-442,443);
                if (!insideRegion(a,b,x,z,px,pz,size+18)) continue;
                Kind biome=neighbourKind(list,px,pz,size,random);
                if (biome==null) continue;
                list.add(new Island(random,biome,px,pz,size,main));
                break;
            }
        }
        return new Region(kind,List.copyOf(list));
    }

    // Test the whole island against the bisectors used by region(). Leave enough
    // room for querying the chunk centre and reproducing neighbouring tree crowns.
    private boolean insideRegion(int a,int b,int x,int z,int px,int pz,int clearance) {
        int own=(px-x)*(px-x)+(pz-z)*(pz-z);
        for (int i=a-1;i<=a+1;i++) for (int j=b-1;j<=b+1;j++) {
            if (i==a && j==b) continue;
            int nx=cx(i,j),nz=cz(i,j);
            int diff=(px-nx)*(px-nx)+(pz-nz)*(pz-nz)-own;
            if (diff<=0 || (long)diff*diff < 4L*clearance*clearance*((x-nx)*(x-nx)+(z-nz)*(z-nz)))
                return false;
        }
        return true;
    }

    private static final Kind[] SMALL_TYPES={Kind.LIFE,Kind.RAIN,Kind.FIRE,Kind.CANYON,Kind.WASTE};

    private static Kind neighbourKind(List<Island> land,int x,int z,int radius,SplittableRandom random) {
        double nearest=Double.MAX_VALUE,second=Double.MAX_VALUE;
        Kind avoid=null,alsoAvoid=null;
        for (Island other:land) {
            double gap=Math.sqrt((double)(x-other.x)*(x-other.x)+(double)(z-other.z)*(z-other.z))-radius-other.radius;
            if (gap < (other==land.get(0) && other.kind==Kind.WASTE?64:16)) return null;
            if (gap<nearest) {
                second=nearest; alsoAvoid=avoid;
                nearest=gap; avoid=other.kind;
            } else if (gap<second) {
                second=gap; alsoAvoid=other.kind;
            }
        }
        int start=random.nextInt(SMALL_TYPES.length);
        if(radius>=44 && avoid!=Kind.WETLAND && alsoAvoid!=Kind.WETLAND
                && Math.floorMod(hash(land.get(0).salt+118,x,z),5)==0) return Kind.WETLAND;
        for (int i=0;i<SMALL_TYPES.length;i++) {
            Kind candidate=SMALL_TYPES[(start+i)%SMALL_TYPES.length];
            if (candidate!=avoid && candidate!=alsoAvoid) return candidate;
        }
        throw new IllegalStateException("Missing neighbouring island type");
    }

    public record Region(Kind kind, List<Island> islands) {
        public Kind biomeAt(int x,int z) {
            Column column=column(x,z);
            return column==null ? Kind.VOID : column.biome();
        }
        public Column column(int x, int z) {
            for (var island : islands) {
                if (Math.abs(x-island.x) <= island.radius && Math.abs(z-island.z) <= island.radius) {
                    Column c = island.sample(x,z);
                    if (c != null) return c;
                }
            }
            return null;
        }
    }

    static double noise(long seed, int x, int z, int size) {
        int i = Math.floorDiv(x,size), j = Math.floorDiv(z,size);
        double u = (x-i*size)/(double)size, v = (z-j*size)/(double)size;
        double value = Mth.lerp2(u*u*(3-2*u),v*v*(3-2*v),
                (double)hash(seed,i,j),hash(seed,i+1,j),hash(seed,i,j+1),hash(seed,i+1,j+1));
        return value * 0x1p-63;
    }

    public static final class Island {
        public final int x, z, y, radius;
        public final double angle;
        final long salt;
        public final Kind kind;
        private final double cos, sin, slope, across;
        private final int depth;

        double uphillX() { return cos; }
        double uphillZ() { return sin; }

        private Island(SplittableRandom rng, Kind kind, int x, int z, int radius, Island main) {
            this.kind=kind;
            this.x=x;
            this.z=z;
            this.radius=radius;
            salt=rng.nextLong();
            double direction=rng.nextDouble(2*Math.PI);
            cos=Math.cos(direction);
            sin=Math.sin(direction);
            across=radius*rng.nextDouble(.74,.96);
            // Choose a suitable slope before placing the island. Never flatten clipped shores.
            double low = switch(kind) {case CANYON -> 17; case RAIN -> 16; default -> 15;};
            double high = switch(kind) {case FIRE, RAIN -> 19; case WASTE -> 18; default -> 20;};
            angle=rng.nextDouble(low,Math.min(high,Math.toDegrees(Math.atan(109.0/radius))));
            slope=Math.tan(Math.toRadians(angle));
            int rise=(int)Math.ceil(slope*radius);
            y=main==null ? rng.nextInt(40+rise,260-rise) :
                    Mth.clamp(main.y+rng.nextInt(-53,54),40+rise,259-rise);
            depth=Math.min(61,6+radius/4);
        }

        // One continuous parent surface is cut along the bisectors of jittered
        // sites. All pieces retain its strata, material, noise and slope vector.
        private record Fragment(long id, double margin) {}
        private Fragment fragment(int dx,int dz) {
            int pitch=38;
            double px=dx+2.3*noise(salt+81,dx,dz,19);
            double pz=dz+2.3*noise(salt+83,dx,dz,19);
            int a=(int)Math.round(px/pitch),b=(int)Math.round(pz/pitch);
            double first=Double.MAX_VALUE, second=Double.MAX_VALUE;
            long id=0;
            for (int i=a-1;i<=a+1;i++) for (int j=b-1;j<=b+1;j++) {
                long key=hash(salt+47,i,j);
                // Keep the central fragment wide enough for a return portal.
                double jitter=(i==0 && j==0) ? 0 : (Math.abs(i)+Math.abs(j)==1 ? .065 : .095);
                double u=px-i*pitch-((key&255)-127)*jitter;
                double v=pz-j*pitch-(((key>>>8)&255)-127)*jitter;
                double r=u*u+v*v;
                if (r<first) {
                    second=first;
                    first=r;
                    id=key;
                } else if (r<second) second=r;
            }
            double margin=Math.sqrt(second)-Math.sqrt(first)-10-3*noise(salt+50,dx,dz,34);
            return margin>0 ? new Fragment(id,margin) : null;
        }

        private boolean onIsland(int wx,int wz,double u,double v,double edge) {
            if(edge>1)return false;
            // Cut coves at several scales. The large lobes are unique to the island,
            // and the shoreline detail remains continuous along chunk boundaries.
            if (edge>.53) {
                double a=Math.atan2(v/across,u/radius);
                double phase=(salt&1023)*.006136;
                double inlet=Math.max(0,Math.cos(3*a+phase)+.62*Math.sin(5*a-phase));
                double coast=.931-.128*inlet+.104*noise(salt,wx,wz,52)+.054*noise(~salt,wx,wz,13);
                if (edge>Math.max(.55,coast)) return false;
            }
            return true;
        }

        // Level water in broad basins. A solid lip along every downhill step and at
        // the true coast keeps a block update from draining the marsh into the void.
        private int poolHeight(int wx,int wz,double u) {
            return y+5*(int)Math.round((slope*u+2.8*noise(salt+151,wx,wz,28))/5);
        }
        private boolean bank(int wx,int wz,int line) {
            int dx=wx-x,dz=wz-z;
            double u=dx*cos+dz*sin,v=dz*cos-dx*sin;
            return poolHeight(wx,wz,u)<line || !onIsland(wx,wz,u,v,Math.sqrt(u*u/(radius*radius)+v*v/(across*across)));
        }

        public Column sample(int wx, int wz) {
            int dx=wx-x, dz=wz-z;
            double u=dx*cos+dz*sin, v=dz*cos-dx*sin;
            double edge=Math.sqrt(u*u/(radius*radius)+v*v/(across*across));
            if (!onIsland(wx,wz,u,v,edge)) return null;
            double ridge = noise(salt+2,wx,wz,38), fine=noise(salt+3,wx,wz,11);
            if (kind==Kind.CANYON && radius>100) {
                double gap = Math.abs(v - 17*Math.sin(u*.034) - 11*ridge);
                if (gap<14 + fine*6 + 4*Math.cos(u*.06)) return null;
            }
            double band=noise(salt+8,wx,wz,57);
            double base=y+slope*u;
            int top=(int)Math.round(base+4*ridge+1.8*fine+1.2*band);
            int water=Integer.MIN_VALUE;
            if(kind==Kind.WETLAND){
                int line=poolHeight(wx,wz,u);
                double hummock=noise(salt+155,wx,wz,14)+.44*fine+.28*ridge;
                if(hummock>.73||bank(wx-1,wz,line)||bank(wx+1,wz,line)
                        ||bank(wx,wz-1,line)||bank(wx,wz+1,line)){
                    top=line+(hummock>.91?1:0);
                }else{
                    water=line;
                    top=line-Mth.clamp((int)Math.round(2.8-2.7*hummock),1,5);
                }
            }
            if ((kind==Kind.LIFE || kind==Kind.RAIN) && radius>=80) {
                // Each pool has a level surface. The creek descends in short steps
                // between pools, ending in a narrow waterfall on the lower shore.
                int interval=57+(int)(salt&15);
                int step=(int)Math.round(u/interval);
                double du=u-interval*step;
                double dv=v-24*Math.sin(u*.031+(salt&15))-14*ridge-3*fine;
                double side=Math.abs(dv);
                long pool=hash(salt,step,13);
                double lakeWidth=Math.min(across*.26,17+((pool>>>5)&31)+7*band);
                double length=9+((pool>>>10)&7);
                double bay=dv-((pool>>>14)&15)+7;
                double basin=du*du/(length*length)+bay*bay/(lakeWidth*lakeWidth)+fine*.34;
                if ((step==0 || (pool&3)!=0) && edge<.82 && basin<1.7 && Math.abs(step*interval)+21<radius*.78) {
                    int line=y+(int)Math.round(step*interval*slope);
                    top=(int)Math.round(Mth.lerp(Mth.clamp((basin-1.05)/.65,0,1),line-3.6+4.6*basin,top));
                    if (top<line && basin<1) water=line;
                }
                double width=(edge>.82?1.6:3.1)+.5*fine;
                if (u<radius*.6 && side<width+4) {
                    double ramp=Mth.clamp((Math.abs(du)-11)/(interval*.5-11),0,1);
                    int line=y+(int)Math.round((interval*step+Math.copySign(ramp*interval*.5,du))*slope);
                    if (side<=width) {
                        top=water==line ? Math.min(top,line-1) : line-1;
                        water=line;
                    } else if (water==Integer.MIN_VALUE) {
                        int bank=line+(int)Math.min(2,side-width);
                        top=(int)Math.round(Mth.lerp(Mth.clamp((side-width-1)/3,0,1),bank,top));
                    }
                }
            }
            int thickness=(int)(depth*(1-edge*edge*.76)*(.86+.19*band)+4*fine+3);
            if(kind==Kind.WETLAND)thickness=Math.max(10,thickness);
            if (kind==Kind.SHARDS) {
                Fragment plate=fragment(dx,dz);
                if (plate==null) return null;
                top+=Math.floorMod(plate.id,23)-11;
                thickness=Math.min(thickness, 7+(int)(plate.margin*.64));
            }
            int bottom=top-Math.max(3,thickness);
            double patch=noise(salt+37,wx,wz,23)+.35*fine;
            return new Column(this,bottom,top,water,edge,band,patch);
        }
    }
}
