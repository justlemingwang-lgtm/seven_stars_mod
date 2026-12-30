package com.example.examplemod.client.model;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;

// Generated together with the box UV atlas by tools/azure_dragon.py.
final class AzureDragonLayer {
    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var chest = root.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(54, 76).addBox(-8F, -7F, -5F, 16F, 14F, 10F)
                .texOffs(144, 118).addBox(-6.5F, 6F, -4.6F, 13F, 3F, 9F)
                .texOffs(172, 144).addBox(-5F, -8.5F, -4.5F, 10F, 2F, 9F)
                .texOffs(56, 36).addBox(-8.5F, -4F, -3F, 1F, 6F, 6F)
                .texOffs(56, 36).addBox(7.5F, -4F, -3F, 1F, 6F, 6F),
                PartPose.offsetAndRotation(0F, -21F, -16F, 0F, 0F, 0F));
        chest.addOrReplaceChild("crest_0", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -8F, -2F, 0.698132F, 0F, 0F));
        chest.addOrReplaceChild("r_hackle_0", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-6F, -7F, -2F, 0.401426F, -0.331613F, 0F));
        chest.addOrReplaceChild("l_hackle_0", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(6F, -7F, -2F, 0.401426F, 0.331613F, 0F));
        var ribs = root.addOrReplaceChild("ribs", CubeListBuilder.create()
                .texOffs(202, 0).addBox(-8.5F, -7.5F, -5F, 17F, 15F, 10F)
                .texOffs(0, 106).addBox(-7F, 6.5F, -4.6F, 14F, 3F, 9F)
                .texOffs(216, 80).addBox(-5.5F, -9F, -4.5F, 11F, 2F, 9F)
                .texOffs(56, 36).addBox(-9F, -4F, -3F, 1F, 6F, 6F)
                .texOffs(56, 36).addBox(8F, -4F, -3F, 1F, 6F, 6F),
                PartPose.offsetAndRotation(0F, -21F, -8F, 0F, 0F, 0F));
        ribs.addOrReplaceChild("crest_1", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -8.5F, -2F, 0.698132F, 0F, 0F));
        ribs.addOrReplaceChild("r_hackle_1", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-6.5F, -7.5F, -2F, 0.401426F, -0.331613F, 0F));
        ribs.addOrReplaceChild("l_hackle_1", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(6.5F, -7.5F, -2F, 0.401426F, 0.331613F, 0F));
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(202, 0).addBox(-8.5F, -7.5F, -5F, 17F, 15F, 10F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(0, 106).addBox(-7F, 6.5F, -4.6F, 14F, 3F, 9F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(216, 80).addBox(-5.5F, -9F, -4.5F, 11F, 2F, 9F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(56, 36).addBox(-9F, -4F, -3F, 1F, 6F, 6F)
                .texOffs(56, 36).addBox(8F, -4F, -3F, 1F, 6F, 6F),
                PartPose.offsetAndRotation(0F, -21F, 0F, 0F, 0F, 0F));
        body.addOrReplaceChild("crest_2", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -8.5F, -2F, 0.698132F, 0F, 0F));
        body.addOrReplaceChild("r_hackle_2", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-6.5F, -7.5F, -2F, 0.401426F, -0.331613F, 0F));
        body.addOrReplaceChild("l_hackle_2", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(6.5F, -7.5F, -2F, 0.401426F, 0.331613F, 0F));
        var waist = root.addOrReplaceChild("waist", CubeListBuilder.create()
                .texOffs(54, 76).addBox(-8F, -7F, -5F, 16F, 14F, 10F)
                .texOffs(144, 118).addBox(-6.5F, 6F, -4.6F, 13F, 3F, 9F)
                .texOffs(172, 144).addBox(-5F, -8.5F, -4.5F, 10F, 2F, 9F)
                .texOffs(56, 36).addBox(-8.5F, -4F, -3F, 1F, 6F, 6F)
                .texOffs(56, 36).addBox(7.5F, -4F, -3F, 1F, 6F, 6F),
                PartPose.offsetAndRotation(0F, -21F, 8F, 0F, 0F, 0F));
        waist.addOrReplaceChild("crest_3", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -8F, -2F, 0.698132F, 0F, 0F));
        waist.addOrReplaceChild("r_hackle_3", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-6F, -7F, -2F, 0.401426F, -0.331613F, 0F));
        waist.addOrReplaceChild("l_hackle_3", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(6F, -7F, -2F, 0.401426F, 0.331613F, 0F));
        var hips = root.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(106, 91).addBox(-7.5F, -6.5F, -5F, 15F, 13F, 10F)
                .texOffs(144, 130).addBox(-6F, 5.5F, -4.6F, 12F, 3F, 9F)
                .texOffs(210, 156).addBox(-4.5F, -8F, -4.5F, 9F, 2F, 9F)
                .texOffs(56, 36).addBox(-8F, -4F, -3F, 1F, 6F, 6F)
                .texOffs(56, 36).addBox(7F, -4F, -3F, 1F, 6F, 6F),
                PartPose.offsetAndRotation(0F, -21F, 16F, 0F, 0F, 0F));
        hips.addOrReplaceChild("crest_4", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -7.5F, -2F, 0.698132F, 0F, 0F));
        hips.addOrReplaceChild("r_hackle_4", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-5.5F, -6.5F, -2F, 0.401426F, -0.331613F, 0F));
        hips.addOrReplaceChild("l_hackle_4", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(5.5F, -6.5F, -2F, 0.401426F, 0.331613F, 0F));
        var tail_1 = root.addOrReplaceChild("tail_1", CubeListBuilder.create()
                .texOffs(156, 96).addBox(-7F, -6F, -5F, 14F, 12F, 10F)
                .texOffs(186, 132).addBox(-5.5F, 5F, -4.6F, 11F, 3F, 9F)
                .texOffs(76, 172).addBox(-4F, -7.5F, -4.5F, 8F, 2F, 9F)
                .texOffs(56, 36).addBox(-7.5F, -4F, -3F, 1F, 6F, 6F)
                .texOffs(56, 36).addBox(6.5F, -4F, -3F, 1F, 6F, 6F),
                PartPose.offsetAndRotation(0F, -21F, 24F, 0F, 0F, 0F));
        tail_1.addOrReplaceChild("crest_5", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -7F, -2F, 0.698132F, 0F, 0F));
        tail_1.addOrReplaceChild("r_hackle_5", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-5F, -6F, -2F, 0.401426F, -0.331613F, 0F));
        tail_1.addOrReplaceChild("l_hackle_5", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(5F, -6F, -2F, 0.401426F, 0.331613F, 0F));
        var tail_2 = root.addOrReplaceChild("tail_2", CubeListBuilder.create()
                .texOffs(156, 96).addBox(-7F, -6F, -5F, 14F, 12F, 10F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(186, 132).addBox(-5.5F, 5F, -4.6F, 11F, 3F, 9F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(76, 172).addBox(-4F, -7.5F, -4.5F, 8F, 2F, 9F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(56, 36).addBox(-7.5F, -4F, -3F, 1F, 6F, 6F)
                .texOffs(56, 36).addBox(6.5F, -4F, -3F, 1F, 6F, 6F),
                PartPose.offsetAndRotation(0F, -21F, 32F, 0F, 0F, 0F));
        tail_2.addOrReplaceChild("crest_6", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -7F, -2F, 0.698132F, 0F, 0F));
        tail_2.addOrReplaceChild("r_hackle_6", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-5F, -6F, -2F, 0.401426F, -0.331613F, 0F));
        tail_2.addOrReplaceChild("l_hackle_6", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(5F, -6F, -2F, 0.401426F, 0.331613F, 0F));
        var tail_3 = root.addOrReplaceChild("tail_3", CubeListBuilder.create()
                .texOffs(204, 111).addBox(-6.5F, -5.5F, -5F, 13F, 11F, 10F)
                .texOffs(210, 144).addBox(-5F, 4.5F, -4.6F, 10F, 3F, 9F)
                .texOffs(164, 62).addBox(-3.5F, -7F, -4.5F, 7F, 2F, 9F),
                PartPose.offsetAndRotation(0F, -21F, 40F, 0F, 0F, 0F));
        tail_3.addOrReplaceChild("crest_7", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -6.5F, -2F, 0.698132F, 0F, 0F));
        tail_3.addOrReplaceChild("r_hackle_7", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-4.5F, -5.5F, -2F, 0.401426F, -0.331613F, 0F));
        tail_3.addOrReplaceChild("l_hackle_7", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(4.5F, -5.5F, -2F, 0.401426F, 0.331613F, 0F));
        var tail_4 = root.addOrReplaceChild("tail_4", CubeListBuilder.create()
                .texOffs(204, 111).addBox(-6.5F, -5.5F, -5F, 13F, 11F, 10F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(210, 144).addBox(-5F, 4.5F, -4.6F, 10F, 3F, 9F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(164, 62).addBox(-3.5F, -7F, -4.5F, 7F, 2F, 9F, new CubeDeformation(0.08F, 0.08F, 0F)),
                PartPose.offsetAndRotation(0F, -21F, 48F, 0F, 0F, 0F));
        tail_4.addOrReplaceChild("crest_8", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -6.5F, -2F, 0.698132F, 0F, 0F));
        tail_4.addOrReplaceChild("r_hackle_8", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-4.5F, -5.5F, -2F, 0.401426F, -0.331613F, 0F));
        tail_4.addOrReplaceChild("l_hackle_8", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(4.5F, -5.5F, -2F, 0.401426F, 0.331613F, 0F));
        var tail_5 = root.addOrReplaceChild("tail_5", CubeListBuilder.create()
                .texOffs(46, 126).addBox(-6F, -5F, -5F, 12F, 10F, 10F)
                .texOffs(78, 160).addBox(-4.5F, 4F, -4.6F, 9F, 3F, 9F)
                .texOffs(226, 132).addBox(-3F, -6.5F, -4.5F, 6F, 2F, 9F),
                PartPose.offsetAndRotation(0F, -21F, 56F, 0F, 0F, 0F));
        tail_5.addOrReplaceChild("crest_9", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -6F, -2F, 0.698132F, 0F, 0F));
        tail_5.addOrReplaceChild("r_hackle_9", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-4F, -5F, -2F, 0.401426F, -0.331613F, 0F));
        tail_5.addOrReplaceChild("l_hackle_9", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(4F, -5F, -2F, 0.401426F, 0.331613F, 0F));
        var tail_6 = root.addOrReplaceChild("tail_6", CubeListBuilder.create()
                .texOffs(90, 131).addBox(-5.5F, -4.5F, -5F, 11F, 9F, 10F)
                .texOffs(210, 175).addBox(-4F, 3.5F, -4.6F, 8F, 3F, 9F)
                .texOffs(30, 204).addBox(-2.5F, -6F, -4.5F, 5F, 2F, 9F),
                PartPose.offsetAndRotation(0F, -21F, 64F, 0F, 0F, 0F));
        tail_6.addOrReplaceChild("crest_10", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -5.5F, -2F, 0.698132F, 0F, 0F));
        var tail_7 = root.addOrReplaceChild("tail_7", CubeListBuilder.create()
                .texOffs(132, 142).addBox(-5F, -4F, -5F, 10F, 8F, 10F)
                .texOffs(178, 176).addBox(-3.5F, 3F, -4.6F, 7F, 3F, 9F)
                .texOffs(0, 216).addBox(-2F, -5.5F, -4.5F, 4F, 2F, 9F),
                PartPose.offsetAndRotation(0F, -21F, 72F, 0F, 0F, 0F));
        tail_7.addOrReplaceChild("crest_11", CubeListBuilder.create()
                .texOffs(188, 118).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 5F)
                .texOffs(220, 25).addBox(-1F, -1.62F, 4F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, -5F, -2F, 0.698132F, 0F, 0F));
        var tail_8 = root.addOrReplaceChild("tail_8", CubeListBuilder.create()
                .texOffs(40, 146).addBox(-4.5F, -3.5F, -5F, 9F, 7F, 10F)
                .texOffs(32, 192).addBox(-3F, 2.5F, -4.6F, 6F, 3F, 9F)
                .texOffs(226, 223).addBox(-1.5F, -5F, -4.5F, 3F, 2F, 9F),
                PartPose.offsetAndRotation(0F, -21F, 80F, 0F, 0F, 0F));
        tail_8.addOrReplaceChild("crest_12", CubeListBuilder.create()
                .texOffs(188, 118).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 5F)
                .texOffs(220, 25).addBox(-1F, -1.62F, 4F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, -4.5F, -2F, 0.698132F, 0F, 0F));
        var tail_9 = root.addOrReplaceChild("tail_9", CubeListBuilder.create()
                .texOffs(114, 160).addBox(-4F, -3F, -5F, 8F, 6F, 10F)
                .texOffs(164, 204).addBox(-2.5F, 2F, -4.6F, 5F, 3F, 9F)
                .texOffs(226, 223).addBox(-1.5F, -4.5F, -4.5F, 3F, 2F, 9F, new CubeDeformation(0.08F, 0F, 0F)),
                PartPose.offsetAndRotation(0F, -21F, 88F, 0F, 0F, 0F));
        tail_9.addOrReplaceChild("crest_13", CubeListBuilder.create()
                .texOffs(188, 118).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 5F)
                .texOffs(220, 25).addBox(-1F, -1.62F, 4F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, -4F, -2F, 0.698132F, 0F, 0F));
        var tail_10 = root.addOrReplaceChild("tail_10", CubeListBuilder.create()
                .texOffs(110, 176).addBox(-3.5F, -2.5F, -5F, 7F, 5F, 10F)
                .texOffs(148, 216).addBox(-2F, 1.5F, -4.6F, 4F, 3F, 9F)
                .texOffs(226, 223).addBox(-1.5F, -4F, -4.5F, 3F, 2F, 9F),
                PartPose.offsetAndRotation(0F, -21F, 96F, 0F, 0F, 0F));
        tail_10.addOrReplaceChild("crest_14", CubeListBuilder.create()
                .texOffs(188, 118).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 5F)
                .texOffs(220, 25).addBox(-1F, -1.62F, 4F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, -3.5F, -2F, 0.698132F, 0F, 0F));
        var tail_11 = root.addOrReplaceChild("tail_11", CubeListBuilder.create()
                .texOffs(70, 183).addBox(-3F, -2F, -5F, 6F, 4F, 10F)
                .texOffs(58, 226).addBox(-1.5F, 1F, -4.6F, 3F, 3F, 9F)
                .texOffs(226, 223).addBox(-1.5F, -3.5F, -4.5F, 3F, 2F, 9F, new CubeDeformation(0.08F, 0F, 0F)),
                PartPose.offsetAndRotation(0F, -21F, 104F, 0F, 0F, 0F));
        tail_11.addOrReplaceChild("crest_15", CubeListBuilder.create()
                .texOffs(188, 118).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 5F)
                .texOffs(220, 25).addBox(-1F, -1.62F, 4F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, -3F, -2F, 0.698132F, 0F, 0F));
        var neck = root.addOrReplaceChild("neck", CubeListBuilder.create()
                .texOffs(204, 111).addBox(-6.5F, -5.5F, -5F, 13F, 11F, 10F)
                .texOffs(210, 144).addBox(-5F, 4.5F, -4.6F, 10F, 3F, 9F)
                .texOffs(164, 62).addBox(-3.5F, -7F, -4.5F, 7F, 2F, 9F, new CubeDeformation(0F, 0.08F, 0F)),
                PartPose.offsetAndRotation(0F, -21F, -24F, 0F, 0F, 0F));
        neck.addOrReplaceChild("crest_16", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -6.5F, -2F, 0.698132F, 0F, 0F));
        neck.addOrReplaceChild("r_hackle_16", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-4.5F, -5.5F, -2F, 0.401426F, -0.331613F, 0F));
        neck.addOrReplaceChild("l_hackle_16", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(4.5F, -5.5F, -2F, 0.401426F, 0.331613F, 0F));
        var neck_2 = root.addOrReplaceChild("neck_2", CubeListBuilder.create()
                .texOffs(204, 111).addBox(-6.5F, -5.5F, -5F, 13F, 11F, 10F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(210, 144).addBox(-5F, 4.5F, -4.6F, 10F, 3F, 9F, new CubeDeformation(0.08F, 0.08F, 0F))
                .texOffs(164, 62).addBox(-3.5F, -7F, -4.5F, 7F, 2F, 9F, new CubeDeformation(0.08F, 0F, 0F)),
                PartPose.offsetAndRotation(0F, -21F, -32F, 0F, 0F, 0F));
        neck_2.addOrReplaceChild("crest_17", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -6.5F, -2F, 0.698132F, 0F, 0F));
        neck_2.addOrReplaceChild("r_hackle_17", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-4.5F, -5.5F, -2F, 0.401426F, -0.331613F, 0F));
        neck_2.addOrReplaceChild("l_hackle_17", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(4.5F, -5.5F, -2F, 0.401426F, 0.331613F, 0F));
        var neck_3 = root.addOrReplaceChild("neck_3", CubeListBuilder.create()
                .texOffs(156, 96).addBox(-7F, -6F, -5F, 14F, 12F, 10F)
                .texOffs(186, 132).addBox(-5.5F, 5F, -4.6F, 11F, 3F, 9F)
                .texOffs(76, 172).addBox(-4F, -7.5F, -4.5F, 8F, 2F, 9F),
                PartPose.offsetAndRotation(0F, -21F, -40F, 0F, 0F, 0F));
        neck_3.addOrReplaceChild("crest_18", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -7F, -2F, 0.698132F, 0F, 0F));
        neck_3.addOrReplaceChild("r_hackle_18", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-5F, -6F, -2F, 0.401426F, -0.331613F, 0F));
        neck_3.addOrReplaceChild("l_hackle_18", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(5F, -6F, -2F, 0.401426F, 0.331613F, 0F));
        var neck_4 = root.addOrReplaceChild("neck_4", CubeListBuilder.create()
                .texOffs(106, 91).addBox(-7.5F, -6.5F, -5F, 15F, 13F, 10F)
                .texOffs(144, 130).addBox(-6F, 5.5F, -4.6F, 12F, 3F, 9F)
                .texOffs(210, 156).addBox(-4.5F, -8F, -4.5F, 9F, 2F, 9F),
                PartPose.offsetAndRotation(0F, -21F, -48F, 0F, 0F, 0F));
        neck_4.addOrReplaceChild("crest_19", CubeListBuilder.create()
                .texOffs(226, 234).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 7F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 6F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(0F, -7.5F, -2F, 0.698132F, 0F, 0F));
        neck_4.addOrReplaceChild("r_hackle_19", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-5.5F, -6.5F, -2F, 0.401426F, -0.331613F, 0F));
        neck_4.addOrReplaceChild("l_hackle_19", CubeListBuilder.create()
                .texOffs(192, 204).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(5.5F, -6.5F, -2F, 0.401426F, 0.331613F, 0F));
        tail_11.addOrReplaceChild("plume_0", CubeListBuilder.create()
                .texOffs(174, 216).addBox(-2F, -2F, -1F, 4F, 4F, 9F)
                .texOffs(56, 48).addBox(-1.5F, -2.12F, 8F, 3F, 3F, 4F),
                PartPose.offsetAndRotation(0F, -1F, 2F, -0.10472F, -0.558505F, 0F));
        tail_11.addOrReplaceChild("plume_1", CubeListBuilder.create()
                .texOffs(134, 193).addBox(-2F, -2F, -1F, 4F, 4F, 11F)
                .texOffs(116, 150).addBox(-1.5F, -2.12F, 10F, 3F, 3F, 5F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.0523599F, -0.279253F, 0F));
        tail_11.addOrReplaceChild("plume_2", CubeListBuilder.create()
                .texOffs(144, 176).addBox(-2F, -2F, -1F, 4F, 4F, 13F)
                .texOffs(206, 238).addBox(-1.5F, -2.12F, 12F, 3F, 3F, 6F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.20944F, 0F, 0F));
        tail_11.addOrReplaceChild("plume_3", CubeListBuilder.create()
                .texOffs(134, 193).addBox(-2F, -2F, -1F, 4F, 4F, 11F)
                .texOffs(116, 150).addBox(-1.5F, -2.12F, 10F, 3F, 3F, 5F),
                PartPose.offsetAndRotation(0F, -1F, 2F, 0.0523599F, 0.279253F, 0F));
        tail_11.addOrReplaceChild("plume_4", CubeListBuilder.create()
                .texOffs(174, 216).addBox(-2F, -2F, -1F, 4F, 4F, 9F)
                .texOffs(56, 48).addBox(-1.5F, -2.12F, 8F, 3F, 3F, 4F),
                PartPose.offsetAndRotation(0F, -1F, 2F, -0.10472F, 0.558505F, 0F));
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(70, 0).addBox(-9F, -12F, -11F, 18F, 12F, 15F)
                .texOffs(204, 96).addBox(-6F, -14F, -8F, 12F, 3F, 12F, new CubeDeformation(0F, 0F, 0.08F))
                .texOffs(98, 114).addBox(-6F, -7F, -20F, 12F, 6F, 11F)
                .texOffs(78, 150).addBox(-7F, -8F, -22F, 14F, 5F, 5F)
                .texOffs(56, 61).addBox(-7F, -2F, -21F, 14F, 2F, 13F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(0, 92).addBox(-6F, -0.5F, -20F, 12F, 1F, 13F)
                .texOffs(242, 187).addBox(-2F, -13F, -12F, 4F, 5F, 3F)
                .texOffs(0, 227).addBox(-1.5F, -15F, -9F, 3F, 3F, 9F)
                .texOffs(82, 235).addBox(-1F, -16F, -6F, 2F, 2F, 8F)
                .texOffs(244, 25).addBox(-1F, -13F, -12.6F, 2F, 3F, 1F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(240, 203).addBox(2.5F, -9.4F, -23F, 4F, 4F, 4F)
                .texOffs(98, 100).addBox(4.6F, -1F, -21.3F, 2F, 5F, 2F)
                .texOffs(250, 25).addBox(5.1F, -1F, -14F, 1F, 3F, 2F)
                .texOffs(138, 228).addBox(4.7F, -9F, -12.1F, 5F, 5F, 7F)
                .texOffs(240, 203).addBox(-6.5F, -9.4F, -23F, 4F, 4F, 4F)
                .texOffs(98, 100).addBox(-6.6F, -1F, -21.3F, 2F, 5F, 2F)
                .texOffs(250, 25).addBox(-6.1F, -1F, -14F, 1F, 3F, 2F)
                .texOffs(138, 228).addBox(-9.7F, -9F, -12.1F, 5F, 5F, 7F),
                PartPose.offsetAndRotation(0F, -26F, -52F, 0F, 0F, 0F));
        var jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(196, 30).addBox(-6F, 1F, -15F, 12F, 3F, 17F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(164, 80).addBox(-5.5F, 0F, -14F, 11F, 1F, 15F, new CubeDeformation(0F, 0F, 0.08F))
                .texOffs(0, 184).addBox(-3.5F, -0.4F, -12F, 7F, 1F, 9F)
                .texOffs(250, 25).addBox(4.5F, -2F, -10F, 1F, 3F, 2F, new CubeDeformation(0.08F, 0.16F, 0F))
                .texOffs(250, 25).addBox(-5.5F, -2F, -10F, 1F, 3F, 2F, new CubeDeformation(0.08F, 0.16F, 0F)),
                PartPose.offsetAndRotation(0F, 0F, -6F, 0F, 0F, 0F));
        jaw.addOrReplaceChild("beard", CubeListBuilder.create()
                .texOffs(92, 208).addBox(-2F, -2F, -1F, 4F, 4F, 10F)
                .texOffs(116, 150).addBox(-1.5F, -2.12F, 9F, 3F, 3F, 5F),
                PartPose.offsetAndRotation(0F, 3F, -12F, -1.11701F, 0F, 0F));
        var left_brow = head.addOrReplaceChild("left_brow", CubeListBuilder.create()
                .texOffs(0, 194).addBox(-1F, -2F, -1F, 8F, 3F, 7F),
                PartPose.offsetAndRotation(5F, -9.3F, -12.5F, 0.20944F, 0F, -0.418879F));
        left_brow.addOrReplaceChild("left_brow_tip", CubeListBuilder.create()
                .texOffs(0, 239).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(228, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(6F, -1F, 3F, 0.20944F, 0.244346F, 0F));
        head.addOrReplaceChild("left_antler", CubeListBuilder.create()
                .texOffs(68, 238).addBox(-1.5F, -10F, -2F, 3F, 11F, 4F)
                .texOffs(120, 208).addBox(-1.5F, -11F, 1F, 3F, 3F, 11F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(246, 156).addBox(-1F, -17F, 9F, 2F, 7F, 3F, new CubeDeformation(0F, 0F, 0.08F))
                .texOffs(98, 107).addBox(-1F, -15F, 4F, 2F, 5F, 2F)
                .texOffs(248, 143).addBox(-1F, -13F, -3F, 2F, 5F, 2F),
                PartPose.offsetAndRotation(6F, -11F, -3F, 0F, 0.331613F, 0.401426F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                .texOffs(162, 229).addBox(-2F, -2F, -1F, 4F, 4F, 8F)
                .texOffs(56, 48).addBox(-1.5F, -2.12F, 7F, 3F, 3F, 4F),
                PartPose.offsetAndRotation(8F, -9F, 1F, 0.418879F, 0.663225F, 0F));
        head.addOrReplaceChild("left_ruff_0", CubeListBuilder.create()
                .texOffs(210, 187).addBox(-2.5F, -2.5F, -1F, 5F, 5F, 11F)
                .texOffs(122, 240).addBox(-2F, -2.62F, 10F, 4F, 4F, 5F),
                PartPose.offsetAndRotation(6F, -12F, -5F, 0.733038F, 0.279253F, 0F));
        head.addOrReplaceChild("left_ruff_1", CubeListBuilder.create()
                .texOffs(40, 163).addBox(-2.5F, -2.5F, -1F, 5F, 5F, 13F)
                .texOffs(102, 235).addBox(-2F, -2.62F, 12F, 4F, 4F, 6F),
                PartPose.offsetAndRotation(9F, -8F, -5F, 0.331613F, 0.349066F, 0F));
        head.addOrReplaceChild("left_ruff_2", CubeListBuilder.create()
                .texOffs(62, 197).addBox(-2F, -2F, -1F, 4F, 4F, 11F)
                .texOffs(116, 150).addBox(-1.5F, -2.12F, 10F, 3F, 3F, 5F),
                PartPose.offsetAndRotation(9F, -4F, -5F, -0.0698132F, 0.418879F, 0F));
        head.addOrReplaceChild("left_ruff_3", CubeListBuilder.create()
                .texOffs(144, 176).addBox(-2F, -2F, -1F, 4F, 4F, 13F)
                .texOffs(206, 238).addBox(-1.5F, -2.12F, 12F, 3F, 3F, 6F),
                PartPose.offsetAndRotation(9F, 0F, -5F, -0.471239F, 0.488692F, 0F));
        jaw.addOrReplaceChild("left_beard", CubeListBuilder.create()
                .texOffs(148, 208).addBox(-1F, -1F, -1F, 2F, 2F, 6F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 5F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(4F, 3F, -10F, -0.820305F, 0.401426F, 0F));
        var left_whisker = head.addOrReplaceChild("left_whisker", CubeListBuilder.create()
                .texOffs(86, 222).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 12F),
                PartPose.offsetAndRotation(6F, -3F, -20F, -0.20944F, 1.6057F, 0F));
        var left_curl_1 = left_whisker.addOrReplaceChild("left_curl_1", CubeListBuilder.create()
                .texOffs(58, 212).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 13F),
                PartPose.offsetAndRotation(0F, 0F, 10.6F, 0.0698132F, -0.733038F, 0F));
        var left_curl_2 = left_curl_1.addOrReplaceChild("left_curl_2", CubeListBuilder.create()
                .texOffs(178, 188).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 15F),
                PartPose.offsetAndRotation(0F, 0F, 11.6F, 0.488692F, -0.820305F, 0F));
        var left_curl_3 = left_curl_2.addOrReplaceChild("left_curl_3", CubeListBuilder.create()
                .texOffs(112, 222).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 13.6F, 0.139626F, -0.418879F, 0F));
        left_curl_3.addOrReplaceChild("left_curl_4", CubeListBuilder.create()
                .texOffs(48, 238).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 9F),
                PartPose.offsetAndRotation(0F, 0F, 10.6F, -0.802851F, 0.383972F, 0F));
        var front_left_leg = chest.addOrReplaceChild("front_left_leg", CubeListBuilder.create()
                .texOffs(210, 203).addBox(-3.5F, -3F, -4F, 7F, 12F, 8F)
                .texOffs(36, 181).addBox(-4F, 6F, -4.5F, 8F, 2F, 9F),
                PartPose.offsetAndRotation(6F, 2F, 0F, 0.488692F, 0F, -0.506145F));
        var front_left_shin = front_left_leg.addOrReplaceChild("front_left_shin", CubeListBuilder.create()
                .texOffs(186, 238).addBox(-2.5F, -1F, -2.5F, 5F, 10F, 5F),
                PartPose.offsetAndRotation(0F, 8F, 0F, -0.925025F, 0F, 0.314159F));
        front_left_shin.addOrReplaceChild("front_left_spur", CubeListBuilder.create()
                .texOffs(140, 240).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 6F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 5F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(2F, 1F, 2F, 0.523599F, 0.296706F, 0F));
        var front_left_paw = front_left_shin.addOrReplaceChild("front_left_paw", CubeListBuilder.create()
                .texOffs(0, 204).addBox(-3.5F, 0F, -5F, 7F, 4F, 8F)
                .texOffs(164, 193).addBox(-4F, 0F, -7F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(-4F, 2F, -9F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(164, 193).addBox(-1F, 0F, -8F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(-1F, 2F, -10F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(164, 193).addBox(2F, 0F, -7F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(2F, 2F, -9F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(178, 73).addBox(-5F, 1F, 1F, 2F, 3F, 4F, new CubeDeformation(0F, 0.08F, 0F)),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0.436332F, 0F, 0.191986F));
        var back_left_leg = hips.addOrReplaceChild("back_left_leg", CubeListBuilder.create()
                .texOffs(210, 203).addBox(-3.5F, -3F, -4F, 7F, 12F, 8F)
                .texOffs(36, 181).addBox(-4F, 6F, -4.5F, 8F, 2F, 9F),
                PartPose.offsetAndRotation(6F, 2F, 0F, -0.471239F, 0F, -0.506145F));
        var back_left_shin = back_left_leg.addOrReplaceChild("back_left_shin", CubeListBuilder.create()
                .texOffs(186, 238).addBox(-2.5F, -1F, -2.5F, 5F, 10F, 5F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0.925025F, 0F, 0.314159F));
        back_left_shin.addOrReplaceChild("back_left_spur", CubeListBuilder.create()
                .texOffs(140, 240).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 6F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 5F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(2F, 1F, 2F, 0.523599F, 0.296706F, 0F));
        back_left_shin.addOrReplaceChild("back_left_paw", CubeListBuilder.create()
                .texOffs(0, 204).addBox(-3.5F, 0F, -5F, 7F, 4F, 8F)
                .texOffs(164, 193).addBox(-4F, 0F, -7F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(-4F, 2F, -9F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(164, 193).addBox(-1F, 0F, -8F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(-1F, 2F, -10F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(164, 193).addBox(2F, 0F, -7F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(2F, 2F, -9F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(178, 73).addBox(-5F, 1F, 1F, 2F, 3F, 4F, new CubeDeformation(0F, 0.08F, 0F)),
                PartPose.offsetAndRotation(0F, 8F, 0F, -0.453786F, 0F, 0.191986F));
        front_left_paw.addOrReplaceChild("left_sword", CubeListBuilder.create()
                .texOffs(0, 166).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 15F, new CubeDeformation(0F, 0F, 0.08F))
                .texOffs(240, 211).addBox(-2.5F, -2.5F, 6F, 5F, 5F, 3F)
                .texOffs(210, 167).addBox(-7.5F, -2.5F, -10F, 15F, 5F, 3F)
                .texOffs(224, 244).addBox(-8.5F, -2F, -13F, 3F, 4F, 5F)
                .texOffs(0, 36).addBox(-4F, -1F, -37F, 2F, 2F, 26F)
                .texOffs(164, 73).addBox(-3F, -1F, -42F, 2F, 2F, 5F)
                .texOffs(224, 244).addBox(5.5F, -2F, -13F, 3F, 4F, 5F)
                .texOffs(0, 36).addBox(2F, -1F, -37F, 2F, 2F, 26F)
                .texOffs(164, 73).addBox(1F, -1F, -42F, 2F, 2F, 5F)
                .texOffs(136, 0).addBox(-3F, -1.5F, -37F, 6F, 3F, 27F, new CubeDeformation(0.08F, 0F, 0.08F))
                .texOffs(158, 241).addBox(-2F, -1.5F, -42F, 4F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0.08F))
                .texOffs(56, 55).addBox(-1F, -1F, -46F, 2F, 2F, 4F)
                .texOffs(0, 143).addBox(-0.5F, -1.9F, -30F, 1F, 4F, 19F)
                .texOffs(150, 160).addBox(-2.5F, -3F, -14F, 5F, 6F, 6F),
                PartPose.offsetAndRotation(0F, 2F, -4F, 0F, 0F, 0F));
        var right_brow = head.addOrReplaceChild("right_brow", CubeListBuilder.create()
                .texOffs(0, 194).addBox(-7F, -2F, -1F, 8F, 3F, 7F),
                PartPose.offsetAndRotation(-5F, -9.3F, -12.5F, 0.20944F, 0F, 0.418879F));
        right_brow.addOrReplaceChild("right_brow_tip", CubeListBuilder.create()
                .texOffs(0, 239).addBox(-1F, -1F, -1F, 2F, 2F, 7F)
                .texOffs(228, 25).addBox(-0.5F, -1.12F, 6F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-6F, -1F, 3F, 0.20944F, -0.244346F, 0F));
        head.addOrReplaceChild("right_antler", CubeListBuilder.create()
                .texOffs(68, 238).addBox(-1.5F, -10F, -2F, 3F, 11F, 4F)
                .texOffs(120, 208).addBox(-1.5F, -11F, 1F, 3F, 3F, 11F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(246, 156).addBox(-1F, -17F, 9F, 2F, 7F, 3F, new CubeDeformation(0F, 0F, 0.08F))
                .texOffs(98, 107).addBox(-1F, -15F, 4F, 2F, 5F, 2F)
                .texOffs(248, 143).addBox(-1F, -13F, -3F, 2F, 5F, 2F),
                PartPose.offsetAndRotation(-6F, -11F, -3F, 0F, -0.331613F, -0.401426F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(162, 229).addBox(-2F, -2F, -1F, 4F, 4F, 8F)
                .texOffs(56, 48).addBox(-1.5F, -2.12F, 7F, 3F, 3F, 4F),
                PartPose.offsetAndRotation(-8F, -9F, 1F, 0.418879F, -0.663225F, 0F));
        head.addOrReplaceChild("right_ruff_0", CubeListBuilder.create()
                .texOffs(210, 187).addBox(-2.5F, -2.5F, -1F, 5F, 5F, 11F)
                .texOffs(122, 240).addBox(-2F, -2.62F, 10F, 4F, 4F, 5F),
                PartPose.offsetAndRotation(-6F, -12F, -5F, 0.733038F, -0.279253F, 0F));
        head.addOrReplaceChild("right_ruff_1", CubeListBuilder.create()
                .texOffs(40, 163).addBox(-2.5F, -2.5F, -1F, 5F, 5F, 13F)
                .texOffs(102, 235).addBox(-2F, -2.62F, 12F, 4F, 4F, 6F),
                PartPose.offsetAndRotation(-9F, -8F, -5F, 0.331613F, -0.349066F, 0F));
        head.addOrReplaceChild("right_ruff_2", CubeListBuilder.create()
                .texOffs(62, 197).addBox(-2F, -2F, -1F, 4F, 4F, 11F)
                .texOffs(116, 150).addBox(-1.5F, -2.12F, 10F, 3F, 3F, 5F),
                PartPose.offsetAndRotation(-9F, -4F, -5F, -0.0698132F, -0.418879F, 0F));
        head.addOrReplaceChild("right_ruff_3", CubeListBuilder.create()
                .texOffs(144, 176).addBox(-2F, -2F, -1F, 4F, 4F, 13F)
                .texOffs(206, 238).addBox(-1.5F, -2.12F, 12F, 3F, 3F, 6F),
                PartPose.offsetAndRotation(-9F, 0F, -5F, -0.471239F, -0.488692F, 0F));
        jaw.addOrReplaceChild("right_beard", CubeListBuilder.create()
                .texOffs(148, 208).addBox(-1F, -1F, -1F, 2F, 2F, 6F)
                .texOffs(212, 25).addBox(-0.5F, -1.12F, 5F, 1F, 1F, 3F),
                PartPose.offsetAndRotation(-4F, 3F, -10F, -0.820305F, -0.401426F, 0F));
        var right_whisker = head.addOrReplaceChild("right_whisker", CubeListBuilder.create()
                .texOffs(86, 222).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 12F),
                PartPose.offsetAndRotation(-6F, -3F, -20F, -0.20944F, -1.6057F, 0F));
        var right_curl_1 = right_whisker.addOrReplaceChild("right_curl_1", CubeListBuilder.create()
                .texOffs(58, 212).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 13F),
                PartPose.offsetAndRotation(0F, 0F, 10.6F, 0.0698132F, 0.733038F, 0F));
        var right_curl_2 = right_curl_1.addOrReplaceChild("right_curl_2", CubeListBuilder.create()
                .texOffs(178, 188).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 15F),
                PartPose.offsetAndRotation(0F, 0F, 11.6F, 0.488692F, 0.820305F, 0F));
        var right_curl_3 = right_curl_2.addOrReplaceChild("right_curl_3", CubeListBuilder.create()
                .texOffs(112, 222).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 12F),
                PartPose.offsetAndRotation(0F, 0F, 13.6F, 0.139626F, 0.418879F, 0F));
        right_curl_3.addOrReplaceChild("right_curl_4", CubeListBuilder.create()
                .texOffs(48, 238).addBox(-0.5F, -0.5F, -0.4F, 1F, 1F, 9F),
                PartPose.offsetAndRotation(0F, 0F, 10.6F, -0.802851F, -0.383972F, 0F));
        var front_right_leg = chest.addOrReplaceChild("front_right_leg", CubeListBuilder.create()
                .texOffs(210, 203).addBox(-3.5F, -3F, -4F, 7F, 12F, 8F)
                .texOffs(36, 181).addBox(-4F, 6F, -4.5F, 8F, 2F, 9F),
                PartPose.offsetAndRotation(-6F, 2F, 0F, 0.488692F, 0F, 0.506145F));
        var front_right_shin = front_right_leg.addOrReplaceChild("front_right_shin", CubeListBuilder.create()
                .texOffs(186, 238).addBox(-2.5F, -1F, -2.5F, 5F, 10F, 5F),
                PartPose.offsetAndRotation(0F, 8F, 0F, -0.925025F, 0F, -0.314159F));
        front_right_shin.addOrReplaceChild("front_right_spur", CubeListBuilder.create()
                .texOffs(140, 240).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 6F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 5F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(-2F, 1F, 2F, 0.523599F, -0.296706F, 0F));
        var front_right_paw = front_right_shin.addOrReplaceChild("front_right_paw", CubeListBuilder.create()
                .texOffs(0, 204).addBox(-3.5F, 0F, -5F, 7F, 4F, 8F)
                .texOffs(164, 193).addBox(-4F, 0F, -7F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(-4F, 2F, -9F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(164, 193).addBox(-1F, 0F, -8F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(-1F, 2F, -10F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(164, 193).addBox(2F, 0F, -7F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(2F, 2F, -9F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(178, 73).addBox(3F, 1F, 1F, 2F, 3F, 4F, new CubeDeformation(0F, 0.08F, 0F)),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0.436332F, 0F, -0.191986F));
        var back_right_leg = hips.addOrReplaceChild("back_right_leg", CubeListBuilder.create()
                .texOffs(210, 203).addBox(-3.5F, -3F, -4F, 7F, 12F, 8F)
                .texOffs(36, 181).addBox(-4F, 6F, -4.5F, 8F, 2F, 9F),
                PartPose.offsetAndRotation(-6F, 2F, 0F, -0.471239F, 0F, 0.506145F));
        var back_right_shin = back_right_leg.addOrReplaceChild("back_right_shin", CubeListBuilder.create()
                .texOffs(186, 238).addBox(-2.5F, -1F, -2.5F, 5F, 10F, 5F),
                PartPose.offsetAndRotation(0F, 8F, 0F, 0.925025F, 0F, -0.314159F));
        back_right_shin.addOrReplaceChild("back_right_spur", CubeListBuilder.create()
                .texOffs(140, 240).addBox(-1.5F, -1.5F, -1F, 3F, 3F, 6F)
                .texOffs(202, 25).addBox(-1F, -1.62F, 5F, 2F, 2F, 3F),
                PartPose.offsetAndRotation(-2F, 1F, 2F, 0.523599F, -0.296706F, 0F));
        back_right_shin.addOrReplaceChild("back_right_paw", CubeListBuilder.create()
                .texOffs(0, 204).addBox(-3.5F, 0F, -5F, 7F, 4F, 8F)
                .texOffs(164, 193).addBox(-4F, 0F, -7F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(-4F, 2F, -9F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(164, 193).addBox(-1F, 0F, -8F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(-1F, 2F, -10F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(164, 193).addBox(2F, 0F, -7F, 2F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0F))
                .texOffs(188, 126).addBox(2F, 2F, -9F, 2F, 3F, 3F, new CubeDeformation(0.08F, 0F, 0F))
                .texOffs(178, 73).addBox(3F, 1F, 1F, 2F, 3F, 4F, new CubeDeformation(0F, 0.08F, 0F)),
                PartPose.offsetAndRotation(0F, 8F, 0F, -0.453786F, 0F, -0.191986F));
        front_right_paw.addOrReplaceChild("right_sword", CubeListBuilder.create()
                .texOffs(0, 166).addBox(-1.5F, -1.5F, -8F, 3F, 3F, 15F, new CubeDeformation(0F, 0F, 0.08F))
                .texOffs(240, 211).addBox(-2.5F, -2.5F, 6F, 5F, 5F, 3F)
                .texOffs(210, 167).addBox(-7.5F, -2.5F, -10F, 15F, 5F, 3F)
                .texOffs(224, 244).addBox(-8.5F, -2F, -13F, 3F, 4F, 5F)
                .texOffs(0, 36).addBox(-4F, -1F, -37F, 2F, 2F, 26F)
                .texOffs(164, 73).addBox(-3F, -1F, -42F, 2F, 2F, 5F)
                .texOffs(224, 244).addBox(5.5F, -2F, -13F, 3F, 4F, 5F)
                .texOffs(0, 36).addBox(2F, -1F, -37F, 2F, 2F, 26F)
                .texOffs(164, 73).addBox(1F, -1F, -42F, 2F, 2F, 5F)
                .texOffs(136, 0).addBox(-3F, -1.5F, -37F, 6F, 3F, 27F, new CubeDeformation(0.08F, 0F, 0.08F))
                .texOffs(158, 241).addBox(-2F, -1.5F, -42F, 4F, 3F, 5F, new CubeDeformation(0F, 0.08F, 0.08F))
                .texOffs(56, 55).addBox(-1F, -1F, -46F, 2F, 2F, 4F)
                .texOffs(0, 143).addBox(-0.5F, -1.9F, -30F, 1F, 4F, 19F)
                .texOffs(150, 160).addBox(-2.5F, -3F, -14F, 5F, 6F, 6F),
                PartPose.offsetAndRotation(0F, 2F, -4F, 0F, 0F, 0F));
        var wing_blades = ribs.addOrReplaceChild("wing_blades", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, -3F, 0F, 0F, 0F, 0F));
        var left_wing = wing_blades.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(200, 223).addBox(-3.5F, -4F, -2F, 7F, 9F, 6F),
                PartPose.offsetAndRotation(6F, 0F, 0F, 0F, 0.837758F, 0F));
        left_wing.addOrReplaceChild("left_fin_0", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2F, -2F, -2F, 4F, 5F, 31F)
                .texOffs(70, 27).addBox(1.5F, -2.5F, -1F, 1F, 3F, 31F)
                .texOffs(110, 62).addBox(-3.5F, -1.5F, -1F, 3F, 5F, 24F)
                .texOffs(132, 131).addBox(1F, -3F, -2F, 2F, 6F, 4F, new CubeDeformation(0F, 0.08F, 0.08F))
                .texOffs(102, 191).addBox(1.5F, 1.1F, 3F, 1F, 2F, 15F)
                .texOffs(18, 243).addBox(-1F, -2F, 29F, 2F, 3F, 7F)
                .texOffs(236, 25).addBox(-0.5F, -1.5F, 36F, 1F, 2F, 3F),
                PartPose.offsetAndRotation(2F, -2F, 0F, 0.383972F, 0F, 0F));
        left_wing.addOrReplaceChild("left_fin_1", CubeListBuilder.create()
                .texOffs(134, 30).addBox(-2F, -2F, -2F, 4F, 5F, 27F)
                .texOffs(196, 50).addBox(1.5F, -2.5F, -1F, 1F, 3F, 27F)
                .texOffs(0, 118).addBox(-3.5F, -1.5F, -1F, 3F, 5F, 20F)
                .texOffs(132, 131).addBox(1F, -3F, -2F, 2F, 6F, 4F, new CubeDeformation(0F, 0.08F, 0.08F))
                .texOffs(30, 215).addBox(1.5F, 1.1F, 3F, 1F, 2F, 13F)
                .texOffs(18, 243).addBox(-1F, -2F, 25F, 2F, 3F, 7F)
                .texOffs(236, 25).addBox(-0.5F, -1.5F, 32F, 1F, 2F, 3F),
                PartPose.offsetAndRotation(2F, 0F, 2F, 0.139626F, -0.279253F, 0F));
        left_wing.addOrReplaceChild("left_fin_2", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-2F, -2F, -2F, 4F, 5F, 23F)
                .texOffs(50, 100).addBox(1.5F, -2.5F, -1F, 1F, 3F, 23F)
                .texOffs(172, 155).addBox(-3.5F, -1.5F, -1F, 3F, 5F, 16F)
                .texOffs(132, 131).addBox(1F, -3F, -2F, 2F, 6F, 4F, new CubeDeformation(0F, 0.08F, 0.08F))
                .texOffs(24, 230).addBox(1.5F, 1.1F, 3F, 1F, 2F, 11F)
                .texOffs(18, 243).addBox(-1F, -2F, 21F, 2F, 3F, 7F)
                .texOffs(236, 25).addBox(-0.5F, -1.5F, 28F, 1F, 2F, 3F),
                PartPose.offsetAndRotation(2F, 2F, 4F, -0.10472F, -0.558505F, 0F));
        var right_wing = wing_blades.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(200, 223).addBox(-3.5F, -4F, -2F, 7F, 9F, 6F),
                PartPose.offsetAndRotation(-6F, 0F, 0F, 0F, -0.837758F, 0F));
        right_wing.addOrReplaceChild("right_fin_0", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2F, -2F, -2F, 4F, 5F, 31F)
                .texOffs(70, 27).addBox(-2.5F, -2.5F, -1F, 1F, 3F, 31F)
                .texOffs(110, 62).addBox(0.5F, -1.5F, -1F, 3F, 5F, 24F)
                .texOffs(132, 131).addBox(-3F, -3F, -2F, 2F, 6F, 4F, new CubeDeformation(0F, 0.08F, 0.08F))
                .texOffs(102, 191).addBox(-2.5F, 1.1F, 3F, 1F, 2F, 15F)
                .texOffs(18, 243).addBox(-1F, -2F, 29F, 2F, 3F, 7F)
                .texOffs(236, 25).addBox(-0.5F, -1.5F, 36F, 1F, 2F, 3F),
                PartPose.offsetAndRotation(-2F, -2F, 0F, 0.383972F, 0F, 0F));
        right_wing.addOrReplaceChild("right_fin_1", CubeListBuilder.create()
                .texOffs(134, 30).addBox(-2F, -2F, -2F, 4F, 5F, 27F)
                .texOffs(196, 50).addBox(-2.5F, -2.5F, -1F, 1F, 3F, 27F)
                .texOffs(0, 118).addBox(0.5F, -1.5F, -1F, 3F, 5F, 20F)
                .texOffs(132, 131).addBox(-3F, -3F, -2F, 2F, 6F, 4F, new CubeDeformation(0F, 0.08F, 0.08F))
                .texOffs(30, 215).addBox(-2.5F, 1.1F, 3F, 1F, 2F, 13F)
                .texOffs(18, 243).addBox(-1F, -2F, 25F, 2F, 3F, 7F)
                .texOffs(236, 25).addBox(-0.5F, -1.5F, 32F, 1F, 2F, 3F),
                PartPose.offsetAndRotation(-2F, 0F, 2F, 0.139626F, 0.279253F, 0F));
        right_wing.addOrReplaceChild("right_fin_2", CubeListBuilder.create()
                .texOffs(0, 64).addBox(-2F, -2F, -2F, 4F, 5F, 23F)
                .texOffs(50, 100).addBox(-2.5F, -2.5F, -1F, 1F, 3F, 23F)
                .texOffs(172, 155).addBox(0.5F, -1.5F, -1F, 3F, 5F, 16F)
                .texOffs(132, 131).addBox(-3F, -3F, -2F, 2F, 6F, 4F, new CubeDeformation(0F, 0.08F, 0.08F))
                .texOffs(24, 230).addBox(-2.5F, 1.1F, 3F, 1F, 2F, 11F)
                .texOffs(18, 243).addBox(-1F, -2F, 21F, 2F, 3F, 7F)
                .texOffs(236, 25).addBox(-0.5F, -1.5F, 28F, 1F, 2F, 3F),
                PartPose.offsetAndRotation(-2F, 2F, 4F, -0.10472F, 0.558505F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }
}
