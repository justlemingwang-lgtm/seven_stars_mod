package com.example.examplemod.disorder;

import java.util.*;

/** Each floor is a spanning tree of open cells. A change of walls never touches a cell centre. */
final class FireGrid {
    static final int N=11, WIDTH=4*N, HALF=WIDTH/2, STEP=5, LAYERS=3, HEIGHT=STEP*LAYERS;
    static boolean pillar(int x,int z){
        return Math.abs(x)==Math.abs(z)&&(Math.abs(x)==5||Math.abs(x)==13);
    }
    static final int[][] ENDS={{2,42},{42,42},{42,2}};
    private final boolean[][] open=new boolean[WIDTH+1][WIDTH+1];
    FireGrid(long seed,int layer,int phase){
        var r=new SplittableRandom(Archipelago.hash(seed,layer,phase));
        var stack=new int[N*N];
        var seen=new boolean[N*N];
        int size=1;stack[0]=r.nextInt(N*N);seen[stack[0]]=true;
        int[] options=new int[4];
        while(size>0){
            int u=stack[size-1],n=0,x=u%N,z=u/N;
            if(x>0&&!seen[u-1])options[n++]=u-1;
            if(x<N-1&&!seen[u+1])options[n++]=u+1;
            if(z>0&&!seen[u-N])options[n++]=u-N;
            if(z<N-1&&!seen[u+N])options[n++]=u+N;
            if(n==0){size--;continue;}
            int v=options[r.nextInt(n)];
            int dx=v%N-x,dz=v/N-z;
            for(int k=-1;k<=1;k++)open[4*x+2+2*dx+k*dz][4*z+2+2*dz+k*dx]=true;
            stack[size++]=v;seen[v]=true;
        }
    }
    boolean wall(int x,int z){return (x%4==0||z%4==0)&&!open[x][z];}
    static boolean exit(int layer,int x,int z){return x==ENDS[layer][0]&&z==ENDS[layer][1];}
    static boolean entry(int layer,int x,int z){
        return layer==0?x==HALF&&z==HALF:exit(layer-1,x,z);
    }
    static boolean shift(int x,int z){
        return x%4==2&&z%4==2&&((x==10||x==34)&&(z==10||z==34)||x==22&&(z==6||z==38));
    }
}
