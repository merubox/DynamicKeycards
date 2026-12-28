package com.mbx.dynamickeycards.item;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How the last click went, shown on the linker's screen for a moment. It carries its own end, so
 * nothing has to come back and clear it.
 *
 * @param linked green if so, red if the click was refused or asked to be confirmed
 * @param until  the game time it goes out at
 */
public record LinkerFlash(boolean linked, long until) {

    /** As long as the card duplicator's lamps, which the screen follows in meaning as well. */
    private static final int LINKED_TICKS = 30;
    private static final int REFUSED_TICKS = 20;

    public static final StreamCodec<ByteBuf, LinkerFlash> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, LinkerFlash::linked,
            ByteBufCodecs.VAR_LONG, LinkerFlash::until,
            LinkerFlash::new);

    public static LinkerFlash of(boolean linked, long gameTime) {
        return new LinkerFlash(linked, gameTime + (linked ? LINKED_TICKS : REFUSED_TICKS));
    }

    /** Also false for one that would last too long - the game time isn't the same in every world an item is taken to. */
    public boolean isShowing(long gameTime) {
        long left = until - gameTime;
        return left > 0 && left <= (linked ? LINKED_TICKS : REFUSED_TICKS);
    }
}
