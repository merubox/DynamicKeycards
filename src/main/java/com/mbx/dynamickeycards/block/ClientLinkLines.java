package com.mbx.dynamickeycards.block;

import com.mbx.dynamickeycards.network.LinkLinesPayload;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Client-side-only: what the server last sent a linker's holder to see, for {@code LinkLineRenderer}
 * to draw. Kept apart from the renderer for the reason {@link ClientDeviceCache} is - the packet
 * handler that writes it is registered on a dedicated server too. Client thread only.
 */
public final class ClientLinkLines {

    private static LinkLinesPayload shown = LinkLinesPayload.NOTHING;
    /** The level it was sent for. Told apart here, as it means nothing in the next one and may arrive before that one's first tick. */
    @Nullable
    private static Level shownLevel;

    private ClientLinkLines() {
    }

    public static void set(LinkLinesPayload payload, Level level) {
        shown = payload;
        shownLevel = level;
    }

    public static void clear() {
        shown = LinkLinesPayload.NOTHING;
        shownLevel = null;
    }

    public static LinkLinesPayload in(@Nullable Level level) {
        return level == shownLevel ? shown : LinkLinesPayload.NOTHING;
    }
}
