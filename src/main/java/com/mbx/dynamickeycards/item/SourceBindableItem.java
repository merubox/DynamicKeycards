package com.mbx.dynamickeycards.item;

import com.mbx.dynamickeycards.block.SignalSource;
import com.mbx.dynamickeycards.registry.DKComponents;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * A block item that can be tuned to a {@code block.SignalSource} before it's placed - the
 * receiver and the siren. Both store the id in the same {@code DKComponents.BOUND_SOURCE}
 * component and are carried into the placed block entity by their own {@code setPlacedBy}; this
 * interface exists only so {@code SignalSource#tryBindReceiverItem} can hand a source id to
 * either one without naming both.
 */
public interface SourceBindableItem {

    /**
     * Records {@code source} on {@code stack}. Takes the source itself rather than its id because
     * the two items want different amounts of it: a receiver only ever needs the id, while a siren
     * also notes whether it is a card reader - see {@code DKComponents.BOUND_SOURCE_IS_READER}.
     */
    void bindTo(ItemStack stack, SignalSource source);

    /**
     * What {@code stack} is currently tuned to, or {@code null}. Static rather than an instance
     * method because most callers are asking about an arbitrary held stack that may not be one of
     * these items at all - it answers {@code null} for those instead of making every caller
     * type-check first.
     */
    @Nullable
    static UUID boundSource(ItemStack stack) {
        return stack.getItem() instanceof SourceBindableItem ? stack.get(DKComponents.BOUND_SOURCE.get()) : null;
    }

    /**
     * Whether {@link #boundSource} is a card reader, or {@code null} if the binding was made
     * before that was recorded - an item tuned in an older version, still sitting in someone's
     * inventory. Null is not false: filing such a binding as "not a reader" would be a guess, and
     * a wrong one half the time.
     */
    @Nullable
    static Boolean boundSourceIsReader(ItemStack stack) {
        return stack.get(DKComponents.BOUND_SOURCE_IS_READER.get());
    }
}
