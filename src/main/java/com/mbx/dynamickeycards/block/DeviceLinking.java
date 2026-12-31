package com.mbx.dynamickeycards.block;

import com.mbx.dynamickeycards.DKMessages;
import com.mbx.dynamickeycards.DKNetwork;
import com.mbx.dynamickeycards.DKSounds;
import com.mbx.dynamickeycards.item.LinkerFlash;
import com.mbx.dynamickeycards.item.LinkerItem;
import com.mbx.dynamickeycards.item.PickedDevice;
import com.mbx.dynamickeycards.registry.DKComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Linking and unlinking devices that are already placed, on behalf of {@link LinkerItem}.
 *
 * <p>Two clicked devices are linked whichever was clicked first: which one listens to the other
 * follows from what they are ({@link #canLead}), so there is no wrong way round to do it. Nothing
 * but the air, or the picked device itself, ever lets go of a pick that has not been used - a
 * second click that can't be a link is refused rather than taken to mean something else.
 *
 * <p>The rules are the ones tuning an unplaced item already follows, checked at both ends since
 * here both ends exist:
 * <ul>
 *   <li><b>The reader's side</b> - its register mode has to be armed, owner or not, as for everything
 *   else a reader gets connected to.</li>
 *   <li><b>The other device's side</b> - whatever it is linked to now has to be undone first, which
 *   takes maintenance access to the reader it belongs to, and an operator if that reader is
 *   protected (a device's protection comes through its link, so cutting one would lift it).</li>
 * </ul>
 *
 * <p>Unlike the checks made on every tick or every click elsewhere, these load the far end's chunk
 * when they need to. "Can't tell, so allow it" is the right default for opening a config screen;
 * here it would let a device be taken over by standing far enough away from its reader.
 */
public final class DeviceLinking {

    /** The same three seconds a wrench pickup gives its confirming second click ({@link WrenchPickupState}). */
    private static final int CONFIRM_WINDOW_TICKS = 60;

    /** One device per player, replaced whenever they are warned about a different one. */
    private record ArmedUnlink(UUID deviceId, long armedAtGameTime) {
    }

    /** Server-thread only and not persisted, as with {@code DKBlockProtection}'s armed breaks. */
    private static final Map<UUID, ArmedUnlink> armedUnlinks = new HashMap<>();

    private DeviceLinking() {
    }

    /** Whether the linker does anything with this at all. A plain sensor is not a link target - see {@link MotionSensorBlock#tryBindItemInteraction}. */
    public static boolean isLinkable(@Nullable BlockEntity device) {
        return device instanceof CardReaderBlockEntity || device instanceof TransmitterBlockEntity
                || device instanceof AdvancedSensorBlockEntity || device instanceof SirenBlockEntity
                || device instanceof ReceiverBlockEntity;
    }

    public static void use(ItemStack stack, Player player, Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        BlockEntity clicked = serverLevel.getBlockEntity(pos);
        if (player.isShiftKeyDown()) {
            unlink(stack, player, serverLevel, clicked);
            return;
        }
        armedUnlinks.remove(player.getUUID());
        PickedDevice picked = LinkerItem.picked(stack);
        if (picked == null) {
            pick(stack, player, serverLevel, clicked);
        } else if (idOf(clicked).equals(picked.deviceId())) {
            stack.remove(DKComponents.PICKED_DEVICE.get());
            stack.remove(DKComponents.LINKER_FLASH.get());
            say(player, "linker.released", ChatFormatting.WHITE);
            DKSounds.remove(level, pos);
        } else {
            linkWithPicked(stack, picked, player, serverLevel, clicked);
        }
    }

    // ---- Linking ----

    private static void pick(ItemStack stack, Player player, ServerLevel level, BlockEntity clicked) {
        BlockPos pos = clicked.getBlockPos();
        // said now rather than after the second click, which could only be refused for it
        boolean taken = clicked instanceof AdvancedSensorBlockEntity sensor
                ? isLive(level, sensor.getBoundReader()) : isLive(level, linkOf(clicked));
        if (taken) {
            deny(stack, player, level, pos, "link_device.already_bound");
            return;
        }
        if (clicked instanceof CardReaderBlockEntity reader && !reader.isRegisterMode()) {
            deny(stack, player, level, pos, "link_device.needs_register_mode");
            return;
        }
        stack.set(DKComponents.PICKED_DEVICE.get(), new PickedDevice(idOf(clicked)));
        stack.remove(DKComponents.LINKER_FLASH.get());
        // both right away, so the highlight on the picked device appears with the click - see
        // CardReaderBlock#syncBoundItemToClient
        player.containerMenu.broadcastChanges();
        DKNetwork.registerDevicePosition(player, idOf(clicked), pos);
        boolean invitesMore = clicked instanceof CardReaderBlockEntity || clicked instanceof TransmitterBlockEntity;
        say(player, invitesMore ? "linker.picked_source" : "linker.picked", ChatFormatting.WHITE);
        DKSounds.arm(level, pos);
    }

    private static void linkWithPicked(ItemStack stack, PickedDevice picked, Player player, ServerLevel level, BlockEntity clicked) {
        BlockPos pos = clicked.getBlockPos();
        BlockEntity first = resolve(level, picked.deviceId());
        if (first == null) {
            stack.remove(DKComponents.PICKED_DEVICE.get());
            deny(stack, player, level, pos, "linker.source_gone");
            return;
        }
        // the owner needed it to pick the reader, and may then go as far as the devices are. Anyone
        // else is only let in for as long as it lasts - which also makes a linker the owner lays
        // down worth nothing to whoever takes it
        if (first instanceof CardReaderBlockEntity reader && !reader.isOwner(player) && !reader.isRegisterMode()) {
            deny(stack, player, level, pos, "link_device.needs_register_mode");
            return;
        }
        boolean firstLeads = canLead(first, clicked);
        if (!firstLeads && !canLead(clicked, first)) {
            deny(stack, player, level, pos, "linker.incompatible");
            return;
        }
        BlockEntity source = firstLeads ? first : clicked;
        BlockEntity target = firstLeads ? clicked : first;
        String refusal = refusalToLink(level, source, target);
        if (refusal == null && clicked instanceof CardReaderBlockEntity reader && !reader.isRegisterMode()) {
            refusal = "link_device.needs_register_mode";
        }
        if (refusal != null) {
            deny(stack, player, level, pos, refusal);
            return;
        }
        // two readers that shared no cards until now each bring a list of their own, which the other
        // starts going by at once - worth saying, since cards may open or stop opening for it
        boolean joinsLists = source instanceof CardReaderBlockEntity reader
                && target instanceof CardReaderBlockEntity other && !reader.sharesGroupWith(other);
        connect(source, target);
        // a listener has the one link it can have, so there is nothing left to pick it for. The
        // pick isn't handed on to the source instead: the next device clicked would be linked to
        // it at once, when it may well have been meant for another
        if (!firstLeads) {
            stack.remove(DKComponents.PICKED_DEVICE.get());
        }
        stack.set(DKComponents.LINKER_FLASH.get(), LinkerFlash.of(true, level.getGameTime()));
        CardAccessState.Tally shared = joinsLists ? ((CardReaderBlockEntity) source).cardAccess().groupTally() : null;
        if (shared != null && !shared.isEmpty()) {
            DKMessages.actionBar(player, "dynamickeycards.linker.lists_joined", ChatFormatting.GREEN,
                    shared.registered(), shared.removed());
        } else {
            say(player, firstLeads ? "linker.linked_go_on" : "link_device.linked", ChatFormatting.GREEN);
        }
        DKSounds.confirm(level, pos);
    }

    /** Whether {@code target} is something that can listen to {@code source}. Readers and advanced sensors link among themselves, so either can lead. */
    private static boolean canLead(BlockEntity source, BlockEntity target) {
        if (target instanceof CardReaderBlockEntity) {
            return source instanceof CardReaderBlockEntity;
        }
        if (target instanceof AdvancedSensorBlockEntity) {
            return source instanceof CardReaderBlockEntity || source instanceof AdvancedSensorBlockEntity;
        }
        return source instanceof SignalSource && (target instanceof ReceiverBlockEntity || target instanceof SirenBlockEntity);
    }

    /** @return the message key for why these two, though of the right kinds, can't be linked as they are now */
    @Nullable
    private static String refusalToLink(ServerLevel level, BlockEntity source, BlockEntity target) {
        if (source instanceof CardReaderBlockEntity reader && target instanceof CardReaderBlockEntity other) {
            // sharing cards through a third reader is no reason to refuse: a second way round is
            // what keeps a group together when one of its readers goes
            boolean direct = reader.getLinkedReaders().contains(other.getDeviceId())
                    && other.getLinkedReaders().contains(reader.getDeviceId());
            return direct ? "linker.already_linked" : null;
        }
        if (source instanceof AdvancedSensorBlockEntity sensor) {
            // see SignalSource#tryBindReceiverItem: it would be a tap on what the reader guards
            if (isLive(level, sensor.getBoundReader())) {
                return "link_device.already_bound";
            }
            if (target instanceof AdvancedSensorBlockEntity) {
                if (isLive(level, sensor.getBoundSensor())) {
                    return "link_device.already_bound";
                }
            } else if (lostItsReader(level, sensor)) {
                return "link_device.source_severed";
            }
        }
        return isLive(level, linkOf(target)) ? "link_device.already_bound" : null;
    }

    private static void connect(BlockEntity source, BlockEntity target) {
        UUID sourceId = idOf(source);
        boolean toReader = source instanceof CardReaderBlockEntity;
        if (target instanceof CardReaderBlockEntity other && source instanceof CardReaderBlockEntity reader) {
            reader.addLinkedReader(other.getDeviceId());
            other.addLinkedReader(sourceId);
        } else if (target instanceof ReceiverBlockEntity receiver) {
            receiver.setBoundSource(sourceId);
        } else if (target instanceof SirenBlockEntity siren) {
            siren.bindSource(sourceId, toReader);
            if (!toReader) {
                // nothing else ever refuses anyone, so a siren left waiting for that would never sound
                siren.setTrigger(SirenTrigger.APPROVE);
            }
        } else if (target instanceof AdvancedSensorBlockEntity sensor) {
            if (toReader) {
                // a receiver could have been listening since before this sensor had anything to do
                // with the reader; under a new id it is left listening to nothing
                sensor.renewDeviceId();
                bindKeepingMode(sensor, sourceId);
            } else if (source instanceof AdvancedSensorBlockEntity other) {
                sensor.setBoundSensor(sourceId);
                other.setBoundSensor(sensor.getDeviceId());
            }
        }
    }

    /** A sensor that had a reader before keeps the output mode it was set to then - a fresh one gets the default. */
    private static void bindKeepingMode(AdvancedSensorBlockEntity sensor, UUID readerId) {
        BoundReaderMode mode = sensor.getBoundReader() != null ? sensor.getBoundReaderMode() : null;
        sensor.setBoundReader(readerId);
        if (mode != null) {
            sensor.setBoundReaderMode(mode);
        }
    }

    // ---- Unlinking ----

    /** Warns first and acts on the second click, like the sneak-click that picks a device up with a wrench. */
    private static void unlink(ItemStack stack, Player player, ServerLevel level, BlockEntity clicked) {
        BlockPos pos = clicked.getBlockPos();
        String refusal = refusalToUnlink(player, level, clicked);
        if (refusal != null) {
            armedUnlinks.remove(player.getUUID());
            deny(stack, player, level, pos, refusal);
            return;
        }
        ArmedUnlink armed = armedUnlinks.remove(player.getUUID());
        if (armed == null || !armed.deviceId().equals(idOf(clicked))
                || level.getGameTime() - armed.armedAtGameTime() >= CONFIRM_WINDOW_TICKS) {
            armedUnlinks.put(player.getUUID(), new ArmedUnlink(idOf(clicked), level.getGameTime()));
            deny(stack, player, level, pos, "linker.unlink_confirm");
            return;
        }
        if (clicked instanceof CardReaderBlockEntity reader) {
            unlinkReader(level, reader);
        } else {
            unlinkPeripheral(level, clicked);
        }
        stack.remove(DKComponents.LINKER_FLASH.get());
        say(player, "linker.unlinked", ChatFormatting.WHITE);
        DKSounds.remove(level, pos);
    }

    /** @return the message key for why not, or {@code null} if this player may unlink this device */
    @Nullable
    private static String refusalToUnlink(Player player, ServerLevel level, BlockEntity device) {
        if (device instanceof CardReaderBlockEntity reader) {
            if (reader.getLinkedReaders().isEmpty()) {
                return "linker.not_linked";
            }
            return canMaintain(player, reader) ? null : "link_device.maintenance_denied";
        }
        UUID linkedId = linkOf(device);
        if (linkedId == null || SeveredLink.is(linkedId)) {
            return "linker.not_linked";
        }
        if (isLive(level, linkedId)) {
            BlockEntity farEnd = resolve(level, linkedId);
            // known to exist but not where it was last seen: riding a contraption, so its owner
            // can't be asked right now
            if (farEnd == null || farEnd instanceof CardReaderBlockEntity reader && !canMaintain(player, reader)) {
                return "link_device.maintenance_denied";
            }
            if (!player.hasPermissions(2) && DeviceProtection.isProtected(level, device.getBlockPos())) {
                return "protect.denied";
            }
        }
        return null;
    }

    /**
     * Cuts every link this one reader has, and only those - the same as breaking it does. Readers
     * that were joined only through it end up in separate groups: links are wiring, and none is
     * drawn here that nobody made. Each side keeps the cards registered at its own readers, and
     * every removal made while they were together ({@link CardAccessState#revokeInGroup}).
     */
    private static void unlinkReader(ServerLevel level, CardReaderBlockEntity reader) {
        for (UUID id : reader.getLinkedReaders()) {
            reader.removeLinkedReader(id);
            if (resolve(level, id) instanceof CardReaderBlockEntity neighbour) {
                neighbour.removeLinkedReader(reader.getDeviceId());
            }
        }
    }

    private static void unlinkPeripheral(ServerLevel level, BlockEntity device) {
        if (device instanceof ReceiverBlockEntity receiver) {
            receiver.setBoundSource(null);
        } else if (device instanceof SirenBlockEntity siren) {
            // off a reader it waits as it was, like a copy does - see SeveredLink
            siren.bindSource(SeveredLink.sever(siren.getBoundReader()), true);
        } else if (device instanceof AdvancedSensorBlockEntity sensor) {
            unlinkSensor(level, sensor);
        }
    }

    /**
     * Off a reader it is left severed, not free: a sensor that had been checking cards must not turn
     * into one that opens for anybody just because its link was taken away. Two sensors linked to
     * each other never checked anything, so those simply go back to being on their own.
     */
    private static void unlinkSensor(ServerLevel level, AdvancedSensorBlockEntity sensor) {
        if (sensor.getBoundReader() != null) {
            bindKeepingMode(sensor, SeveredLink.ID);
            return;
        }
        UUID otherId = sensor.getBoundSensor();
        sensor.setBoundSensor(null);
        if (otherId != null && resolve(level, otherId) instanceof AdvancedSensorBlockEntity other
                && sensor.getDeviceId().equals(other.getBoundSensor())) {
            other.setBoundSensor(null);
        }
    }

    // ---- Shared ----

    /** Everything {@link #isLinkable} accepts has one. */
    private static UUID idOf(BlockEntity device) {
        return ((AddressableDevice) device).getDeviceId();
    }

    /** What {@code device} listens to or drives, if it's a kind that has such a thing. */
    @Nullable
    static UUID linkOf(BlockEntity device) {
        if (device instanceof AdvancedSensorBlockEntity sensor) {
            return sensor.getBoundReader() != null ? sensor.getBoundReader() : sensor.getBoundSensor();
        }
        if (device instanceof SirenBlockEntity siren) {
            return siren.boundDeviceId();
        }
        return device instanceof ReceiverBlockEntity receiver ? receiver.getBoundSource() : null;
    }

    /** Whether {@code id} still means a device that exists, as opposed to one destroyed or a {@link SeveredLink}. */
    static boolean isLive(ServerLevel level, @Nullable UUID id) {
        return id != null && !SeveredLink.is(id) && DeviceIndex.get(level).getPosition(id) != null;
    }

    /**
     * Whether {@code source} is a sensor still set up for a reader it no longer has. It detects
     * nothing, so whatever listened to it would look linked and never react - and be dropped anyway
     * once the sensor gets a reader again, see {@link #connect}.
     */
    static boolean lostItsReader(ServerLevel level, BlockEntity source) {
        return source instanceof AdvancedSensorBlockEntity sensor && sensor.getBoundReader() != null
                && !isLive(level, sensor.getBoundReader());
    }

    /** The device itself, loading its chunk if need be - see the class doc. */
    @Nullable
    static BlockEntity resolve(ServerLevel level, UUID id) {
        BlockPos pos = DeviceIndex.get(level).getPosition(id);
        BlockEntity found = pos == null ? null : level.getBlockEntity(pos);
        return found instanceof AddressableDevice device && device.getDeviceId().equals(id) ? found : null;
    }

    /** As with a wrench, but the hand is taken up by the linker, so a maintenance card counts from anywhere on the player. */
    static boolean canMaintain(Player player, CardReaderBlockEntity reader) {
        return MaintenanceAccess.hasAccess(player, ItemStack.EMPTY, reader.getOwner())
                || player.getInventory().contains(card -> MaintenanceAccess.isMaintenanceCard(card)
                        && MaintenanceAccess.hasAccess(player, card, reader.getOwner()));
    }

    private static void say(Player player, String key, ChatFormatting color) {
        DKMessages.actionBar(player, "dynamickeycards." + key, color);
    }

    private static void deny(ItemStack stack, Player player, ServerLevel level, BlockPos pos, String key) {
        stack.set(DKComponents.LINKER_FLASH.get(), LinkerFlash.of(false, level.getGameTime()));
        say(player, key, ChatFormatting.RED);
        DKSounds.deny(level, pos);
    }
}
