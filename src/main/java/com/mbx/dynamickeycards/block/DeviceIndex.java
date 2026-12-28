package com.mbx.dynamickeycards.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Level-wide address book: {@code deviceId -> (position, last-reported signal strength)}. Lets
 * every device that participates in this mod's own wireless system ({@link SignalSource}
 * implementors, and anything that binds to one, like a receiver or a linked reader) refer to each
 * other by a stable id instead of a raw {@link BlockPos} - a coordinate captured once can go
 * stale (the device moves, or something unrelated gets placed at the same spot later); an id
 * either still resolves to the real device or doesn't resolve at all.
 *
 * <p>The cached signal value exists specifically so a consumer's per-tick read (see
 * {@code ReceiverBlockEntity}) never has to touch the source's actual {@code BlockEntity} - only
 * a plain map lookup, regardless of whether the source's own chunk happens to be loaded right
 * now. A source only ever calls {@link #updateSignal} when its own value actually changes (see
 * each {@link SignalSource} implementor's own tick), so this stays cheap - no per-tick writes
 * from a source that hasn't changed.
 */
public class DeviceIndex extends SavedData {

    private static final String DATA_NAME = "dynamickeycards_device_index";

    private final Map<UUID, BlockPos> positions = new HashMap<>();
    private final Map<UUID, Integer> signals = new HashMap<>();
    /**
     * Not persisted - purely a runtime index, rebuilt as each {@code ReceiverBlockEntity}
     * re-registers itself (see {@link #registerReceiver}), same self-healing pattern as
     * {@link #positions} itself. Lets {@link #updateSignal} push a change straight to whichever
     * receivers are bound to that source the instant it happens, instead of every receiver having
     * to wait out its own next tick to poll {@link #getSignal} and notice.
     */
    private final Map<UUID, Set<ReceiverBlockEntity>> receiversBySource = new HashMap<>();

    public static DeviceIndex get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(DeviceIndex::new, DeviceIndex::load, null), DATA_NAME);
    }

    /** Called from a device's own {@code onLoad}/{@code setPlacedBy} - both placement and every reload re-register (self-healing). */
    public void register(UUID id, BlockPos pos) {
        BlockPos previous = positions.put(id, pos);
        if (!pos.equals(previous)) {
            setDirty();
        }
    }

    /** Called only when a device is actually destroyed (not moved) - see each caller's own {@code onRemove}. */
    public void unregister(UUID id) {
        boolean removedPos = positions.remove(id) != null;
        boolean removedSignal = signals.remove(id) != null;
        receiversBySource.remove(id);
        if (removedPos || removedSignal) {
            setDirty();
        }
    }

    /**
     * Records {@code id}'s current raw signal strength (0-15) - a no-op if unchanged, so callers
     * can freely call this every time their own value might have changed without worrying about
     * spamming saves. Silently ignored for an id that was never {@link #register}ed (nothing to
     * attach the value to yet). On an actual change, immediately pushes it to every receiver
     * currently bound to {@code id} (see {@link #registerReceiver}) - {@code level} is needed for
     * that push (a bound receiver reacts as if its own tick just ran).
     */
    public void updateSignal(UUID id, int value, ServerLevel level) {
        if (!positions.containsKey(id)) {
            return;
        }
        Integer previous = signals.put(id, value);
        if (previous != null && previous == value) {
            return;
        }
        setDirty();
        notifyReceivers(id, level);
    }

    @Nullable
    public BlockPos getPosition(UUID id) {
        return positions.get(id);
    }

    /** Every known device, for the rare question that isn't about one in particular - see {@link LinkLines}. */
    Map<UUID, BlockPos> copyPositions() {
        return Map.copyOf(positions);
    }

    /**
     * Whether {@code id} genuinely collides with a device that already exists somewhere else -
     * called from a device's own {@code loadAdditional} (only ever reached with a non-null
     * {@code level} when NBT is being pasted onto an already-placed block - see
     * {@link DeviceRegistry#registerResolvingDuplicate} for what happens next).
     *
     * <p>A record pointing elsewhere is not by itself proof of a duplicate: a Create contraption
     * leaves exactly this kind of stale entry behind when it carries a device off. So this looks at
     * what is standing there now, and only the same id counts. "Some device is there" is not
     * enough - two devices side by side on a contraption that moves by one block land on each
     * other's old positions, and would each be mistaken for a copy and lose their links.
     *
     * <p>Loads the recorded position's chunk if it isn't loaded. Guessing "not a duplicate" instead
     * would hand the original's id to a copy pasted far away from it, and with it every sensor and
     * receiver bound to the original. It costs one chunk load, once per pasted device, and only for
     * a device whose recorded position isn't its own.
     */
    public boolean isDuplicate(ServerLevel level, UUID id, BlockPos atPos) {
        BlockPos known = positions.get(id);
        return known != null && !known.equals(atPos)
                && level.getBlockEntity(known) instanceof AddressableDevice device
                && device.getDeviceId().equals(id);
    }

    /** 0 for an id that was never registered, was removed, or has never reported a value yet. */
    public int getSignal(UUID id) {
        return signals.getOrDefault(id, 0);
    }

    /**
     * Called from a receiver's own {@code onLoad}/{@code setBoundSource} - every reload and every
     * (re)bind re-registers (self-healing, same reasoning as {@link #register}).
     */
    public void registerReceiver(UUID sourceId, ReceiverBlockEntity receiver) {
        receiversBySource.computeIfAbsent(sourceId, k -> new HashSet<>()).add(receiver);
    }

    /** Called from a receiver's own {@code setBoundSource} (rebinding away from {@code sourceId}) or {@code setRemoved}. */
    public void unregisterReceiver(UUID sourceId, ReceiverBlockEntity receiver) {
        Set<ReceiverBlockEntity> receivers = receiversBySource.get(sourceId);
        if (receivers == null) {
            return;
        }
        receivers.remove(receiver);
        if (receivers.isEmpty()) {
            receiversBySource.remove(sourceId);
        }
    }

    /**
     * Skips (rather than force-loads) a receiver whose own chunk isn't currently loaded - it isn't
     * ticking right now regardless, and will simply read the already-updated {@link #signals} entry
     * itself the moment its chunk loads and its own tick resumes, same as it always has.
     */
    private void notifyReceivers(UUID sourceId, ServerLevel level) {
        Set<ReceiverBlockEntity> receivers = receiversBySource.get(sourceId);
        if (receivers == null || receivers.isEmpty()) {
            return;
        }
        for (ReceiverBlockEntity receiver : Set.copyOf(receivers)) {
            BlockPos pos = receiver.getBlockPos();
            if (level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
                receiver.onSourceSignalChanged(level);
            }
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        for (Map.Entry<UUID, BlockPos> entry : positions.entrySet()) {
            CompoundTag entryTag = new CompoundTag();
            entryTag.putUUID("Id", entry.getKey());
            entryTag.put("Pos", NbtUtils.writeBlockPos(entry.getValue()));
            Integer signal = signals.get(entry.getKey());
            if (signal != null && signal != 0) {
                entryTag.putInt("Signal", signal);
            }
            entries.add(entryTag);
        }
        tag.put("Devices", entries);
        return tag;
    }

    private static DeviceIndex load(CompoundTag tag, HolderLookup.Provider registries) {
        DeviceIndex index = new DeviceIndex();
        for (Tag entry : tag.getList("Devices", Tag.TAG_COMPOUND)) {
            if (!(entry instanceof CompoundTag entryTag) || !entryTag.hasUUID("Id")) {
                continue;
            }
            UUID id = entryTag.getUUID("Id");
            NbtUtils.readBlockPos(entryTag, "Pos").ifPresent(pos -> index.positions.put(id, pos));
            if (entryTag.contains("Signal")) {
                index.signals.put(id, entryTag.getInt("Signal"));
            }
        }
        return index;
    }
}
