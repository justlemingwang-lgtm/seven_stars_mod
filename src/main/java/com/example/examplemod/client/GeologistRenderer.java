package com.example.examplemod.client;

import com.example.examplemod.disorder.Geologist;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import static net.minecraft.world.level.block.Blocks.*;

/** Villager clothing, a carbide lamp and a broken arm supported by a sling. */
final class GeologistRenderer extends MobRenderer<Geologist,VillagerModel<Geologist>> {
    private static final ResourceLocation BASE=ResourceLocation.fromNamespaceAndPath("minecraft","textures/entity/villager/villager.png");
    GeologistRenderer(EntityRendererProvider.Context context){
        super(context,new VillagerModel<>(context.bakeLayer(ModelLayers.VILLAGER)),.5f);
        addLayer(new VillagerProfessionLayer<>(this,context.getResourceManager(),"villager"));
        addLayer(new FieldGear(this,context.getBlockRenderDispatcher()));
    }
    @Override public ResourceLocation getTextureLocation(Geologist mob){return BASE;}
    @Override protected void scale(Geologist mob,PoseStack pose,float partial){
        pose.scale(.91F,.91F,.91F);
        if(mob.trapped())pose.translate(0,.38,0);
        getModel().root().getChild("arms").visible=!mob.trapped();
    }
    private static final class FieldGear extends RenderLayer<Geologist,VillagerModel<Geologist>> {
        private final BlockRenderDispatcher blocks;
        FieldGear(GeologistRenderer renderer,BlockRenderDispatcher blocks){super(renderer);this.blocks=blocks;}
        @Override public void render(PoseStack pose,MultiBufferSource source,int light,Geologist mob,float walk,
                                     float amount,float partial,float age,float yaw,float pitch){
            if(mob.isInvisible())return;
            var kit=new Kit(blocks,pose,source,light);
            pose.pushPose();
            getParentModel().getHead().translateAndRotate(pose);
            kit.part(YELLOW_TERRACOTTA,0,-9,0,9.5,3.5,9.5,0);
            kit.part(YELLOW_CONCRETE,0,-7.5,-.75,10.5,1,11,0);
            kit.part(STRIPPED_DARK_OAK_LOG,0,-9,-4.9,3.4,3.5,1.3,0);
            kit.part(SHROOMLIGHT,0,-9,-5.8,2.25,2.25,.6,0);
            pose.popPose();
            kit.part(SPRUCE_PLANKS,0,6,4,8,9,3,0);
            kit.part(STRIPPED_BIRCH_LOG,0,2,5,10,2,2.6,0);
            if(!mob.rescued()&&!mob.trapped()){
                pose.pushPose();
                getParentModel().root().getChild("arms").translateAndRotate(pose);
                kit.part(WHITE_WOOL,3,4,0,7,4.4,4.45,0);
                kit.part(BROWN_WOOL,4,4,0,1,4.7,4.7,0);
                kit.part(WHITE_TERRACOTTA,1,4,0,1.2,4.6,4.6,0);
                pose.popPose();
                kit.part(WHITE_WOOL,-.3,3,-5.45,1.35,9,.8,-39);
            }
            if(!mob.trapped())return;
            // One arm reaches over the buried beam, lit by the lamp on the survivor's helmet.
            kit.part(TERRACOTTA,-6,-1,-3,3.6,7,3.6,-16);
            kit.part(WHITE_WOOL,-6.5,-2.6,-3,4,2,4,-16);
            kit.part(BROWN_WOOL,-7.5,-5.4,-3,4,3.8,4,-19);
            kit.part(SPRUCE_PLANKS,-7.9,-6.7,-3,4.1,1.4,4.1,-19);
            kit.part(WHITE_WOOL,4,4,-4,6,3.7,4,12);
            kit.part(CRACKED_STONE_BRICKS,-6,12,0,10,11,12,-13);
            kit.part(TUFF,6,13,2,9,10,12,11);
            kit.part(ANDESITE,1,13,-6,12,8,7,5);
            kit.part(COBBLESTONE,-6,6,-5,6,5,7,18);
            kit.part(STONE_BRICKS,6,8,-6,7,5,6,-24);
            kit.part(TUFF,-3,9,-9,5,3.5,5,6);
            kit.part(STRIPPED_DARK_OAK_LOG,0,6,-5,20,3,4,17);
            kit.part(CRACKED_STONE_BRICKS,7,3,1,6,6,7,-15);
        }
    }
    private record Kit(BlockRenderDispatcher blocks,PoseStack pose,MultiBufferSource source,int light){
        void part(Block block,double x,double y,double z,double w,double h,double d,float roll){
            pose.pushPose();
            pose.translate(x/16,y/16,z/16);
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
            pose.mulPose(Axis.XP.rotationDegrees(180));
            pose.scale((float)w/16,(float)h/16,(float)d/16);
            pose.translate(-.5,-.5,-.5);
            blocks.renderSingleBlock(block.defaultBlockState(),pose,source,
                    block==SHROOMLIGHT?LightTexture.FULL_BRIGHT:light,OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }
}
