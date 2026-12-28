package com.mbx.dynamickeycards.block;

import com.mbx.dynamickeycards.network.LinkLinesPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Which links to draw for somebody holding a linker: those near them, between devices they may
 * administer. Anything else would hand every passer-by the wiring of somebody else's building -
 * where its hidden sensors are, and which door each one opens.
 *
 * <p>Worked out here rather than from what the client has loaded because the client can't tell who
 * may administer what, and only knows a linked device's position once it has seen that device load.
 */
public final class LinkLines {

    /** As far as the bind-target highlight reaches. One end within it is enough to draw the line. */
    private static final double MAX_RANGE = 64.0;
    /** Far beyond any real building; only keeps a pathological one from flooding the packet. */
    private static final int MAX_LINES = 1024;

    private LinkLines() {
    }

    /** Never loads a chunk - a link whose far end isn't loaded is left out until it is. */
    public static LinkLinesPayload visibleTo(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        List<LinkLinesPayload.Line> lines = new ArrayList<>();
        List<BlockPos> lostLinks = new ArrayList<>();
        // looking the inventory through for a maintenance card once per reader, not once per link
        Map<CardReaderBlockEntity, Boolean> maintained = new HashMap<>();
        // a copy: reading a block entity can be what first loads it, which registers it
        for (Map.Entry<UUID, BlockPos> entry : DeviceIndex.get(level).copyPositions().entrySet()) {
            BlockEntity device = loaded(level, entry.getKey());
            if (device instanceof CardReaderBlockEntity reader) {
                for (UUID otherId : reader.getLinkedReaders()) {
                    // stored at both ends, drawn once
                    if (reader.getDeviceId().compareTo(otherId) < 0) {
                        add(lines, player, maintained, device, loaded(level, otherId));
                    }
                }
            } else if (device != null) {
                UUID linkedId = DeviceLinking.linkOf(device);
                boolean drawnFromOtherEnd = device instanceof AdvancedSensorBlockEntity sensor
                        && linkedId != null && linkedId.equals(sensor.getBoundSensor())
                        && sensor.getDeviceId().compareTo(linkedId) > 0;
                if (linkedId != null && !DeviceLinking.isLive(level, linkedId)) {
                    // set up for a link it no longer has. Nobody is kept from seeing it: whose it
                    // was went with the reader
                    if (isNear(player, device)) {
                        lostLinks.add(device.getBlockPos());
                    }
                } else if (linkedId != null && !drawnFromOtherEnd) {
                    add(lines, player, maintained, device, loaded(level, linkedId));
                }
            }
            if (lines.size() + lostLinks.size() >= MAX_LINES) {
                break;
            }
        }
        return new LinkLinesPayload(lines, lostLinks);
    }

    private static void add(List<LinkLinesPayload.Line> lines, ServerPlayer player, Map<CardReaderBlockEntity, Boolean> maintained,
                            BlockEntity device, @Nullable BlockEntity linked) {
        if (linked == null || !isNear(player, device) && !isNear(player, linked)) {
            return;
        }
        for (BlockEntity end : List.of(device, linked)) {
            // the reader itself, or the one a peripheral is linked to; a device without either has
            // nobody to keep it from
            CardReaderBlockEntity reader = DeviceProtection.governingReader(player.serverLevel(), end.getBlockPos());
            if (reader != null && !maintained.computeIfAbsent(reader, r -> DeviceLinking.canMaintain(player, r))) {
                return;
            }
        }
        lines.add(new LinkLinesPayload.Line(device.getBlockPos(), linked.getBlockPos()));
    }

    private static boolean isNear(ServerPlayer player, BlockEntity device) {
        return DeviceRange.isWithin(player, device.getBlockPos(), MAX_RANGE);
    }

    @Nullable
    private static BlockEntity loaded(ServerLevel level, UUID id) {
        BlockPos pos = DeviceIndex.get(level).getPosition(id);
        return pos != null && level.isLoaded(pos) ? DeviceLinking.resolve(level, id) : null;
    }
}
