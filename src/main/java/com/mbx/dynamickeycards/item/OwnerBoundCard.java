package com.mbx.dynamickeycards.item;

import com.mbx.dynamickeycards.DKMessages;
import com.mbx.dynamickeycards.DKSounds;
import com.mbx.dynamickeycards.registry.DKComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * The two-click "bind to the activating player" flow shared by {@link EstateKeycardItem} and
 * {@link EstateMaintenanceCardItem} - identical in both (same components, same messages), just
 * applied to a different interaction tier (card registration/passage vs. wrench-tier
 * maintenance) once bound. Pulled out here rather than a common superclass since
 * {@code EstateKeycardItem} already extends {@link KeycardItem} (needed so the card reader's own
 * {@code instanceof KeycardItem} dispatch gate lets it through at all) - Java only allows one
 * parent, so a shared static helper is what actually avoids the duplication.
 *
 * <p><b>Void cards.</b> A bound card carries the number its player was at when it was bound; once
 * that player resets their cards the numbers no longer match and the card opens nothing (see
 * {@link EstateCardIssues}). The number is what decides. {@link DKComponents#VOID_CARD} only
 * repeats the answer on the stack, for the client to draw and the tooltip to explain.
 */
public final class OwnerBoundCard {

    /** Length of the confirmation window, in ticks. */
    private static final int CONFIRM_TICKS = 100;

    private OwnerBoundCard() {
    }

    /** The player this card is bound to, or {@code null} if it hasn't been activated yet. */
    @Nullable
    public static UUID boundOwner(ItemStack stack) {
        return stack.get(DKComponents.BOUND_OWNER.get());
    }

    /** Whether this is a card in force for the readers of {@code readerOwner} - what every check of an estate card comes down to. */
    public static boolean isMasterFor(ItemStack stack, @Nullable UUID readerOwner, @Nullable Level level) {
        return readerOwner != null && readerOwner.equals(boundOwner(stack)) && !isVoid(stack, level);
    }

    /** Whether the card was bound before its player last reset their cards. A client only knows what the server marked. */
    public static boolean isVoid(ItemStack stack, @Nullable Level level) {
        UUID owner = boundOwner(stack);
        if (owner == null) {
            return false;
        }
        MinecraftServer server = level == null ? null : level.getServer();
        if (server == null) {
            return stack.has(DKComponents.VOID_CARD.get());
        }
        return stack.getOrDefault(DKComponents.BOUND_ISSUE.get(), 0) != EstateCardIssues.get(server).current(owner);
    }

    /** Brings the stack's own mark in line with {@link #isVoid}, and returns that. Changes nothing on a client. */
    public static boolean markIfVoid(ItemStack stack, Level level) {
        boolean isVoid = isVoid(stack, level);
        if (isVoid && !stack.has(DKComponents.VOID_CARD.get())) {
            stack.set(DKComponents.VOID_CARD.get(), Unit.INSTANCE);
        } else if (!isVoid && stack.has(DKComponents.VOID_CARD.get())) {
            stack.remove(DKComponents.VOID_CARD.get());
        }
        return isVoid;
    }

    /** Voids every estate card bound to {@code player}, key and maintenance alike. */
    public static void voidAll(MinecraftServer server, UUID player) {
        EstateCardIssues.get(server).voidAll(player);
    }

    /** Turns a bound card back into one nobody has activated yet. */
    public static void unbind(ItemStack stack) {
        stack.remove(DKComponents.BOUND_OWNER.get());
        stack.remove(DKComponents.BOUND_OWNER_NAME.get());
        stack.remove(DKComponents.BOUND_ISSUE.get());
        stack.remove(DKComponents.VOID_CARD.get());
        stack.remove(DKComponents.ACTIVATION_DEADLINE.get());
    }

    /** Carries a binding over to another card exactly as it stands: a void card swapped for its counterpart stays void. */
    public static void copyBinding(ItemStack from, ItemStack to) {
        to.copyFrom(from, DKComponents.BOUND_OWNER.get(), DKComponents.BOUND_OWNER_NAME.get(),
                DKComponents.BOUND_ISSUE.get(), DKComponents.VOID_CARD.get());
    }

    /** Glows while it is in force, so a voided card looks like a new one again. */
    static boolean isFoil(ItemStack stack) {
        return boundOwner(stack) != null && !stack.has(DKComponents.VOID_CARD.get());
    }

    /** Once a second for a carried card: whether it has been voided, and the owner's name if it was bound before names were kept. */
    static void inventoryTick(ItemStack stack, Level level) {
        UUID owner = boundOwner(stack);
        MinecraftServer server = level.getServer();
        if (owner == null || server == null || level.getGameTime() % 20 != 0) {
            return;
        }
        markIfVoid(stack, level);
        if (!stack.has(DKComponents.BOUND_OWNER_NAME.get()) && server.getProfileCache() != null) {
            server.getProfileCache().get(owner).ifPresent(profile ->
                    stack.set(DKComponents.BOUND_OWNER_NAME.get(), profile.getName()));
        }
    }

    static void ownerTooltip(ItemStack stack, List<Component> tooltip) {
        UUID owner = boundOwner(stack);
        if (owner == null) {
            return;
        }
        if (stack.has(DKComponents.VOID_CARD.get())) {
            tooltip.add(Component.translatable("dynamickeycards.tooltip.estate_void").withStyle(ChatFormatting.RED));
        }
        String name = stack.getOrDefault(DKComponents.BOUND_OWNER_NAME.get(), owner.toString().substring(0, 8));
        tooltip.add(Component.translatable("dynamickeycards.tooltip.estate_owner", name).withStyle(ChatFormatting.DARK_GRAY));
    }

    static InteractionResultHolder<ItemStack> activate(Level level, Player player, ItemStack stack) {
        if (boundOwner(stack) != null) {
            // a void card can't be bound again by whoever holds it: a stolen card would come back
            // to life that way. Its own player clears it at a card duplicator.
            if (!level.isClientSide && markIfVoid(stack, level)) {
                DKMessages.actionBar(player, "dynamickeycards.estate.void", ChatFormatting.RED);
                DKSounds.deny(level, player.blockPosition());
            }
            // Already bound: nothing left to activate. Checked before the client branch below and
            // returned as PASS rather than a silent success, so the client doesn't play the
            // use-item swing for an interaction that does nothing - the foil (isFoil) already
            // shows the card is bound. BOUND_OWNER is a data component, so the client knows this
            // too and both sides agree without a round trip.
            return InteractionResultHolder.pass(stack);
        }
        if (level.isClientSide) {
            return InteractionResultHolder.sidedSuccess(stack, true);
        }
        if (player.isFakePlayer()) {
            // a Create deployer goes by the id of whoever placed it, so anyone could have it make
            // them a master key to that player's readers
            return InteractionResultHolder.pass(stack);
        }
        Long deadline = stack.get(DKComponents.ACTIVATION_DEADLINE.get());
        if (deadline != null && level.getGameTime() <= deadline) {
            // confirmed within the window: bind to this player
            stack.remove(DKComponents.ACTIVATION_DEADLINE.get());
            stack.set(DKComponents.BOUND_OWNER.get(), player.getUUID());
            stack.set(DKComponents.BOUND_OWNER_NAME.get(), player.getGameProfile().getName());
            stack.set(DKComponents.BOUND_ISSUE.get(),
                    EstateCardIssues.get(level.getServer()).current(player.getUUID()));
            DKMessages.actionBar(player, "dynamickeycards.estate.registered", ChatFormatting.GREEN, player.getName());
            DKSounds.confirm(level, player.blockPosition());
        } else {
            // first click: ask for confirmation
            stack.set(DKComponents.ACTIVATION_DEADLINE.get(), level.getGameTime() + CONFIRM_TICKS);
            DKMessages.actionBar(player, "dynamickeycards.estate.confirm", ChatFormatting.WHITE);
        }
        return InteractionResultHolder.sidedSuccess(stack, false);
    }
}
