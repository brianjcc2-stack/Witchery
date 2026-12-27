package com.brianchirinos.witcheryexpansion.client;

import com.brianchirinos.witcheryexpansion.block.ApothecaryBlockEntity;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Live 3D BlockEntityRenderer displaying real stored items inside Apothecary Jars,
 * Potion Shelves, Witch Racks, and Broom Stands (closing the 1.7.10 TESR parity gap).
 */
public class ApothecaryBlockEntityRenderer implements BlockEntityRenderer<ApothecaryBlockEntity> {
    private final ItemRenderer itemRenderer;

    public ApothecaryBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {
        this.itemRenderer = ctx.getItemRenderer();
    }

    @Override
    public void render(ApothecaryBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        float time = be.getLevel() != null ? be.getLevel().getGameTime() + partialTick : partialTick;

        if (state.is(ModBlocks.APOTHECARY_JAR.get())) {
            List<ItemStack> items = be.getDisplayItems(1);
            if (items.isEmpty()) return;
            poseStack.pushPose();
            poseStack.translate(0.5, 0.38 + Math.sin(time * 0.06) * 0.03, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.8f));
            poseStack.scale(0.45f, 0.45f, 0.45f);
            itemRenderer.renderStatic(items.get(0), ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), 0);
            poseStack.popPose();
        } else if (state.is(ModBlocks.POTION_SHELF.get())) {
            List<ItemStack> items = be.getDisplayItems(3);
            for (int i = 0; i < items.size(); i++) {
                poseStack.pushPose();
                double ox = 0.25 + i * 0.25;
                poseStack.translate(ox, 0.45, 0.5);
                poseStack.mulPose(Axis.YP.rotationDegrees(time * 0.6f + i * 40f));
                poseStack.scale(0.32f, 0.32f, 0.32f);
                itemRenderer.renderStatic(items.get(i), ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), i);
                poseStack.popPose();
            }
        } else if (state.is(ModBlocks.WITCH_RACK.get()) || state.is(ModBlocks.BROOM_STAND.get())) {
            List<ItemStack> items = be.getDisplayItems(2);
            for (int i = 0; i < items.size(); i++) {
                poseStack.pushPose();
                double ox = items.size() == 1 ? 0.5 : (0.32 + i * 0.36);
                poseStack.translate(ox, 0.58, 0.5);
                poseStack.mulPose(Axis.ZP.rotationDegrees(i == 0 ? 18f : -18f));
                poseStack.scale(0.55f, 0.55f, 0.55f);
                itemRenderer.renderStatic(items.get(i), ItemDisplayContext.FIXED, packedLight, packedOverlay, poseStack, buffer, be.getLevel(), i);
                poseStack.popPose();
            }
        }
    }
}
