package com.mbx.dynamickeycards.network;

import com.mbx.dynamickeycards.DynamicKeycards;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * Server-to-client: "device {@code id} is at {@code pos}" - a single write into
 * {@code ClientDeviceCache}, the client-only mirror {@code DKClientEvents}' bind-target highlight
 * reads.
 *
 * <p>That cache is normally populated by each device's own {@code onLoad}, which is enough for
 * anything the player has already been near. This packet covers the gap right after a bind: the
 * item is tuned to a target whose chunk this particular player may not have loaded yet, and
 * without an immediate write the highlight would silently miss the moment of binding - see
 * {@code DKNetwork#registerDevicePosition}.
 */
public record DevicePositionPayload(UUID id, BlockPos pos) implements CustomPacketPayload {

    public static final Type<DevicePositionPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(DynamicKeycards.MOD_ID, "device_position"));

    public static final StreamCodec<ByteBuf, DevicePositionPayload> STREAM_CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, DevicePositionPayload::id,
            BlockPos.STREAM_CODEC, DevicePositionPayload::pos,
            DevicePositionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
