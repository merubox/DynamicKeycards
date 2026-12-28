package com.mbx.dynamickeycards.client;

import com.mbx.dynamickeycards.DKClientEvents;
import com.mbx.dynamickeycards.DynamicKeycards;
import com.mbx.dynamickeycards.block.ClientLinkLines;
import com.mbx.dynamickeycards.item.LinkerItem;
import com.mbx.dynamickeycards.network.LinkLinesPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * While a linker is in hand, a line between every two linked devices the server says this player
 * may see ({@code LinkLines}) - one edge of the bind-target highlight's box, stretched between
 * them - and that box itself, in amber, around every device that has lost its link.
 */
@EventBusSubscriber(modid = DynamicKeycards.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class LinkLineRenderer {

    private static final HighlightStyle.Fade FADE = new HighlightStyle.Fade();

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        FADE.tick(minecraft.player != null && LinkerItem.isHeldBy(minecraft.player));
        if (FADE.isOver()) {
            ClientLinkLines.clear();
        }
    }

    @SubscribeEvent
    static void onRenderLevelStage(RenderLevelStageEvent event) {
        ClientLevel level = Minecraft.getInstance().level;
        LinkLinesPayload shown = ClientLinkLines.in(level);
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || shown.equals(LinkLinesPayload.NOTHING) || level == null) {
            return;
        }
        float alpha = FADE.alpha(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (alpha < HighlightStyle.ALPHA_CUTOFF) {
            return;
        }
        int color = HighlightStyle.color(event.getRenderTick());
        PoseStack.Pose pose = event.getPoseStack().last();
        Vec3 cam = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffer = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer consumer = buffer.getBuffer(HighlightStyle.EDGE_LIT);
        for (LinkLinesPayload.Line line : shown.lines()) {
            BoxRenderUtil.renderThickLine(pose, consumer, middleOf(level, line.from()).subtract(cam),
                    middleOf(level, line.to()).subtract(cam), HighlightStyle.LINE_WIDTH * alpha,
                    ((color >> 16) & 0xFF) / 255f, ((color >> 8) & 0xFF) / 255f, (color & 0xFF) / 255f, alpha);
        }
        int lostColor = HighlightStyle.lostLinkColor(event.getRenderTick());
        for (BlockPos pos : shown.lostLinks()) {
            // a picked one already has a box, and that it is picked is the more useful thing to show
            if (!DKClientEvents.isHighlighting(pos)) {
                DeviceBox.render(pose, consumer, level, pos, cam, lostColor, alpha);
            }
        }
        buffer.endBatch(HighlightStyle.EDGE_LIT);
    }

    /** Of the device itself, which mostly hugs one side of its block. The block's own middle while its chunk isn't here. */
    private static Vec3 middleOf(ClientLevel level, BlockPos pos) {
        VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
        return shape.isEmpty() ? Vec3.atCenterOf(pos) : shape.bounds().getCenter().add(Vec3.atLowerCornerOf(pos));
    }
}
