package com.mbx.dynamickeycards.block;

import com.mbx.dynamickeycards.item.EstateKeycardItem;
import com.mbx.dynamickeycards.item.GoldenKeycardItem;
import com.mbx.dynamickeycards.item.KeycardItem;
import com.mbx.dynamickeycards.item.OwnerBoundCard;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Which cards a {@code CardReaderBlockEntity} lets through, and which other readers it shares that
 * answer with - the allow list, the block list, the linked-reader ids, their save format, and the
 * accept rule itself. Factored out of the block entity, which had grown seven unrelated concerns
 * (ownership, register mode, signal length, frequency, device id, wireless publishing, and this)
 * in one class.
 *
 * <p>Owned by (not extended from) the block entity, the same arrangement {@link LinkDeviceState}
 * uses and for the same reason - and, like that class, it deliberately does not call the owner's
 * {@code syncToClient()}: every mutating method here leaves that to the caller, since only the
 * block entity knows its own sync mechanics. Each of the block entity's methods still syncs
 * exactly when it always did.
 */
final class CardAccessState {

    private static final String LINKED_READER_IDS_KEY = "LinkedReaderIds";

    /** The reader whose access this is - needed to walk out to its linked group, see {@link #linkedGroup}. */
    private final CardReaderBlockEntity reader;
    private final Set<UUID> registeredCards = new HashSet<>();
    /** Keys of removed cards - see {@link KeycardItem#opens} for how the two lists combine. */
    private final Set<UUID> blockedCards = new HashSet<>();
    /**
     * Other readers this one shares registered/blocked cards with (see {@link #accepts}) - each entry added on both ends when one reader is
     * placed while linked to the other (see {@code LinkedReaderBlockItem}/
     * {@code CardReaderBlock#setPlacedBy}). Everything else about a reader - owner, mode/frequency,
     * pulse - stays independent; this only affects which cards a tap there accepts. Identifies each
     * linked reader by its device id rather than a raw {@link BlockPos} - see {@link DeviceIndex}'s
     * own doc for why.
     *
     * <p>A set, not a single link: the whole connected group - however many readers, in whatever
     * shape (chain, star, even a loop) - shares one combined accept list, so {@link #accepts} walks
     * the full reachable set (see {@link #linkedGroup}), not just this field's own direct entries.
     */
    private final Set<UUID> linkedReaderIds = new HashSet<>();
    /**
     * Legacy {@link BlockPos}-based links read from a pre-0.1.8 save, held here only until
     * {@link #resolveLegacyLinks} can resolve each one to the linked reader's own device id (which
     * requires the level, not available yet during {@link #load}).
     */
    private List<BlockPos> legacyLinkedReaderPositions = List.of();

    CardAccessState(CardReaderBlockEntity reader) {
        this.reader = reader;
    }

    // ---- Registrations ----

    int registeredCount() {
        return registeredCards.size();
    }

    void registerCard(UUID cardId) {
        registeredCards.add(cardId);
    }

    /**
     * Drops this reader's group membership while leaving its own two card lists alone - what a
     * copy needs. A copy inherits a full working card list of its own, so it still opens for the
     * same cards; what it must not inherit is <em>membership</em>, because a group shares writes:
     * registering a card on the copy would register it across the original's whole group, and
     * resetting the copy would wipe the original's ({@link #clearCardsInGroup}). Joining a group
     * is otherwise always a deliberate act with the group's own consent.
     */
    void clearLinks() {
        linkedReaderIds.clear();
    }

    /**
     * {@link #clearLinks} for a reader being copied onto an item. Left in, the clone would know the
     * original's group while nothing in that group knew the clone: its cards would open nothing
     * else, yet resetting it would still wipe everyone's.
     */
    static void stripLinks(CompoundTag tag) {
        tag.remove(LINKED_READER_IDS_KEY);
    }

    /** Both lists at once - what a full reset clears. */
    void clear() {
        registeredCards.clear();
        blockedCards.clear();
    }

    // ---- Blocks ----

    /** Takes a card off the allow list and records the removal. */
    void revokeCard(UUID ownKey) {
        registeredCards.remove(ownKey);
        blockedCards.add(ownKey);
    }

    /** @return whether anything actually changed, so the caller knows whether to sync. */
    boolean unblockCard(UUID ownKey) {
        return blockedCards.remove(ownKey);
    }

    // ---- Linked readers ----

    /** A copy, for anything outside this reader - see {@link #linkedIds} for {@link #linkedGroup}'s own view. */
    Set<UUID> linkedReaders() {
        return Set.copyOf(linkedReaderIds);
    }

    /**
     * The live set, for {@link #linkedGroup} only - it reaches into every linked reader's own state
     * in turn and would otherwise copy once per node.
     * Iterate, don't mutate.
     */
    Set<UUID> linkedIds() {
        return linkedReaderIds;
    }

    /** @return whether anything actually changed, so the caller knows whether to sync. */
    boolean addLinkedReader(UUID id) {
        return linkedReaderIds.add(id);
    }

    /** @return whether anything actually changed, so the caller knows whether to sync. */
    boolean removeLinkedReader(UUID id) {
        return linkedReaderIds.remove(id);
    }

    /**
     * Best-effort migration for a pre-0.1.8 save's {@link BlockPos}-based links (see
     * {@link #legacyLinkedReaderPositions}): resolves each stored position to the reader actually
     * there right now and adopts its device id. Only works for a target whose chunk happens to be
     * loaded at this exact moment - one whose chunk is still unloaded is simply dropped rather than
     * force-loaded (out of scope for this pass, see {@code ROADMAP.md}), so a link to a very
     * distant reader may need to be re-established by hand after upgrading. Runs once -
     * {@link #legacyLinkedReaderPositions} is cleared after, regardless of how many resolved, so a
     * reload doesn't keep re-attempting positions that were already given up on.
     *
     * @return whether anything actually changed, so the caller knows whether to sync.
     */
    boolean resolveLegacyLinks(Level level) {
        if (legacyLinkedReaderPositions.isEmpty()) {
            return false;
        }
        boolean changed = false;
        for (BlockPos pos : legacyLinkedReaderPositions) {
            if (level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)
                    && level.getBlockEntity(pos) instanceof CardReaderBlockEntity linked) {
                linkedReaderIds.add(linked.getDeviceId());
                changed = true;
            }
        }
        legacyLinkedReaderPositions = List.of();
        return changed;
    }

    // ---- The linked group ----

    /**
     * This reader plus every reader reachable by following {@link #linkedReaderIds} from here - a
     * breadth-first walk of the whole connected group, however many readers are in it or whatever
     * shape they're linked in (chain, star, even a loop; a loop is exactly as safe as any other
     * shape since {@code visited} stops it from being walked twice). Two readers linked only
     * through a third one still end up sharing one accept list this way, which a single
     * direct-neighbor check wouldn't give them.
     *
     * <p>Resolving an id to a position (via {@link DeviceIndex}) and then reading its actual data
     * still needs {@code Level#getBlockEntity}, which force-loads whatever chunk that position is
     * in if it isn't already loaded (confirmed against vanilla's own {@code LevelReader}) - the id
     * migration fixes staleness and Create-move safety, not this cost, see
     * {@code CardReaderBlockEntity}'s class doc. Callers on a hot path (see {@link #accepts} /
     * {@link #acceptsAny}) should call this once and reuse the result rather than once per
     * item/check.
     */
    private Set<CardReaderBlockEntity> linkedGroup() {
        Set<CardReaderBlockEntity> visited = new HashSet<>();
        visited.add(reader);
        Level level = reader.getLevel();
        if (!(level instanceof ServerLevel serverLevel)) {
            return visited;
        }
        DeviceIndex index = DeviceIndex.get(serverLevel);
        Deque<CardReaderBlockEntity> frontier = new ArrayDeque<>(visited);
        while (!frontier.isEmpty()) {
            CardReaderBlockEntity current = frontier.poll();
            for (UUID id : current.cardAccess().linkedIds()) {
                BlockPos pos = index.getPosition(id);
                if (pos != null && level.getBlockEntity(pos) instanceof CardReaderBlockEntity linked && visited.add(linked)) {
                    frontier.add(linked);
                }
            }
        }
        return visited;
    }

    boolean groupContains(CardReaderBlockEntity other) {
        return linkedGroup().contains(other);
    }

    /** How many registrations and removals a group goes by. Keys, not cards: that is all a reader knows. */
    record Tally(int registered, int removed) {

        boolean isEmpty() {
            return registered == 0 && removed == 0;
        }
    }

    /** Each key once, however many readers have it; one both registered and removed counts as removed, as it does at the door. */
    Tally groupTally() {
        Set<UUID> registered = new HashSet<>();
        Set<UUID> removed = new HashSet<>();
        for (CardReaderBlockEntity linked : linkedGroup()) {
            registered.addAll(linked.cardAccess().registeredCards);
            removed.addAll(linked.cardAccess().blockedCards);
        }
        registered.removeAll(removed);
        return new Tally(registered.size(), removed.size());
    }

    /**
     * Shuts one card out of the whole linked group: off every allow list, onto every block list.
     * The removal is written on every reader, not just the tapped one, so it survives that reader
     * being broken or unlinked - and written even when no other key would let the card in, so it
     * also holds against a reader that is linked in later with the card still registered.
     *
     * <p>The group mutators go through each reader's own block entity rather than straight to its
     * {@code CardAccessState}: only the block entity syncs the result to the client, and a reader
     * whose list changed without syncing would keep showing the old one. The read-only walks have
     * no such need and reach into the state directly.
     */
    void revokeInGroup(UUID ownKey) {
        for (CardReaderBlockEntity linked : linkedGroup()) {
            linked.revokeCard(ownKey);
        }
    }

    /**
     * Lets one card in, the counterpart of {@link #revokeInGroup}: lifts its removal across the
     * group, and registers its own key here if that alone doesn't open the reader. A card without
     * a key yet (a blank crew manager) gets one.
     *
     * @param limit how many registrations this reader may hold
     * @return false, with nothing changed, if a new registration is needed and there is no room -
     *         checked before anything is lifted
     */
    boolean admitInGroup(ItemStack stack, int limit) {
        Set<CardReaderBlockEntity> group = linkedGroup();
        UUID ownKey = KeycardItem.ownKey(stack);
        boolean opensOnceLifted = KeycardItem.opens(stack,
                key -> !key.equals(ownKey) && isBlockedIn(key, group), key -> isRegisteredIn(key, group));
        if (!opensOnceLifted && registeredCount() >= limit) {
            return false;
        }
        if (ownKey == null) {
            KeycardItem.rekey(stack);
            reader.registerCard(KeycardItem.ownKey(stack));
            return true;
        }
        for (CardReaderBlockEntity linked : group) {
            linked.unblockCard(ownKey);
        }
        if (!opensOnceLifted) {
            reader.registerCard(ownKey);
        }
        return true;
    }

    /**
     * Same as {@link #revokeInGroup}, for {@link #clear} - and for the same reason. A
     * group shares one combined accept list, so wiping only this reader's own two lists leaves
     * every card registered on a linked reader still passing here: the reset visibly doesn't take.
     * Wipes the whole group, exactly as revoking a single card already did.
     */
    void clearCardsInGroup() {
        for (CardReaderBlockEntity linked : linkedGroup()) {
            linked.clearCards();
        }
    }

    // ---- The accept rule ----

    /**
     * Whether tapping {@code stack} against this reader right now would be accepted - the same
     * rule {@code CardReaderBlock#useItemOn}'s tap path applies, minus the side effects. Register
     * mode isn't considered here - that's a physical-tap-only flow (arming/toggling registration),
     * not something an ambient sensor should ever trigger.
     */
    boolean accepts(ItemStack stack) {
        return accepts(stack, linkedGroup());
    }

    /**
     * Whether any non-empty stack in {@code inventory} would be accepted by this reader right
     * now - same rule as {@link #accepts}, but for {@code AdvancedSensorBlockEntity}'s per-tick
     * whole-inventory scan: {@link #linkedGroup} (a BFS that can force-load every linked reader's
     * chunk, see its own doc) is computed once for the whole inventory here, instead of once per
     * stack the way calling {@link #accepts} in a loop would.
     */
    boolean acceptsAny(Inventory inventory) {
        Set<CardReaderBlockEntity> group = linkedGroup();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty() && accepts(stack, group)) {
                return true;
            }
        }
        return false;
    }

    private boolean accepts(ItemStack stack, Set<CardReaderBlockEntity> group) {
        if (stack.getItem() instanceof GoldenKeycardItem) {
            return true;
        }
        if (stack.getItem() instanceof EstateKeycardItem) {
            return OwnerBoundCard.isMasterFor(stack, reader.getOwner(), reader.getLevel());
        }
        if (!(stack.getItem() instanceof KeycardItem)) {
            return false;
        }
        return KeycardItem.opens(stack, key -> isBlockedIn(key, group), key -> isRegisteredIn(key, group));
    }

    /** Whether any reader in {@code group} has {@code key} on its block list - see {@link #linkedGroup}. */
    private static boolean isBlockedIn(UUID key, Set<CardReaderBlockEntity> group) {
        for (CardReaderBlockEntity linked : group) {
            if (linked.cardAccess().blockedCards.contains(key)) {
                return true;
            }
        }
        return false;
    }

    /** Same as {@link #isBlockedIn}, for the allow list. */
    private static boolean isRegisteredIn(UUID key, Set<CardReaderBlockEntity> group) {
        for (CardReaderBlockEntity linked : group) {
            if (linked.cardAccess().registeredCards.contains(key)) {
                return true;
            }
        }
        return false;
    }

    // ---- Persistence ----

    /**
     * Key names are load-bearing beyond this class: {@code CardReaderMovingInteraction} reads
     * {@code Cards} and {@code Blocked} straight out of a contraption's captured NBT, with no
     * block entity to ask.
     */
    void save(CompoundTag tag) {
        ListTag cards = new ListTag();
        for (UUID id : registeredCards) {
            cards.add(NbtUtils.createUUID(id));
        }
        tag.put("Cards", cards);
        ListTag blocked = new ListTag();
        for (UUID id : blockedCards) {
            blocked.add(NbtUtils.createUUID(id));
        }
        tag.put("Blocked", blocked);
        ListTag linked = new ListTag();
        for (UUID id : linkedReaderIds) {
            linked.add(NbtUtils.createUUID(id));
        }
        tag.put(LINKED_READER_IDS_KEY, linked);
    }

    void load(CompoundTag tag) {
        registeredCards.clear();
        for (Tag card : tag.getList("Cards", Tag.TAG_INT_ARRAY)) {
            registeredCards.add(NbtUtils.loadUUID(card));
        }
        blockedCards.clear();
        for (Tag card : tag.getList("Blocked", Tag.TAG_INT_ARRAY)) {
            blockedCards.add(NbtUtils.loadUUID(card));
        }
        linkedReaderIds.clear();
        if (tag.contains(LINKED_READER_IDS_KEY)) {
            // 0.1.8+ save: already device ids, no resolution needed
            for (Tag entry : tag.getList(LINKED_READER_IDS_KEY, Tag.TAG_INT_ARRAY)) {
                linkedReaderIds.add(NbtUtils.loadUUID(entry));
            }
            return;
        }
        // pre-0.1.8 save: BlockPos-based, resolved to ids best-effort once the level is
        // available - see #resolveLegacyLinks
        List<BlockPos> legacy = new ArrayList<>();
        // pre-0.1.6 saves only ever had one entry, under the old singular key
        if (tag.contains("LinkedReader")) {
            NbtUtils.readBlockPos(tag, "LinkedReader").ifPresent(legacy::add);
        }
        for (Tag entry : tag.getList("LinkedReaders", Tag.TAG_INT_ARRAY)) {
            if (entry instanceof IntArrayTag intArray && intArray.getAsIntArray().length == 3) {
                int[] xyz = intArray.getAsIntArray();
                legacy.add(new BlockPos(xyz[0], xyz[1], xyz[2]));
            }
        }
        legacyLinkedReaderPositions = legacy;
    }
}
