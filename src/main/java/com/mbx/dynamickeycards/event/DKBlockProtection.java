package com.mbx.dynamickeycards.event;

import com.mbx.dynamickeycards.DKSounds;
import com.mbx.dynamickeycards.DynamicKeycards;
import com.mbx.dynamickeycards.block.DeviceProtection;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Enforces {@code /dynamickeycards protect} - see {@link DeviceProtection} for what counts as
 * protected and why the question is always resolved from the destroyed block inwards.
 *
 * <p>Three entry points - mining, explosions, and mobs that tear blocks out themselves (the
 * wither) - because a protected device that a creeper can still remove isn't protected.
 * Notably the base card reader already had obsidian's blast resistance while every peripheral that
 * makes it useful (sensors, receivers, sirens, and the coloured reader variants) sits at 0.5-2.0,
 * so blocking mining alone would have left the door's sensor as the soft spot.
 *
 * <p>The other ways around are closed elsewhere, since none of them fires an event to refuse:
 * <ul>
 *   <li><b>Pistons</b> - vanilla won't move a block that has a block entity, but it checks the
 *   push reaction <em>first</em>, so no device may declare {@code PushReaction.DESTROY}. The card
 *   reader used to, and a piston popped it straight off.</li>
 *   <li><b>Water</b> - every device is {@code forceSolidOn}, see {@code DKBlocks#deviceProps}.</li>
 *   <li><b>Losing the supporting block</b> - {@link DeviceProtection#onSupportLost}.</li>
 *   <li><b>Create drills</b> - the {@code create:non_breakable} tag.</li>
 *   <li><b>Create contraptions</b> - {@code CreateMovementCompat}'s movement check.</li>
 * </ul>
 */
@EventBusSubscriber(modid = DynamicKeycards.MOD_ID, bus = EventBusSubscriber.Bus.GAME)
public class DKBlockProtection {

    /**
     * How long an operator's warned-about break stays confirmable - the same three seconds every
     * wrench pickup in this mod gives its own confirming second click ({@code WrenchPickupState}),
     * and the same shape of gesture, so there is only one "destructive things ask twice" timing to
     * learn.
     */
    private static final int CONFIRM_WINDOW_TICKS = 60;

    /** One position per operator, replaced whenever they warn on a different one. */
    private record ArmedBreak(BlockPos pos, long armedAtGameTime) {
    }

    /**
     * Server-thread only ({@code BreakEvent} never fires anywhere else), so a plain map is enough.
     * Not persisted, for the same reason {@code WrenchPickupState} isn't: a confirmation left over
     * from before a restart should read as expired, not fire an hour later.
     */
    private static final Map<UUID, ArmedBreak> armedBreaks = new HashMap<>();

    /**
     * Mining, including a creative-mode instant break - this fires for both.
     *
     * <p>Operators are never locked out, only slowed down: they can lift the protection with a
     * command anyway, so refusing them outright would cost a round trip without preventing
     * anything. What is worth preventing is the accident - an operator who is also just playing,
     * swinging at the wrong block - so the first swing only warns and the second one within
     * {@link #CONFIRM_WINDOW_TICKS} goes through.
     */
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !DeviceProtection.isProtected(level, event.getPos())) {
            return;
        }
        Player player = event.getPlayer();
        event.setCanceled(true);
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(
                    Component.translatable("dynamickeycards.protect.denied").withStyle(ChatFormatting.RED), true);
            DKSounds.deny(level, event.getPos());
            return;
        }
        if (isConfirming(player, level, event.getPos())) {
            armedBreaks.remove(player.getUUID());
            event.setCanceled(false);
            return;
        }
        armedBreaks.put(player.getUUID(), new ArmedBreak(event.getPos().immutable(), level.getGameTime()));
        player.displayClientMessage(
                Component.translatable("dynamickeycards.protect.confirm").withStyle(ChatFormatting.YELLOW), true);
        DKSounds.arm(level, event.getPos());
    }

    /** Whether this break is the confirming second one: same operator, same block, still in time. */
    private static boolean isConfirming(Player player, ServerLevel level, BlockPos pos) {
        ArmedBreak armed = armedBreaks.get(player.getUUID());
        return armed != null && armed.pos().equals(pos)
                && level.getGameTime() - armed.armedAtGameTime() < CONFIRM_WINDOW_TICKS;
    }

    /**
     * Drops protected positions out of the blast list rather than raising the blocks' resistance:
     * resistance is a property of a block state, which every reader of a given colour shares, while
     * protection is per-device - and this way both entry points ask {@link DeviceProtection} the
     * exact same question.
     */
    @SubscribeEvent
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (event.getLevel() instanceof ServerLevel level) {
            event.getAffectedBlocks().removeIf(pos -> DeviceProtection.isProtected(level, pos));
        }
    }

    /**
     * A wither pulling apart whatever is around it. Separate from its explosions: it removes these
     * blocks one by one through {@code Level#destroyBlock}, which only announces itself here.
     */
    @SubscribeEvent
    public static void onMobDestroyBlock(LivingDestroyBlockEvent event) {
        if (event.getEntity().level() instanceof ServerLevel level
                && DeviceProtection.isProtected(level, event.getPos())) {
            event.setCanceled(true);
        }
    }
}
