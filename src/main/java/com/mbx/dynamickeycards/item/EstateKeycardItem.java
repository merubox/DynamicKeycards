package com.mbx.dynamickeycards.item;

import com.mbx.dynamickeycards.DKTooltips;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * An owner-scoped master key. Activating it (right-click) binds it to the activating player;
 * from then on it works exactly like a golden keycard, but only on card readers owned by that
 * player. The binding lives on the card, not the holder, so it keeps working after being
 * handed to someone else. Activation is a two-step confirm to avoid an accidental bind - see
 * {@link OwnerBoundCard} for that shared mechanism.
 */
public class EstateKeycardItem extends KeycardItem {

    public EstateKeycardItem(Properties properties) {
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
        DKTooltips.summary(tooltip, "estate1", "estate2", "estate_reset");
    }
}
