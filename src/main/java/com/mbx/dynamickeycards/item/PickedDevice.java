package com.mbx.dynamickeycards.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.StreamCodec;

import java.util.UUID;

/**
 * The device a linker was last used on, waiting for the one it is to be linked with. Either end
 * of the link - see {@code DeviceLinking} for how the two are told apart.
 *
 * @param deviceId its stable device id
 */
public record PickedDevice(UUID deviceId) {

    public static final Codec<PickedDevice> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.fieldOf("device").forGetter(PickedDevice::deviceId)
    ).apply(instance, PickedDevice::new));

    public static final StreamCodec<ByteBuf, PickedDevice> STREAM_CODEC = UUIDUtil.STREAM_CODEC.map(PickedDevice::new, PickedDevice::deviceId);
}
