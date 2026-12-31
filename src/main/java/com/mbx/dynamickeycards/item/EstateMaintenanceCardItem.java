package com.mbx.dynamickeycards.item;

import com.mbx.dynamickeycards.DKTooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * An owner-scoped master key for the *maintenance* tier - opening a card reader's (or a reader-
 * bound peripheral's) wrench config UI, or picking it up - the exact counterpart
 * {@link EstateKeycardItem} is for the key tier (register mode, card registration, reset).
 * Binding works identically (same two-click confirm, see {@link OwnerBoundCard}); the two cards
 * are deliberately separate items rather than one card doing both, so an owner can hand out
 * maintenance access (reconfigure/remove) without also handing out key access (who's allowed
 * through), or vice versa. Not a {@link KeycardItem} - it never taps a reader for passage, so it
 * doesn't need that class's card-key machinery, and skips the reader's {@code instanceof
 * KeycardItem} dispatch gate entirely (it's checked earlier, alongside the wrench).
 */
public class EstateMaintenanceCardItem extends Item {

    public EstateMaintenanceCardItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return OwnerBoundCard.isFoil(stack);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        OwnerBoundCard.inventoryTick(stack, level);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return OwnerBoundCard.activate(level, player, player.getItemInHand(hand));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        OwnerBoundCard.ownerTooltip(stack, tooltip);
        DKTooltips.summary(tooltip, "estate_maintenance1", "estate_maintenance2", "estate_reset");
    }
}
