package com.mbx.dynamickeycards.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Whether a device may be destroyed at all - a third tier on top of the key tier (register mode,
 * card registration, reset) and the maintenance tier ({@link MaintenanceAccess}). Those two decide
 * who may <em>administer</em> a device; this one decides whether anyone without operator
 * permission may take a pickaxe to it, which no amount of card ownership has ever gated.
 *
 * <p>Armed per reader by {@code /dynamickeycards protect}, and read back here for the reader
 * itself plus whichever peripherals are currently linked to it.
 *
 * <p><b>Why this only ever reads from the reader.</b> A link is stored on the peripheral, pointing
 * at the reader ({@code AdvancedSensorBlockEntity#getBoundReader}, {@code ReceiverBlockEntity#getBoundSource},
 * {@code SirenBlockEntity#getBoundReader}) - a reader has no list of what is attached to it and
 * could not be given one cheaply, since nothing tells it when some peripheral elsewhere in the
 * world binds itself. So the question is always asked from the block being destroyed inwards
 * ("which reader governs this position, and is that reader protected?"), never from the reader
 * outwards, which is the same direction {@link MaintenanceAccess#hasReaderLinkedAccess} already
 * resolves in.
 *
 * <p>A peripheral linked to no reader (its bound source a transmitter, say) is not protected. One
 * whose reader merely isn't loaded is: the reader gets loaded to be asked, since a peripheral can be
 * any distance from it - see {@link MaintenanceAccess#resolveReader}.
 */
public final class DeviceProtection {

    private DeviceProtection() {
    }

    /**
     * Whether the block at {@code pos} is a device currently protected from destruction. False for
     * everything else in the world, and cheaply so - the position's block entity is looked up
     * first, and the overwhelming majority of positions (an explosion's blast list, say) have
     * none.
     */
    public static boolean isProtected(ServerLevel level, BlockPos pos) {
        CardReaderBlockEntity reader = governingReader(level, pos);
        return reader != null && reader.isBreakProtected();
    }

    /**
     * {@link #isProtected} for a tooltip, which asks several times a second for as long as somebody
     * looks: never loads a chunk, so a device whose reader isn't loaded reads as unprotected.
     */
    public static boolean isProtectedIfLoaded(ServerLevel level, BlockPos pos) {
        UUID readerId = linkedReaderId(level.getBlockEntity(pos));
        BlockPos readerPos = readerId == null ? null : DeviceIndex.get(level).getPosition(readerId);
        return (readerPos == null || level.isLoaded(readerPos)) && isProtected(level, pos);
    }

    /**
     * The {@code updateShape} answer for a device whose supporting block just went away: itself
     * while protected, so it stays put in mid-air, and {@code AIR} (the vanilla behaviour, which
     * pops it off as an item) otherwise.
     *
     * <p>Mining the wall a device hangs on is otherwise the one way around this whole feature, and
     * cheaper than mining the device: every device drops from a single neighbour update, protected
     * or not, since they all inherit vanilla's attached-block rule. Protecting the wall itself
     * would be area protection - a different feature - so the device simply stops needing the wall.
     */
    public static BlockState onSupportLost(BlockState state, LevelAccessor level, BlockPos pos) {
        if (level instanceof ServerLevel serverLevel) {
            return isProtected(serverLevel, pos) ? state : Blocks.AIR.defaultBlockState();
        }
        // The client can't resolve a link (DeviceIndex is server-side saved data) and isn't the
        // authority here anyway - the server's own answer arrives as a block update either way.
        // Leaving the block alone is the better of the two guesses: it costs an unprotected device
        // a frame or two of lingering, where AIR would pop a protected one off the wall on every
        // client every time someone mines next to it.
        return state;
    }

    /**
     * The reader whose protection setting covers {@code pos}: the reader itself when {@code pos}
     * holds one, otherwise whatever reader the peripheral there is linked to. {@code null} when
     * the position holds neither.
     */
    @Nullable
    static CardReaderBlockEntity governingReader(ServerLevel level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof CardReaderBlockEntity reader) {
            return reader;
        }
        UUID readerId = linkedReaderId(blockEntity);
        return readerId == null ? null : MaintenanceAccess.resolveReader(level, readerId);
    }

    /**
     * The id this peripheral is linked to, if it's a kind that can be linked to a reader at all.
     * A receiver's bound source is included even though it just as easily points at a transmitter
     * or a sensor - {@link MaintenanceAccess#resolveReader} sorts that out, exactly as it does for
     * the maintenance tier.
     */
    @Nullable
    private static UUID linkedReaderId(@Nullable BlockEntity blockEntity) {
        if (blockEntity instanceof AdvancedSensorBlockEntity sensor) {
            return sensor.getBoundReader();
        }
        if (blockEntity instanceof SirenBlockEntity siren) {
            return siren.getBoundReader();
        }
        if (blockEntity instanceof ReceiverBlockEntity receiver) {
            return receiver.getBoundSource();
        }
        return null;
    }
}
