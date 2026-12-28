package com.mbx.dynamickeycards.network;

import com.mbx.dynamickeycards.DynamicKeycards;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Server-to-client: every link the player holding a linker is to see drawn right now, and every
 * device that is missing the one it was set up for, replacing whatever they were sent before - see
 * {@code LinkLines} for which those are and why the server is the one to say.
 */
public record LinkLinesPayload(List<Line> lines, List<BlockPos> lostLinks) implements CustomPacketPayload {

    /** Two linked devices. Which of them listens to the other makes no difference to the line. */
    public record Line(BlockPos from, BlockPos to) {

        private static final StreamCodec<ByteBuf, Line> STREAM_CODEC = StreamCodec.composite(
                BlockPos.STREAM_CODEC, Line::from,
                BlockPos.STREAM_CODEC, Line::to,
                Line::new);
    }

    public static final LinkLinesPayload NOTHING = new LinkLinesPayload(List.of(), List.of());

    public static final Type<LinkLinesPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(DynamicKeycards.MOD_ID, "link_lines"));

    public static final StreamCodec<ByteBuf, LinkLinesPayload> STREAM_CODEC = StreamCodec.composite(
            Line.STREAM_CODEC.apply(ByteBufCodecs.list()), LinkLinesPayload::lines,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), LinkLinesPayload::lostLinks,
            LinkLinesPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
