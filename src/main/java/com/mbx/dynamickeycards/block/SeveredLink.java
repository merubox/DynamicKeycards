package com.mbx.dynamickeycards.block;

import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * The link a copied device is left with: bound, but to nothing that exists.
 *
 * <p>A copy must not keep driving the original's reader, but simply clearing its binding would
 * turn it into a different device - an advanced sensor that checks cards would become a plain
 * motion sensor and open the door for anyone who walks past. So the binding stays in place and
 * only its target goes: the config screen keeps showing what it showed, and everything that looks
 * the target up finds nothing, exactly as it does for a reader that has been destroyed. Binding
 * the device again, or breaking and placing it, is what ends this state.
 *
 * <p>The nil id is never minted for a real device ({@link UUID#randomUUID} cannot return it).
 */
public final class SeveredLink {

    public static final UUID ID = Util.NIL_UUID;

    private SeveredLink() {
    }

    public static boolean is(@Nullable UUID boundId) {
        return ID.equals(boundId);
    }

    /** What a copy keeps of {@code boundId}: nothing if it was never bound, this otherwise. */
    @Nullable
    static UUID sever(@Nullable UUID boundId) {
        return boundId == null ? null : ID;
    }

    /**
     * The same, for a binding still in NBT on its way onto an item. An item never carries the
     * original's id (see {@link DeviceRegistry#stripIdentity}), so placing one is not recognised as
     * a copy later on - the link has to go here.
     */
    static void severTag(CompoundTag tag, String key) {
        if (tag.hasUUID(key)) {
            tag.putUUID(key, ID);
        }
    }
}
