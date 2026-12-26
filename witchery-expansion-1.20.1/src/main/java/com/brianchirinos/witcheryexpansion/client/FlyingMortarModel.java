package com.brianchirinos.witcheryexpansion.client;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.entity.FlyingMortarEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * Port of 1.7.10 ModelFlyingMortar (64x64 texture sheet: bottom, 4 walls, and angled mystic pestle).
 */
public class FlyingMortarModel extends EntityModel<FlyingMortarEntity> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(WitcheryExpansion.MOD_ID, "flying_mortar"), "main");

    private final ModelPart root;

    public FlyingMortarModel(ModelPart root) {
        this.root = root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition partRoot = mesh.getRoot();

        partRoot.addOrReplaceChild("bottom",
                CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, 0.0F, -8.0F, 16.0F, 2.0F, 16.0F),
                PartPose.offset(0.0F, 22.0F, 0.0F));

        partRoot.addOrReplaceChild("wall_front",
                CubeListBuilder.create().texOffs(0, 18).addBox(-8.0F, -10.0F, -8.0F, 16.0F, 10.0F, 2.0F),
                PartPose.offset(0.0F, 22.0F, 0.0F));

        partRoot.addOrReplaceChild("wall_back",
                CubeListBuilder.create().texOffs(0, 18).addBox(-8.0F, -10.0F, 6.0F, 16.0F, 10.0F, 2.0F),
                PartPose.offset(0.0F, 22.0F, 0.0F));

        partRoot.addOrReplaceChild("wall_left",
                CubeListBuilder.create().texOffs(36, 18).addBox(-8.0F, -10.0F, -6.0F, 2.0F, 10.0F, 12.0F),
                PartPose.offset(0.0F, 22.0F, 0.0F));

        partRoot.addOrReplaceChild("wall_right",
                CubeListBuilder.create().texOffs(36, 18).addBox(6.0F, -10.0F, -6.0F, 2.0F, 10.0F, 12.0F),
                PartPose.offset(0.0F, 22.0F, 0.0F));

        partRoot.addOrReplaceChild("pestle",
                CubeListBuilder.create().texOffs(0, 32).addBox(-1.5F, -16.0F, -1.5F, 3.0F, 18.0F, 3.0F),
                PartPose.offsetAndRotation(3.0F, 20.0F, 3.0F, 0.35F, 0.0F, -0.35F));

        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(FlyingMortarEntity entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float red, float green, float blue, float alpha) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, red, green, blue, alpha);
    }
}
