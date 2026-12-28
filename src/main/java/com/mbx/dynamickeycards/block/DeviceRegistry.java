package com.mbx.dynamickeycards.block;

import com.mbx.dynamickeycards.registry.DKComponents;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The bookkeeping every addressable device shares: persisting its {@link UUID}, putting it into
 * {@link DeviceIndex} (server) or {@link ClientDeviceCache} (client) as chunks load, and sorting
 * out the case where two devices turn up holding the same id.
 *
 * <p>Each device keeps its own {@code deviceId} field - this is the flow around it, not the
 * value itself, since a device's id is read all over its own class.
 */
final class DeviceRegistry {

    private static final String TAG_KEY = "DeviceId";

    private DeviceRegistry() {
    }

    /** Writes the device id, in the one place its NBT key is spelled out. */
    static void save(CompoundTag tag, UUID deviceId) {
        tag.putUUID(TAG_KEY, deviceId);
    }

    static boolean hasIdentity(CompoundTag tag) {
        return tag.hasUUID(TAG_KEY);
    }

    /** Reads the device id back, minting a fresh one if this device has never had one saved. */
    static UUID load(CompoundTag tag) {
        return tag.hasUUID(TAG_KEY) ? tag.getUUID(TAG_KEY) : UUID.randomUUID();
    }

    /**
     * Drops the device id out of NBT on its way onto an <em>item</em> - for every device, from
     * {@code removeComponentsFromTag}. Copying a device's settings onto an item is fine and often
     * the point (creative ctrl+middle-click, a shulker-style drop); copying its <em>identity</em>
     * never is, because placing that item then puts a second live device into the world claiming
     * an id the first one still holds.
     *
     * <p>{@link #registerResolvingDuplicate} does sort that collision out afterwards, but not
     * minting it in the first place is better wherever we get the chance, and an item is exactly
     * that chance: a device that has never been placed has no identity worth preserving, so it can
     * simply mint one when it lands.
     *
     * <p>Wrench pickup never needed this - it puts a plain {@code new ItemStack(block)} in the
     * player's hand and drops all block entity state on purpose (see {@code WrenchPickupBlock}).
     */
    static void stripIdentity(CompoundTag tag) {
        tag.remove(TAG_KEY);
    }

    /**
     * Drops the "bind to this when placed" components off an item being cloned from a placed
     * device - for every device that can be placed from a bound item, from
     * {@code collectImplicitComponents}.
     *
     * <p>Vanilla keeps whatever components the placing item had on the block entity and hands them
     * back on every clone. For these that would mean a clone of a linked device arrives set to
     * link to the same target all over again, and really does so when placed - without that
     * target's owner having armed register mode for it. They have done their job once the device
     * is placed; the link itself lives in the device's own data from then on.
     *
     * <p>Done on the way out rather than when the device is placed, so it also covers devices
     * already standing in a world with these saved on them.
     */
    static void stripBindingComponents(DataComponentMap.Builder components) {
        components.set(DKComponents.LINKED_READER.get(), null);
        components.set(DKComponents.BOUND_READER.get(), null);
        components.set(DKComponents.BOUND_SENSOR.get(), null);
        components.set(DKComponents.BOUND_SOURCE.get(), null);
        components.set(DKComponents.BOUND_SOURCE_IS_READER.get(), null);
    }

    /**
     * Chunk-load registration, for {@code onLoad}. Registers into whichever side's lookup applies.
     *
     * @return the server-side index, so a caller with more registering to do can reuse it, or
     *         {@code null} on the client (or before a level is attached at all)
     */
    @Nullable
    static DeviceIndex registerOnLoad(BlockEntity be, UUID deviceId) {
        Level level = be.getLevel();
        if (level instanceof ServerLevel serverLevel) {
            DeviceIndex index = DeviceIndex.get(serverLevel);
            index.register(deviceId, be.getBlockPos());
            return index;
        }
        if (level != null && level.isClientSide) {
            ClientDeviceCache.register(deviceId, be.getBlockPos());
        }
        return null;
    }

    /**
     * What {@link #registerResolvingDuplicate} found.
     *
     * @param id     the id to keep - a fresh one for a copy
     * @param isCopy whether the id this device was loaded with still belongs to a live original
     */
    record Registration(UUID id, boolean isCopy) {
    }

    /**
     * Registration for {@code loadAdditional}, sorting out a duplicate id along the way. NBT can be
     * pasted onto an already-placed block - {@code /clone}, a structure, a contraption coming to
     * rest - which can leave two live devices claiming the same id.
     *
     * <p>The device being loaded here is the copy: the id it carries belongs to something that
     * still exists somewhere else (that is precisely what {@link DeviceIndex#isDuplicate} confirms).
     * So it takes a fresh id, and its caller drops whatever links it was loaded with. One rule for
     * every kind of copy: settings and registered cards come along, links do not. A link is a
     * relationship somebody set up on purpose with the far end's consent, and pasting a block next
     * to someone's reader is not that.
     *
     * <p>Nothing about the original is touched, and no global redirect is recorded. An earlier
     * design declared the original's id superseded by the copy's fresh one, which dragged every
     * <em>pre-existing</em> reference along with it - a sensor installed months earlier would start
     * driving the copy, and the original could never be addressed again.
     *
     * @param onCopy device-specific state to reset when the id changed - a cached signal value
     *               keyed to the old identity, typically. {@code null} for devices with nothing
     *               to reset.
     */
    static Registration registerResolvingDuplicate(BlockEntity be, ServerLevel level, DeviceIndex index,
                                                   UUID deviceId, @Nullable Runnable onCopy) {
        boolean isCopy = index.isDuplicate(level, deviceId, be.getBlockPos());
        UUID id = isCopy ? UUID.randomUUID() : deviceId;
        if (isCopy) {
            if (onCopy != null) {
                onCopy.run();
            }
            be.setChanged();
        }
        index.register(id, be.getBlockPos());
        return new Registration(id, isCopy);
    }
}
