package com.mbx.dynamickeycards.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The outline around one device, in whichever color says why it is there - see {@link HighlightStyle}. */
public final class DeviceBox {

    /**
     * Insets the shape AABB by 1/128, shrinking it slightly *into* the block, before a second,
     * camera-relative inflate (below) is applied on top - by the same 1/128, in the opposite
     * direction, whenever the camera is outside the box (the ordinary case). The two cancel out
     * exactly, so the line lands flush on the true shape boundary; the one case that doesn't
     * cancel is the camera clipped *inside* the box, where the second inflate deflates further
     * inward instead, keeping the highlight visible without the camera poking through opaque
     * geometry.
     */
    private static final double CALLER_INFLATE = -0.0078125;
    /** The camera-relative inflate magnitude - see {@link #CALLER_INFLATE}. */
    private static final float CAMERA_RELATIVE_INFLATE = 1 / 128f;

    private DeviceBox() {
    }

    /** @param pose the stage's own, whose origin is the camera at {@code cam} */
    public static void render(PoseStack.Pose pose, VertexConsumer consumer, ClientLevel level, BlockPos pos, Vec3 cam,
                              int color, float alpha) {
        VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
        if (shape.isEmpty()) {
            return;
        }
        // The overall bounding envelope, not shape.toAabbs()'s exact constituent boxes - a
        // ceiling sensor's real shape is 11 separate boxes (a thin rim plus a raised interior),
        // which traced a jagged multi-box outline instead of one clean box. Every other
        // highlightable block's shape is already a single box, so this is a no-op difference for
        // them - bounds() of one box is that box.
        AABB box = shape.bounds().inflate(CALLER_INFLATE).move(Vec3.atLowerCornerOf(pos).subtract(cam));
        boolean cameraInside = box.contains(Vec3.ZERO);
        box = box.inflate(cameraInside ? -CAMERA_RELATIVE_INFLATE : CAMERA_RELATIVE_INFLATE);
        BoxRenderUtil.renderThickBoxEdges(pose, consumer, box, HighlightStyle.LINE_WIDTH * alpha,
                ((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, alpha);
    }
}
