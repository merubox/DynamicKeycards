package com.mbx.dynamickeycards;

import com.mbx.dynamickeycards.block.CardReaderBlock;
import com.mbx.dynamickeycards.block.ClientDeviceCache;
import com.mbx.dynamickeycards.block.MotionSensorBlock;
import com.mbx.dynamickeycards.block.ReceiverBlock;
import com.mbx.dynamickeycards.block.SirenBlock;
import com.mbx.dynamickeycards.block.TransmitterBlock;
import com.mbx.dynamickeycards.client.DeviceBox;
import com.mbx.dynamickeycards.client.HighlightStyle;
import com.mbx.dynamickeycards.item.BoundSensorBlockItem;
import com.mbx.dynamickeycards.item.LinkedReaderBlockItem;
import com.mbx.dynamickeycards.item.PickedDevice;
import com.mbx.dynamickeycards.registry.DKComponents;
import com.mbx.dynamickeycards.item.SourceBindableItem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Highlights the reader, transmitter, or sensor a held {@link BoundSensorBlockItem},
 * {@link LinkedReaderBlockItem}, or {@link ReceiverBlockItem} is set to connect with:
 *
 * <ul>
 *   <li>Shown every frame regardless of where the player is looking, for the specific target
 *   block only, out to 64 blocks - refreshed every tick the item is held.</li>
 *   <li><b>Edges only, no face fill.</b> Just the 12 edges of the reader's own selection shape.</li>
 *   <li>The 12 edges are real solid geometry, not thin {@code GL_LINES} - each one an actual
 *   6-faced cuboid, drawn opaque and lit ({@code DefaultVertexFormat.NEW_ENTITY} +
 *   {@code RENDERTYPE_ENTITY_SOLID_SHADER}, real lightmap/overlay - see {@link HighlightStyle#EDGE_LIT}). Being
 *   opaque means overlapping geometry at the 12 edges' shared corners doesn't double-blend into a
 *   visible seam the way translucent quads would - only the shrinking width (see below) carries
 *   the fade.</li>
 *   <li>Every edge cuboid uses the same constant {@code (0,1,0)} normal rather than its true
 *   geometric one, so the whole box reads as one uniformly-lit surface rather than
 *   individually-shaded edges - flat and even under both vanilla lighting and a shader pack, by
 *   design.</li>
 *   <li>How it goes away once the item is put away: {@link HighlightStyle.Fade}.</li>
 * </ul>
 */
@EventBusSubscriber(modid = DynamicKeycards.MOD_ID, bus = EventBusSubscriber.Bus.GAME, value = Dist.CLIENT)
public class DKClientEvents {

    private static final double MAX_RANGE = 64.0;

    @Nullable
    private static BlockPos highlightTarget;
    private static final HighlightStyle.Fade FADE = new HighlightStyle.Fade();

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        BlockPos target = null;
        if (player != null && minecraft.level != null) {
            BlockPos bound = highlightTargetOf(player);
            if (bound != null && player.canInteractWithBlock(bound, MAX_RANGE)
                    && isHighlightable(minecraft.level.getBlockState(bound).getBlock())) {
                target = bound;
            }
        }
        FADE.tick(target != null);
        if (target != null) {
            highlightTarget = target;
        } else if (FADE.isOver()) {
            highlightTarget = null;
        }
    }

    @SubscribeEvent
    static void onRenderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || highlightTarget == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        BlockState readerState = minecraft.level.getBlockState(highlightTarget);
        if (!isHighlightable(readerState.getBlock())) {
            return;
        }
        float alpha = FADE.alpha(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (alpha < HighlightStyle.ALPHA_CUTOFF) {
            return;
        }

        int color = HighlightStyle.color(event.getRenderTick());
        MultiBufferSource.BufferSource buffer = minecraft.renderBuffers().bufferSource();
        VertexConsumer edgeConsumer = buffer.getBuffer(HighlightStyle.EDGE_LIT);
        DeviceBox.render(event.getPoseStack().last(), edgeConsumer, minecraft.level, highlightTarget,
                event.getCamera().getPosition(), color, alpha);
        buffer.endBatch(HighlightStyle.EDGE_LIT);
    }

    /** Whether the box is around the device at {@code pos} right now, fading out included. */
    public static boolean isHighlighting(BlockPos pos) {
        return pos.equals(highlightTarget);
    }

    @Nullable
    private static BlockPos highlightTargetOf(LocalPlayer player) {
        BlockPos main = targetOf(player.getMainHandItem());
        if (main != null) {
            return main;
        }
        return targetOf(player.getOffhandItem());
    }

    /**
     * The reader, transmitter, or sensor a held {@link BoundSensorBlockItem},
     * {@link LinkedReaderBlockItem}, or {@link SourceBindableItem} is set to connect with, or a
     * linker has picked, if any.
     */
    @Nullable
    private static BlockPos targetOf(ItemStack stack) {
        if (stack.getItem() instanceof BoundSensorBlockItem) {
            UUID boundReader = BoundSensorBlockItem.boundReader(stack);
            UUID targetId = boundReader != null ? boundReader : BoundSensorBlockItem.boundSensor(stack);
            return targetId != null ? ClientDeviceCache.getPosition(targetId) : null;
        }
        if (stack.getItem() instanceof LinkedReaderBlockItem) {
            UUID targetId = LinkedReaderBlockItem.linkedReader(stack);
            return targetId != null ? ClientDeviceCache.getPosition(targetId) : null;
        }
        PickedDevice picked = stack.get(DKComponents.PICKED_DEVICE.get());
        if (picked != null) {
            return ClientDeviceCache.getPosition(picked.deviceId());
        }
        // the receiver and the siren both tune to a SignalSource through the same component
        UUID boundSource = SourceBindableItem.boundSource(stack);
        if (boundSource != null) {
            return ClientDeviceCache.getPosition(boundSource);
        }
        return null;
    }

    /**
     * Whether {@code block} is a valid highlight target: anything a held item can be tuned to, plus
     * the receiver and the siren, which only a linker can have picked.
     */
    private static boolean isHighlightable(Block block) {
        return block instanceof CardReaderBlock || block instanceof MotionSensorBlock || block instanceof TransmitterBlock
                || block instanceof ReceiverBlock || block instanceof SirenBlock;
    }
}
