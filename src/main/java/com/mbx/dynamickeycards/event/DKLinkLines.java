package com.mbx.dynamickeycards.event;

import com.mbx.dynamickeycards.DynamicKeycards;
import com.mbx.dynamickeycards.block.LinkLines;
import com.mbx.dynamickeycards.item.LinkerItem;
import com.mbx.dynamickeycards.network.LinkLinesPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps whoever holds a linker up to date on the links around them. Looked at again on a timer, as
 * lines come and go for many reasons - walking, a chunk loading, somebody else's linker, a device
 * being broken - but only sent when they differ from the last ones.
 */
@EventBusSubscriber(modid = DynamicKeycards.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class DKLinkLines {

    private static final int REFRESH_TICKS = 5;

    private record Sent(ResourceKey<Level> level, LinkLinesPayload payload) {
    }

    /**
     * Server-thread only. Keyed by the player object, not its id: dying or reconnecting makes a new
     * one, whose client has been sent nothing yet.
     */
    private static final Map<ServerPlayer, Sent> lastSent = new WeakHashMap<>();

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!LinkerItem.isHeldBy(player)) {
            lastSent.remove(player);
            return;
        }
        Sent last = lastSent.get(player);
        // at once on taking the linker in hand; the player's own ticks spread everyone else out
        if (last == null || player.tickCount % REFRESH_TICKS == 0) {
            Sent now = new Sent(player.level().dimension(), LinkLines.visibleTo(player));
            if (!now.equals(last)) {
                lastSent.put(player, now);
                PacketDistributor.sendToPlayer(player, now.payload());
            }
        }
    }
}
