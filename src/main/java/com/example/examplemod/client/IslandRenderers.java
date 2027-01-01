package com.example.examplemod.client;

import com.example.examplemod.disorder.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.registries.RegistryObject;
import static com.example.examplemod.disorder.IslandLife.*;

final class IslandRenderers {
    static void register(EntityRenderersEvent.RegisterRenderers e){
        add(e,WHALE,2.27f);add(e,FISH,.62f);add(e,LANTERN,.57f);add(e,APE,.82f);
        add(e,GHOST,.9f);add(e,ANCIENT,1.22f);add(e,BURNING,.94f);
        add(e,WALKER,.91f);add(e,MAGE,1f);add(e,ROBBER,.98f);
    }
    private static <T extends Mob> void add(EntityRenderersEvent.RegisterRenderers e,
            RegistryObject<net.minecraft.world.entity.EntityType<T>> id,float scale){
        String name=id.getId().getPath();
        e.registerEntityRenderer(id.get(),ctx->new MobRenderer<T,Shape<T>>(ctx,new Shape<>(name),scale*.36f){
            final ResourceLocation skin=ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/"+name+".png");
            {
                if(name.endsWith("ghost")||name.equals("hanging_mage")||name.equals("lantern_killifish")){
                    addLayer(new net.minecraft.client.renderer.entity.layers.EyesLayer<T,Shape<T>>(this){
                        final net.minecraft.client.renderer.RenderType eyes=net.minecraft.client.renderer.RenderType.eyes(
                            ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/"+name+"_eyes.png"));
                        @Override public net.minecraft.client.renderer.RenderType renderType(){return eyes;}
                    });
                }
            }
            @Override public ResourceLocation getTextureLocation(T mob){return skin;}
            @Override protected void scale(T mob,PoseStack mat,float time){mat.scale(scale,scale,scale);}
        });
    }
    // Each material occupies a 32 pixel strip. Geometry and pivots use 16 model units per block.
    static final class Shape<T extends Mob> extends HierarchicalModel<T> {
        final ModelPart root,body;
        final String name;
        @Override public ModelPart root(){return root;}
        static PartDefinition joint(PartDefinition p,String name,float x,float y,float z){
            return p.addOrReplaceChild(name,CubeListBuilder.create(),PartPose.offset(x,y,z));
        }
        static void box(PartDefinition p,String name,int color,float x,float y,float z,int w,int h,int d){
            p.addOrReplaceChild(name,CubeListBuilder.create().texOffs(0,32*color).addBox(x,y,z,w,h,d),PartPose.ZERO);
        }
        // Trim that wraps an underlying part needs clearance on all six faces.
        static void trim(PartDefinition p,String name,int color,float x,float y,float z,int w,int h,int d){
            p.addOrReplaceChild(name,CubeListBuilder.create().texOffs(0,32*color)
                    .addBox(x,y,z,w,h,d,new CubeDeformation(.085f)),PartPose.ZERO);
        }
        static void cloth(PartDefinition p,String name,int row,float x,float y,float z){
            int[][] uv={{10,10,8},{10,12,6},{4,10,4},{6,5,6},{12,8,8},{3,11,1},{8,8,8},{4,10,4}};
            var sz=uv[row];
            p.addOrReplaceChild(name,CubeListBuilder.create().texOffs(64,32*row)
                    .addBox(x,y,z,sz[0],sz[1],sz[2]),PartPose.ZERO);
        }
        static PartDefinition tilt(PartDefinition p,String n,float x,float y,float z,float pitch,float yaw,float roll){
            return p.addOrReplaceChild(n,CubeListBuilder.create(),PartPose.offsetAndRotation(x,y,z,pitch,yaw,roll));
        }
        Shape(String name){
            this.name=name;
            var mesh=new MeshDefinition();
            var b=joint(mesh.getRoot(),"body",0,24,0);
            switch(name){
                case "sky_whale" -> whale(b);
                case "reverse_rain_fish" -> fish(b);
                case "lantern_killifish" -> killifish(b);
                case "hanging_ape" -> ape(b);
                case "handwalker" -> walker(b);
                case "grave_robber" -> robber(b);
                default -> spirit(b,name);
            }
            root=LayerDefinition.create(mesh,128,256).bakeRoot();body=root.getChild("body");
        }
        static void whale(PartDefinition b){
            box(b,"back",0,-11,-18,-12,22,13,18);
            box(b,"brow",1,-10,-16,-22,20,9,10);
            box(b,"chin",2,-10.5f,-7,-22.5f,21,4,16);
            box(b,"belly",2,-9,-5,-6,18,4,16);
            box(b,"rump",0,-8,-16,6,16,11,10);
            box(b,"crest",4,-5,-19,-5,10,1,8);
            box(b,"moss",6,-3,-20,-3,5,1,4);
            box(b,"bud",5,1,-22,-2,2,2,2);
            var tail=joint(b,"tail",0,-11,15);
            box(tail,"root",1,-5,-4,0,10,8,9);
            box(tail,"stem",4,-3,-3,9,6,5,6);
            for(int i:new int[]{-1,1}){
                box(b,"eye"+i,3,i<0?-10.6f:9.6f,-11,-18,1,3,3);
                box(b,"glint"+i,5,i<0?-10.8f:9.8f,-11,-17,1,1,1);
                var wing=joint(b,"arm"+i,i*10,-8,0);
                box(wing,"fin",1,i<0?-11:0,-1,-4,11,3,9);
                box(wing,"tip",4,i<0?-17:11,0,1,6,2,8);
                box(tail,"fluke"+i,0,i<0?-12:0,-1,14,12,3,7);
                box(tail,"tip"+i,4,i<0?-16:12,0,18,4,2,6);
                for(int n=0;n<4;n++)box(b,"mark"+i+n,n==2?5:4,i<0?-11.4f:10.4f,-15+n%2,-10+4*n,1,2,2);
            }
            for(int x=-7;x<=7;x+=3)box(b,"rib"+x,7,x,-6,-22.75f,1,3,2);
        }
        static void fish(PartDefinition b){
            box(b,"side",0,-2,-7,-5,4,6,10);box(b,"nose",1,-2,-6,-8,4,4,3);
            box(b,"belly",2,-1.5f,-1.6f,-5.3f,3,1,9);
            var sail=tilt(b,"dorsal",0,-6.8f,-1.2f,-.36f,0,0);
            box(sail,"sail",4,-.5f,-3,0,1,4,5);
            box(sail,"tip",5,-.5f,-4,2,1,1,3);
            var tail=joint(b,"tail",0,-4,5);
            box(tail,"stem",1,-1,-1,0,2,2,3);
            for(int i:new int[]{-1,1}){
                var fork=tilt(tail,"lobe"+i,0,i*.55f,2.3f,-i*.48f,0,0);
                box(fork,"fan",4,-.5f,-1,0,1,2,4);
                box(fork,"ray",5,-.5f,i<0?-2:1,1,1,1,5);
                trim(b,"eye"+i,3,i<0?-2.2f:1.2f,-5,-7,1,1,1);
                box(b,"gill"+i,4,i<0?-2.12f:1.12f,-5.5f,-5,1,3,1);
                box(b,"stripe"+i,5,i<0?-2.1f:1.1f,-4,-4,1,1,8);
                var fin=tilt(b,"fin"+i,i*1.85f,-3,-2,0,-i*.54f,0);
                box(fin,"blade",4,i<0?-4:0,0,0,4,1,3);
                box(fin,"ray",5,i<0?-5:3,0,3,2,1,2);
            }
        }
        static void killifish(PartDefinition b){
            box(b,"side",0,-2,-6,-5,4,5,10);
            box(b,"snout",1,-1.5f,-5.7f,-8,3,4,3);
            box(b,"belly",2,-1.5f,-1.5f,-5.6f,3,1,9);
            var sail=tilt(b,"sail",0,-5.8f,0,-.24f,0,0);
            box(sail,"fin",4,-.5f,-2,0,1,2,4);
            box(sail,"tip",7,-.5f,-3,2,1,1,2);
            var tail=joint(b,"tail",0,-3.5f,5);
            box(tail,"stem",1,-1,-1.5f,0,2,3,2);
            trim(tail,"beacon",5,-1,-1,.4f,2,2,2);
            box(tail,"fan",4,-.5f,-2,2.4f,1,4,2);
            for(int i:new int[]{-1,1}){
                var fork=tilt(tail,"fork"+i,0,1.5f*i,3.6f,-i*.42f,0,0);
                box(fork,"edge",7,-.5f,-1,0,1,2,3);
                box(fork,"tip",5,-.5f,-.5f,3,1,1,1);
                trim(b,"eye"+i,3,i<0?-1.62f:.62f,-5,-7,1,1,1);
                box(b,"gill"+i,6,i<0?-2.1f:1.1f,-5,-5,1,3,1);
                for(int k=0;k<3;k++)
                    box(b,"fleck"+i+k,k==2?7:6,i<0?-2.06f:1.06f,-4,-2+3*k,1,1,1);
                var fin=tilt(b,"fin"+i,i*1.82f,-2.5f,-3,0,-i*.55f,0);
                box(fin,"blade",4,i<0?-3:0,0,0,3,1,3);
                box(fin,"edge",7,i<0?-3:1,0,3,2,1,1);
            }
        }
        static void ape(PartDefinition b){
            box(b,"body",0,-3,-15,-2,6,8,5);
            box(b,"chest",2,-2,-13,-2.2f,4,5,1);
            var head=joint(b,"head",0,-8,-1);
            cloth(head,"face",6,-4,0,-4);
            box(head,"muzzle",2,-2,.5f,-5,4,2,2);box(head,"nose",3,-1,1.6f,-5.25f,2,1,1);
            var tail=joint(b,"tail",0,-14,2);
            box(tail,"curl",1,-1,-6,1,2,8,2);box(tail,"grip",4,-1,-8,-3,2,2,6);
            box(tail,"hook",1,-1,-7,-4,2,3,2);box(tail,"tip",2,-1,-5,-3,2,2,2);
            for(int i:new int[]{-1,1}){
                box(head,"ear"+i,4,i<0?-6:3,1,-2,3,4,3);
                box(head,"earPad"+i,7,i<0?-5.4f:3.4f,2,-2.2f,2,2,1);
                box(head,"whisker"+i,6,i<0?-5:3,1,-3.5f,2,2,1);
                var arm=joint(b,"arm"+i,3*i,-9,0);
                box(arm,"upper",1,-1,-9,-1,2,10,2);box(arm,"grip",2,-1.5f,-11,-2,3,2,3);
                var leg=joint(b,"leg"+i,1.8f*i,-14,0);box(leg,"leg",0,-1.5f,-5,-1,3,6,3);
                box(leg,"paw",2,-1.4f,-6,-2,3,2,3);box(arm,"thumb",3,-.9f,-10,-2.6f,2,1,1);
            }
        }
        static void walker(PartDefinition b){
            var tunic=tilt(b,"tunic",0,-12,0,0,0,Mth.PI);
            cloth(tunic,"cloth",1,-5,0,-3);
            box(b,"waist",7,-5.25f,-23,-3.25f,11,2,7);
            box(b,"buckle",4,-1.5f,-23,-3.6f,3,2,1);
            var head=joint(b,"head",0,-12,-1);
            cloth(head,"face",6,-4,0,-4);
            box(head,"hair",1,-4.5f,6,-4.5f,9,3,9);
            box(head,"band",7,-4.5f,5,-4.3f,9,1,9);
            box(head,"knot",7,3,5,3,3,2,2);
            box(head,"nose",2,-.5f,2,-4.25f,1,2,1);
            box(head,"medallion",4,-1,4.5f,-4.68f,2,2,1);
            for(int i:new int[]{-1,1}){
                var lock=tilt(head,"lock"+i,i*3.7f,4,-3,0,0,-.08f*i);
                box(lock,"fringe",3,-.7f,-3,-1,1,4,2);
                var brow=tilt(head,"brow"+i,i*2.18f,2.25f,-4.36f,0,0,-i*.31f);
                box(brow,"ridge",3,-1.6f,-.65f,-.4f,3,1,1);
                var arm=joint(b,"arm"+i,5.8f*i,-13,0);
                cloth(arm,"wraps",2,-2,0,-2);
                box(arm,"palm",1,-2,10,-2,4,3,4);
                box(arm,"brace",4,-2.5f,8,-2.5f,5,1,5);
                for(int k=0;k<3;k++)box(arm,"tip"+k,k==1?2:3,-1.75f+1.2f*k,12,-3.6f,1,1,2);
                var leg=joint(b,"leg"+i,2*i,-23,0);
                cloth(leg,"gaiter",7,-2,-10,-2);
                trim(leg,"boot",3,-2,-13,-3,4,4,6);
                box(leg,"plate",4,-1.5f,-11,-3.2f,3,1,1);
                box(leg,"heel",7,-2.5f,-13.4f,-1,5,2,4);
                // The blade axis crosses the foot. Sweeping the leg traces the attacking edge.
                var sword=tilt(leg,"sabre",0,-12,-3.5f,.36f,-i*.84f,-i*.27f);
                box(sword,"hilt",7,-.5f,-.5f,-4,1,1,7);
                box(sword,"pommel",4,-1,-1,2,2,2,2);
                box(sword,"guard",4,-1.5f,-2,-5,3,4,1);
                box(sword,"spine",1,-.5f,-1,-15,1,2,10);
                box(sword,"edge",6,-.6f,.4f,-16,1,1,11);
                box(sword,"ridge",6,-.45f,-1.5f,-19,1,2,4);
                box(sword,"point",6,-.45f,-2.1f,-21,1,1,3);
                box(sword,"ferrule",4,-.8f,-1,-7,1,2,2);
                box(sword,"gem",7,-1,-.45f,-10,2,1,2);
                var knot=tilt(sword,"knot",0,0,3,-.16f,0,.3f*i);
                box(knot,"cord",7,-.5f,-6,0,1,6,1);
                box(knot,"weight",4,-1,-7,-.5f,2,2,2);
            }
            var sash=tilt(b,"sash",4,-22,2,.38f,.18f,-.51f);
            box(sash,"fabric",7,0,0,0,3,9,1);box(sash,"hem",4,0,8,-.1f,3,1,1);
        }
        static void robber(PartDefinition b){
            var head=joint(b,"head",0,-22,0);
            cloth(head,"skin",6,-4,-8,-4);
            box(head,"cap",1,-4.5f,-9,-4.5f,9,3,9);
            box(head,"crown",7,-3.5f,-10,-3,7,1,6);
            box(head,"brim",3,-5.5f,-7,-6,11,1,11);
            trim(head,"strap",7,-4.5f,-8.5f,-4.75f,9,1,9);
            box(head,"cage",4,-1.5f,-9,-5.8f,3,3,2);
            box(head,"lamp",5,-1,-8.5f,-6.3f,2,2,1);
            box(head,"nose",0,-1,-4,-5,2,2,2);
            for(int i:new int[]{-1,1}){
                var ridge=tilt(head,"ridge"+i,2.25f*i,-4.9f,-4.25f,0,0,-.22f*i);
                box(ridge,"brow",3,-1.45f,-.42f,-.38f,3,1,1);
                box(head,"eye"+i,5,i*2-.5f,-4,-4.14f,1,1,1);
            }
            box(head,"scarf",7,-4.5f,-1.5f,-4.5f,9,2,9);
            cloth(b,"parka",1,-5,-22,-3);
            box(b,"pack",7,-4,-22,3,8,10,5);
            box(b,"flap",1,-3,-20,7.5f,6,3,1);
            box(b,"bedroll",2,-5,-25,4,10,3,4);
            for(int i:new int[]{-1,1}){
                box(b,"clasp"+i,4,i*2.8f-.5f,-25.3f,3.5f,1,4,5);
                box(b,"satchel"+i,7,3.8f*i-1.5f,-13,-4,3,4,3);
                box(b,"snap"+i,4,3.8f*i-.5f,-12,-4.4f,1,1,1);
                var arm=joint(b,"arm"+i,i*6.5f,-21,0);
                cloth(arm,"sleeve",2,-2,0,-2);
                box(arm,"fist",2,-2,10,-2,4,2,4);
                var leg=joint(b,"leg"+i,i*2.05f,-10,0);cloth(leg,"trouser",7,-2,0,-2);
                trim(leg,"boot",3,-2,8,-3,4,2,5);
                if(i==-1){
                    box(arm,"handle",7,-.55f,9,-13,1,1,18);
                    box(arm,"binding",4,-1,8.5f,-13,2,2,3);
                    box(arm,"spade",6,-2,9,-18,4,1,5);
                    box(arm,"point",6,-1,9,-19,2,1,1);
                    box(arm,"rib",1,-.5f,8.4f,-16,1,1,4);
                }
            }
        }
        static void spirit(PartDefinition b,String name){
            boolean mage=name.equals("hanging_mage"),king=name.equals("ancient_ghost"),flame=name.equals("burning_ghost");
            var head=joint(b,"head",0,-21,0);
            var face=joint(head,"deathMask",0,0,mage?-.43f:0);
            cloth(face,"mask",0,-5,-10,-4);
            box(head,"cowl",1,-5.5f,-10.5f,-2,11,10,7);
            box(face,"nose",mage?3:2,-1,-4.4f,-4.6f,2,2,1);
            if(mage){
                box(face,"veil",7,-3,-3,-4.75f,6,4,1);
                trim(face,"stitch",4,-.5f,-3,-4.88f,1,4,1);
            }else box(face,"jaw",3,-3,-2.1f,-4.32f,6,2,1);
            cloth(b,"garment",1,-5,-21,-3);
            cloth(b,"skirts",4,-6,-11,-4);
            trim(b,"belt",3,-6.5f,-12,-4.5f,13,2,9);
            box(b,"clasp",4,-2,-12.25f,-5,4,3,1);
            box(b,"jewel",5,-1,-11.5f,-5.4f,2,2,1);
            box(b,"mantle",1,-5.5f,-22,2.5f,11,15,2);
            for(int i:new int[]{-1,1}){
                // Brow plates, cheek bones and two pairs of teeth frame the painted sockets.
                var brow=tilt(face,"brow"+i,i*2.6f,-5.85f,-4.25f,0,0,-i*(mage?.17f:.29f));
                box(brow,"ridge",king?4:1,-2.4f,-.5f,-1,5,1,2);
                if(mage)box(brow,"crest",4,-2.2f,-1.3f,-.93f,4,1,1);
                var cheek=tilt(face,"cheek"+i,i*3.45f,-3,-4.3f,0,0,i*.29f);
                box(cheek,"bone",2,-1,0,-.55f,2,2,1);
                if(!mage)box(face,"tusk"+i,6,2.5f*i-.5f,-2,-4.9f,1,3,1);
                if(!mage)box(face,"fang"+i,2,i-.5f,-1.9f,-4.95f,1,1,1);
                var arm=joint(b,"arm"+i,i*6.2f,-20,0);
                cloth(arm,"sleeve",2,-2,0,-2);
                var pad=tilt(arm,"pad",0,0,0,0,0,i*.12f);
                cloth(pad,"mail",3,-3,-1,-3);
                box(arm,"cuff",4,-2.5f,8,-2.5f,5,2,5);
                box(arm,"palm",3,-2,10,-1,4,2,3);
                for(int j=0;j<3;j++){
                    var finger=tilt(arm,"claw"+j,-1.45f+1.4f*j,11,-.5f,-.27f,0,(1-j)*.13f);
                    box(finger,"bone",2,-.5f,0,-.5f,1,j==1?4:3,1);
                }
                var lapel=tilt(b,"collar"+i,4.5f*i,-21,-3.2f,0,0,i*.56f);
                box(lapel,"edge",4,-.7f,0,-1,1,8,1);
                if(king||mage){
                    var spike=tilt(pad,"spur",i*2,-.1f,0,0,0,i*.51f);
                    box(spike,"spike",4,-1,-4,-1,2,5,2);
                    box(spike,"point",6,-.5f,-5,-.5f,1,2,1);
                    var strip=tilt(b,"script"+i,4*i,-11.7f,-4.2f,.08f,0,-i*.08f);
                    cloth(strip,"paper",5,-1.5f,0,-1);
                }
            }
            for(int i=-2;i<=2;i++){
                var strip=joint(b,"fringe"+i,i*2.3f,-5,1);
                box(strip,"cloth",i%2==0?1:7,-1,0,0,2,3+(i+3)%3,3);
            }
            if(mage){
                trim(face,"diadem",4,-5.5f,-10,-4.7f,11,2,3);
                box(face,"keystone",1,-2,-11.6f,-5,4,4,3);
                box(face,"thirdEye",5,-1,-10.5f,-5.3f,2,2,1);
                for(int i:new int[]{-1,1}){
                    var horn=tilt(head,"horn"+i,4*i,-8,0,.16f,0,.89f*i);
                    box(horn,"base",3,-1.5f,-5,-1.5f,3,6,3);
                    box(horn,"gold",4,-1.6f,-4.4f,-1.6f,3,1,3);
                    var tip=tilt(horn,"tip",0,-5,0,.22f,0,-.52f*i);
                    box(tip,"claw",1,-1,-3,-1,2,4,2);
                    box(tip,"end",4,-.5f,-5,-.5f,1,2,1);
                    box(head,"earring"+i,4,5.45f*i-.5f,-5,-3,1,5,1);
                    box(head,"pendant"+i,5,5.45f*i-1,-1,-3.6f,2,2,2);
                    var boot=joint(b,"boot"+i,2.6f*i,-6,0);
                    box(boot,"shoe",3,-2,1,-3,4,5,6);
                    trim(boot,"shackle",4,-2,2,-3.2f,4,1,1);
                    var chain=tilt(b,"chain"+i,6.55f*i,-11,-1.2f,0,0,-.18f*i);
                    int count=i==1?3:2;
                    for(int j=0;j<count;j++){
                        var link=tilt(chain,"link"+j,0,2.7f*j,0,0,j%2==0?.12f:1.38f,0);
                        box(link,"barA",1,-1.5f,0,-.5f,1,3,1);box(link,"barB",1,.5f,0,-.5f,1,3,1);
                        box(link,"pin",4,-.5f,0,-.51f,1,1,1);box(link,"hook",4,-.5f,2,-.51f,1,1,1);
                    }
                }
                var rod=joint(b.getChild("arm-1"),"staff",-1,11,-1.4f);
                box(rod,"wood",3,-.5f,-17,-.5f,1,28,1);
                trim(rod,"ferrule",4,-1,8,-1,2,3,2);
                trim(rod,"neck",4,-1.5f,-17,-1.5f,3,3,3);
                box(rod,"seal",5,-1.5f,-22,-1.5f,3,3,3);
                for(int i:new int[]{-1,1}){
                    var tine=tilt(rod,"tine"+i,i,-16,0,0,0,i*.68f);
                    box(tine,"inner",4,-1,-5,-1,2,5,2);
                    var hook=tilt(tine,"hook",0,-4.5f,0,0,0,-i*1.04f);
                    box(hook,"hook",6,-.75f,-5,-.75f,1,6,2);
                }
            }else if(king){
                trim(head,"band",4,-6,-10,-4.6f,12,2,10);
                for(int i=-2;i<=2;i++){
                    var pin=tilt(head,"crown"+i,2*i,-9,-3.7f,0,0,i*.18f);
                    int h=6-Math.abs(i);box(pin,"plate",4,-.88f,-h,0,2,h,2);
                    box(pin,"stone",i==0?5:6,-.5f,-h+.3f,-.55f,1,2,1);
                }
                for(int i:new int[]{-1,1}){
                    box(head,"plait"+i,4,i*5.5f-.5f,-8,-4,1,9,1);
                    box(head,"weight"+i,5,i*5.5f-1,0,-4,2,2,2);
                }
            }else if(flame){
                for(int i=-2;i<=2;i++){
                    var fire=joint(head,"flame"+i,2*i,-8,i%2);
                    int h=5-(i+3)%3;box(fire,"root",4,-1,-h,-1,2,h,3);
                    box(fire,"lick",5,-.55f,-h-2,-1.25f,1,h,1);
                }
            }else{
                trim(head,"hood",1,-5,-11,-4.6f,10,2,9);
                for(int i:new int[]{-1,1})box(head,"veil"+i,7,5.1f*i-.5f,-8,-3,1,11,5);
            }
        }
        @Override public void setupAnim(T m,float limb,float amp,float age,float yaw,float pitch){
            root.getAllParts().forEach(ModelPart::resetPose);
            float beat=Mth.sin(age*.14f),walk=Mth.sin(limb*.7f)*amp,hit=Mth.sin(attackTime*Mth.PI);
            boolean mage=name.equals("hanging_mage");
            if(body.hasChild("head")){
                var head=body.getChild("head");
                head.yRot=yaw*Mth.DEG_TO_RAD;head.xRot=pitch*Mth.DEG_TO_RAD;
            }
            if(mage||name.endsWith("ghost")){
                if(mage){body.getChild("head").y+=.12f*beat;}
                else body.y+=beat*1.1f;
                for(int n=-2;n<=2;n++){
                    var fringe=body.getChild("fringe"+n);
                    fringe.xRot=.25f+.18f*Mth.sin(age*.16f+n);fringe.zRot=-.09f*n;
                    if(name.equals("burning_ghost")){
                        var fire=body.getChild("head").getChild("flame"+n);
                        fire.zRot=Mth.sin(age*.21f+n)*.16f;
                        fire.y-=Math.round(Mth.sin(age*.38f+2*n)*1.15f);
                    }
                }
                if(mage)for(int i:new int[]{-1,1}){
                    body.getChild("chain"+i).zRot+=.09f*Mth.sin(age*.11f+i);
                    body.getChild("boot"+i).xRot=.94f*walk*i;
                    body.getChild("script"+i).xRot-=Math.abs(walk)*.47f;
                }
            }
            if(name.equals("sky_whale")){
                body.y+=beat*.55f;body.getChild("tail").xRot=beat*.23f;
                for(int i:new int[]{-1,1})body.getChild("arm"+i).zRot=i*(.21f+.24f*beat);
                return;
            }
            if(name.equals("lantern_killifish")){
                float kick=Mth.sin(age*.57f+m.getId());
                body.yRot=.095f*kick;
                body.getChild("tail").yRot=Mth.sin(age*.57f+m.getId()-.87f)*.49f;
                for(int i:new int[]{-1,1})body.getChild("fin"+i).zRot=i*(.18f+.34f*beat);
                body.xRot=Mth.clamp((float)m.getDeltaMovement().y*2,-.4f,.4f);
                if(!m.isInWater()){body.zRot=Mth.HALF_PI;body.x-=3.5f;}
                return;
            }
            if(name.equals("reverse_rain_fish")){
                body.getChild("tail").yRot=Mth.sin(age*.62f)*.46f;
                for(int i:new int[]{-1,1})body.getChild("fin"+i).zRot=i*(.04f+Mth.sin(age*.37f)*.42f);
                body.xRot=Mth.clamp((float)m.getDeltaMovement().y,-.6f,.6f);return;
            }
            for(int i:new int[]{-1,1}){
                var arm=body.getChild("arm"+i);
                if(name.equals("handwalker")){
                    var leg=body.getChild("leg"+i);
                    leg.zRot=i*(.56f+.09f*beat+.22f*hit);leg.xRot=i*.21f*walk+(i<0?1.24f*hit:-.35f*hit);
                    arm.xRot=walk*i*.58f;body.yRot=hit*.68f;body.zRot=walk*.09f;
                    body.getChild("sash").xRot+=.16f*beat+.4f*hit;
                    leg.getChild("sabre").getChild("knot").xRot+=beat*.26f-hit*.88f;
                }else if(name.equals("hanging_ape")){
                    arm.zRot=i*.22f;arm.xRot=beat*i*.48f;
                    body.getChild("leg"+i).xRot=-.8f+.25f*i*beat;body.getChild("tail").xRot=.14f*beat;
                }else if(name.equals("grave_robber")){
                    arm.xRot=-walk*i*.85f-(i<0?.32f+hit*1.62f:0);body.getChild("leg"+i).xRot=i*walk*.78f;
                }else{
                    arm.xRot=(mage&&i>0?-.27f-.61f*walk:-.72f)+i*.15f*beat-hit*.88f-(mage&&m.isAggressive()?1.12f:0);
                    arm.zRot=-i*(.27f+.08f*beat);
                    if(body.hasChild("script"+i))body.getChild("script"+i).xRot+=-.16f+.14f*Mth.sin(age*.13f+i);
                    if(mage&&i<0){
                        arm.zRot=.38f;
                        var staff=arm.getChild("staff");
                        staff.xRot=-arm.xRot+.1f+hit*.53f;
                        staff.zRot=-.64f-(m.isAggressive()?.19f:0);
                        staff.getChild("seal").yRot=age*.13f;
                    }
                }
            }
        }
    }
}
