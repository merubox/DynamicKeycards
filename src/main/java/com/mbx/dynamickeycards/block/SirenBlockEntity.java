package com.mbx.dynamickeycards.block;

import com.mbx.dynamickeycards.registry.DKBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A rotating warning light. Spins while either input is live - the physical redstone signal
 * reaching it from any side, or the cached value of a {@link SignalSource} it was bound to before
 * placement - and keeps spinning for {@link #getReleaseDelayTicks} more ticks after both drop, the
 * same "release delay" concept {@code ReceiverBlockEntity} already uses. Either input alone is
 * enough, the same either-one-triggers rule {@link TransmitterMode#MIXED} names.
 *
 * <p>Unlike a receiver, this one <em>polls</em> {@link DeviceIndex} on its own tick rather than
 * registering for the index's immediate push. That push exists so a receiver's redstone output
 * changes on the very tick its source does, which matters for wiring; a light that spins for
 * seconds at a time can't show one tick of latency, and staying out of the index keeps
 * {@code DeviceIndex} typed to receivers alone. Nothing ever binds <em>to</em> a siren and it
 * publishes nothing; it has a device id only so that a copy of one can be recognised as a copy
 * (see {@link DeviceRegistry#registerResolvingDuplicate}) and let go of the original's reader.
 */
public class SirenBlockEntity extends BlockEntity implements WrenchPickupTarget, AddressableDevice {

    /** One full turn is 8 animation frames. */
    public static final int FRAMES_PER_TURN = 8;
    /**
     * Fastest turn: 0.2s, and the default. Also the step, so every period is a multiple of this -
     * see {@link #setRotationPeriodTicks}. One frame is then 25ms, half a tick, which is why the
     * animation is clocked in half-ticks rather than ticks (see {@link #animationFrame}).
     */
    public static final int MIN_ROTATION_TICKS = 4;
    /**
     * Slowest turn: 3s. The picker's tick row tops out at 60, and a turn speed reads naturally in
     * ticks, so that ceiling is this one too - fifteen steps of {@link #MIN_ROTATION_TICKS}.
     */
    public static final int MAX_ROTATION_TICKS = 60;

    /**
     * Where a freshly placed siren sits. Frame 0 has the reflector on the model's {@code -X} side,
     * and a siren is placed facing the way the player is looking, which puts the reflector on
     * their left; three quarter turns swing it round to the far side, so the lamp faces whoever
     * just set it down. Even, so it rests on the axis-aligned shape rather than a diagonal.
     */
    private static final int REST_FRAME = 6;

    private UUID deviceId = UUID.randomUUID();
    /**
     * Set when the save held no id, i.e. a siren from before 0.2.0: the one minted in its place has
     * to be written back, or the next load would mint another and leave this one in the index.
     */
    private boolean mintedOnLoad;

    /**
     * The card reader this siren listens to, if that is what it was bound to. Kept apart from
     * {@link #boundSourceId} the way an advanced sensor keeps its reader and sensor bindings
     * apart, and for the same reason: only a reader has an accept and a refusal to choose
     * between, and the config screen has to know which it is without going and looking at the far
     * end - which it cannot do for a reader in an unloaded chunk. At most one of the two is set.
     */
    @Nullable
    private UUID boundReaderId;
    /** Anything else this siren listens to - a transmitter or an advanced sensor. */
    @Nullable
    private UUID boundSourceId;
    /**
     * A binding read out of a save written before the two fields above were split, when every
     * source went into one. Classified on the first tick the source resolves, then dropped - see
     * {@link #classifyLegacyBinding}. Mirrors {@code AdvancedSensorBlockEntity#resolveLegacyBinding}.
     */
    @Nullable
    private UUID legacyBoundSourceId;
    private SirenMode mode = SirenMode.MUTE;
    private SirenTrigger trigger = SirenTrigger.APPROVE;
    private int rotationPeriodTicks = MIN_ROTATION_TICKS;
    private int releaseDelayTicks;

    /** Whether the light is turning right now - mirrored into the block's LIT state and synced for the renderer. */
    private boolean spinning;
    /**
     * Game time the current spin began, so the animation always starts at frame 0 when the light
     * comes on instead of picking up wherever a free-running world clock happened to be. Synced,
     * because the renderer derives the frame from it - see {@link #animationFrame}.
     */
    private long spinStartGameTime = -1;
    /** Game time {@link #tick} last saw either input live - the release-delay window's start. */
    private long lastActiveGameTime = -1;
    /**
     * Where the sweep is, measured from wherever it last started. A stopped siren holds its last
     * position rather than snapping back to frame 0, and the next spin picks up from that same
     * position rather than jumping back to it - a beacon that coasted to a halt facing north
     * should still be facing north with its light out, and should start turning from north.
     *
     * <p>At {@link #MIN_ROTATION_TICKS} a frame lasts half a tick, and this is only ever sampled on
     * a whole tick, so the fastest setting can only ever stop on an even frame. That is where the
     * light genuinely is at that instant - a 20Hz sample of five turns a second sees four of the
     * eight poses - not a rounding error to correct.
     */
    private int frameOffset = REST_FRAME;
    private final WrenchPickupState wrenchPickup = new WrenchPickupState();

    public SirenBlockEntity(BlockPos pos, BlockState state) {
        super(DKBlockEntities.SIREN.get(), pos, state);
    }

    @Override
    public UUID getDeviceId() {
        return deviceId;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (DeviceRegistry.registerOnLoad(this, deviceId) != null && mintedOnLoad) {
            mintedOnLoad = false;
            this.setChanged();
        }
    }

    /** The card reader this siren listens to, or {@code null} - see {@link #boundReaderId}. */
    @Nullable
    public UUID getBoundReader() {
        return boundReaderId;
    }

    @Nullable
    public UUID getBoundSource() {
        return boundSourceId;
    }

    /**
     * Whatever this siren is listening to, whichever field holds it - including one still waiting
     * to be classified, which is the only thing that gets it looked at and therefore classified.
     */
    @Nullable
    UUID boundDeviceId() {
        if (boundReaderId != null) {
            return boundReaderId;
        }
        return boundSourceId != null ? boundSourceId : legacyBoundSourceId;
    }

    /**
     * Files a binding into the field it belongs in.
     *
     * @param isReader whether {@code sourceId} is a card reader, or {@code null} for a binding
     *                 made before that was recorded - held over until the source can be looked at
     *                 (see {@link #classifyLegacyBinding}) rather than guessed at now.
     */
    public void bindSource(@Nullable UUID sourceId, @Nullable Boolean isReader) {
        boundReaderId = Boolean.TRUE.equals(isReader) ? sourceId : null;
        boundSourceId = Boolean.FALSE.equals(isReader) ? sourceId : null;
        legacyBoundSourceId = isReader == null ? sourceId : null;
        syncToClient();
    }

    public SirenMode getMode() {
        return mode;
    }

    public void setMode(SirenMode mode) {
        this.mode = mode;
        this.syncToClient();
    }

    public SirenTrigger getTrigger() {
        return trigger;
    }

    public void setTrigger(SirenTrigger trigger) {
        this.trigger = trigger;
        this.syncToClient();
    }

    /** How long one full turn takes, in ticks - 4 (0.2s) to 240 (12s), always a multiple of 4. */
    public int getRotationPeriodTicks() {
        return rotationPeriodTicks;
    }

    public void setRotationPeriodTicks(int ticks) {
        this.rotationPeriodTicks = snapRotationPeriod(ticks);
        this.syncToClient();
    }

    /**
     * Snaps to whole 0.2s steps within range: the UI only offers those, but NBT from an older or
     * hand-edited save could hold anything, and a period that isn't a multiple of
     * {@link #MIN_ROTATION_TICKS} would give frames of uneven length.
     *
     * <p>Its own method because loading has to snap too, and going through the setter to do it
     * would have a save being read announce itself to every client watching.
     */
    private static int snapRotationPeriod(int ticks) {
        int clamped = Mth.clamp(ticks, MIN_ROTATION_TICKS, MAX_ROTATION_TICKS);
        return Math.round(clamped / (float) MIN_ROTATION_TICKS) * MIN_ROTATION_TICKS;
    }

    /** Restores the turn speed to its default (fastest) - half of what the reset button does. */
    public void resetRotationPeriodTicks() {
        setRotationPeriodTicks(MIN_ROTATION_TICKS);
    }

    /**
     * How long the light keeps turning after both inputs drop. {@code 0} = stops the instant they
     * do, the default - this only extends the tail, it never shortens a spin that its input is
     * still holding up.
     */
    public int getReleaseDelayTicks() {
        return releaseDelayTicks;
    }

    public void setReleaseDelayTicks(int ticks) {
        this.releaseDelayTicks = Math.max(0, ticks);
        this.syncToClient();
    }

    /** Restores the release delay to its default (0) - the other half of the reset button. */
    public void resetReleaseDelayTicks() {
        setReleaseDelayTicks(0);
    }

    public boolean isSpinning() {
        return spinning;
    }

    /**
     * Which of the {@value #FRAMES_PER_TURN} frames to draw right now. Derived from the world clock
     * rather than counted up per tick, so it costs nothing to keep and every client that can see
     * this block agrees on it without any of them being told. A stopped siren holds
     * {@link #frameOffset}, and a spinning one counts up from it.
     *
     * <p>Measured in half-ticks, not ticks: at the fastest speed a frame lasts 25ms and a tick is
     * 50ms, so a whole-tick clock would show every other frame and the sweep would look like it
     * jumped 90 degrees at a time. {@code partialTick} supplies the half. Every period is a
     * multiple of {@link #MIN_ROTATION_TICKS} (4 ticks = 8 half-ticks), so a frame is always a
     * whole number of half-ticks and none is ever shown longer than its neighbours.
     */
    public int animationFrame(long gameTime, float partialTick) {
        if (!spinning || spinStartGameTime < 0) {
            return frameOffset;
        }
        int halfTicksPerFrame = rotationPeriodTicks * 2 / FRAMES_PER_TURN;
        double elapsedHalfTicks = (gameTime - spinStartGameTime + partialTick) * 2.0;
        long framesTurned = (long) (elapsedHalfTicks / halfTicksPerFrame);
        // counted in whole frames on top of the offset rather than by backdating the start time:
        // a frame can be half a tick long, which a long start time cannot express
        return (int) Math.floorMod(framesTurned + frameOffset, FRAMES_PER_TURN);
    }

    /**
     * Turns this tick's two inputs into {@link #spinning}. Either the physical redstone reaching
     * this block or the bound source's cached value is enough; once both are gone, the light
     * keeps turning until the release delay lapses.
     *
     * @return whether {@link #spinning} changed this tick.
     */
    static boolean tick(Level level, BlockPos pos, SirenBlockEntity be) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        boolean live = level.getBestNeighborSignal(pos) > 0 || be.boundSourceLive(serverLevel);
        long now = level.getGameTime();
        boolean changed = be.updateSpin(live, now);
        if (be.spinning && be.mode.audible()) {
            // every tick, not only on a change - the tone is retriggered continuously, see SirenTone#play
            SirenTone.play(serverLevel, pos, be.mode, now - be.spinStartGameTime);
        }
        return changed;
    }

    /**
     * Whether the device this siren is bound to is signalling right now.
     *
     * <p>Read off that device rather than out of {@link DeviceIndex}: the index carries the raw
     * momentary value the wireless system runs on, which for a reader being driven by a bound
     * sensor is the <em>sensor's</em> detection - so a siren following it cut out the instant
     * someone stepped out of range, while the reader's own accept signal, and the door on it, ran
     * on. A siren mirrors what its source is doing, not what its source is broadcasting; see
     * {@link SignalSource#getMirroredSignalStrength}.
     *
     * <p>A source in an unloaded chunk reports nothing, rather than leaving whatever it last
     * published standing indefinitely.
     */
    private boolean boundSourceLive(ServerLevel level) {
        UUID sourceId = boundDeviceId();
        if (sourceId == null) {
            return false;
        }
        BlockPos sourcePos = DeviceIndex.get(level).getPosition(sourceId);
        if (sourcePos == null || !level.hasChunkAt(sourcePos)
                || !(level.getBlockEntity(sourcePos) instanceof SignalSource source)) {
            return false;
        }
        classifyLegacyBinding(source);
        return (trigger == SirenTrigger.DENY
                ? source.getRejectedSignalStrength()
                : source.getMirroredSignalStrength()) > 0;
    }

    /**
     * Files a pre-split binding into whichever of the two fields it belongs in, the first time the
     * source is actually there to look at. Only ever runs for a siren placed before the split; a
     * siren placed since is filed at placement, from what the item recorded while the source was
     * in hand.
     */
    private void classifyLegacyBinding(SignalSource source) {
        if (legacyBoundSourceId == null) {
            return;
        }
        bindSource(legacyBoundSourceId, source instanceof CardReaderBlockEntity);
    }

    /** @return whether {@link #spinning} changed, so {@link #tick} knows whether to update the block. */
    private boolean updateSpin(boolean live, long now) {
        if (live) {
            lastActiveGameTime = now;
            return setSpinning(true, now);
        }
        if (releaseDelayTicks > 0 && lastActiveGameTime >= 0
                && now - lastActiveGameTime < releaseDelayTicks) {
            return false;
        }
        return setSpinning(false, now);
    }

    /** @return whether the state actually changed, so the caller knows whether to update the block. */
    private boolean setSpinning(boolean value, long now) {
        if (value == spinning) {
            return false;
        }
        if (!value) {
            // freeze where the sweep actually got to, before spinning goes false
            frameOffset = animationFrame(now, 0f);
        }
        spinning = value;
        if (value) {
            // the offset is left alone, so the sweep resumes from the pose it stopped in
            spinStartGameTime = now;
        }
        syncToClient();
        return true;
    }

    @Override
    public boolean isWrenchPickupPending() {
        return wrenchPickup.isPending(level);
    }

    @Override
    public void armWrenchPickupPending() {
        wrenchPickup.arm(level);
    }

    @Override
    public void clearPendingActions() {
        wrenchPickup.clear();
    }

    private void syncToClient() {
        this.setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        DeviceRegistry.save(tag, deviceId);
        if (boundReaderId != null) {
            tag.putUUID("BoundReader", boundReaderId);
        }
        // a legacy id that hasn't been classified yet goes back out the way it came in, so it is
        // still there to classify next time rather than being dropped by an early save
        UUID unclassified = boundSourceId != null ? boundSourceId : legacyBoundSourceId;
        if (unclassified != null) {
            tag.putUUID("BoundSource", unclassified);
            tag.putBoolean("SourceClassified", boundSourceId != null);
        }
        tag.putString("Mode", mode.name());
        tag.putString("Trigger", trigger.name());
        tag.putInt("RotationPeriod", rotationPeriodTicks);
        tag.putInt("ReleaseDelay", releaseDelayTicks);
        tag.putBoolean("Spinning", spinning);
        tag.putLong("SpinStart", spinStartGameTime);
        tag.putInt("Frame", frameOffset);
    }

    /**
     * Keeps this device's id and links out of any item made from it - see
     * {@link DeviceRegistry#stripIdentity} and {@link SeveredLink}.
     */
    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        DeviceRegistry.stripIdentity(tag);
        SeveredLink.severTag(tag, "BoundReader");
        tag.remove("BoundSource");
        tag.remove("SourceClassified");
        tag.remove("Spinning");
        tag.remove("SpinStart");
    }

    /** Keeps a spent link target off items cloned from this - see {@link DeviceRegistry#stripBindingComponents}. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        DeviceRegistry.stripBindingComponents(components);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mintedOnLoad = !DeviceRegistry.hasIdentity(tag);
        deviceId = DeviceRegistry.load(tag);
        boundReaderId = tag.hasUUID("BoundReader") ? tag.getUUID("BoundReader") : null;
        UUID source = tag.hasUUID("BoundSource") ? tag.getUUID("BoundSource") : null;
        boolean classified = tag.getBoolean("SourceClassified");
        boundSourceId = classified ? source : null;
        legacyBoundSourceId = classified ? null : source;
        mode = SirenMode.byName(tag.getString("Mode"));
        trigger = SirenTrigger.byName(tag.getString("Trigger"));
        rotationPeriodTicks = snapRotationPeriod(
                tag.contains("RotationPeriod") ? tag.getInt("RotationPeriod") : MIN_ROTATION_TICKS);
        releaseDelayTicks = Math.max(0, tag.getInt("ReleaseDelay"));
        spinning = tag.getBoolean("Spinning");
        spinStartGameTime = tag.contains("SpinStart") ? tag.getLong("SpinStart") : -1;
        frameOffset = Math.floorMod(
                tag.contains("Frame") ? tag.getInt("Frame") : REST_FRAME, FRAMES_PER_TURN);
        // non-null only while NBT is being pasted onto an already-placed block, see
        // DeviceRegistry#registerResolvingDuplicate
        if (level instanceof ServerLevel serverLevel) {
            DeviceRegistry.Registration registration = DeviceRegistry.registerResolvingDuplicate(
                    this, serverLevel, DeviceIndex.get(serverLevel), deviceId, null);
            deviceId = registration.id();
            if (registration.isCopy()) {
                boundReaderId = SeveredLink.sever(boundReaderId);
                // any other source leaves nothing behind on the config screen to preserve
                boundSourceId = null;
                legacyBoundSourceId = null;
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return this.saveWithoutMetadata(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
