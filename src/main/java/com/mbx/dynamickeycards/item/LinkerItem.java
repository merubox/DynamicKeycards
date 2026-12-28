package com.mbx.dynamickeycards.item;

import com.mbx.dynamickeycards.DKMessages;
import com.mbx.dynamickeycards.DKSounds;
import com.mbx.dynamickeycards.DKTooltips;
import com.mbx.dynamickeycards.block.DeviceLinking;
import com.mbx.dynamickeycards.registry.DKComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Links devices that are already standing: click one, then the other, in either order. A device
 * others can listen to stays picked when it was clicked first, so a whole room can be done in one
 * go. Sneak-click a device twice to unlink it; click the air to let go of the picked one.
 *
 * <p>Tuning an unplaced item and placing it still works and is still the ordinary way to build.
 * This is for what that can't reach: a printed schematic, or a device that needs moving over to
 * another reader without losing its settings. What may be linked, and by whom, is
 * {@link DeviceLinking}'s business.
 */
public class LinkerItem extends Item {

    /** What the screen shows. Declared in the order the item model's overrides number them. */
    public enum Light {
        OFF,
        /** Blinking green: a device is picked and the one to link it with is still to come. */
        WAITING,
        LINKED,
        REFUSED
    }

    public LinkerItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public static PickedDevice picked(ItemStack stack) {
        return stack.get(DKComponents.PICKED_DEVICE.get());
    }

    public static Light light(ItemStack stack, long gameTime) {
        LinkerFlash flash = stack.get(DKComponents.LINKER_FLASH.get());
        if (flash != null && flash.isShowing(gameTime)) {
            return flash.linked() ? Light.LINKED : Light.REFUSED;
        }
        return picked(stack) != null ? Light.WAITING : Light.OFF;
    }

    /** In either hand. */
    public static boolean isHeldBy(Player player) {
        return player.getMainHandItem().getItem() instanceof LinkerItem || player.getOffhandItem().getItem() instanceof LinkerItem;
    }

    /**
     * Ahead of the block's own handling rather than in it: that is what makes sneak-clicking reach
     * this at all (vanilla skips a block's handling for a sneaking player holding something), and
     * keeps the whole interaction in one place instead of a branch in each of six blocks.
     */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        if (player == null || !DeviceLinking.isLinkable(level.getBlockEntity(context.getClickedPos()))) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            DeviceLinking.use(stack, player, level, context.getClickedPos());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Clicking a wall by mistake must not count as clicking the air, which would let go of the picked device. */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        return picked(context.getItemInHand()) != null ? InteractionResult.FAIL : super.useOn(context);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (picked(stack) == null) {
            return super.use(level, player, hand);
        }
        if (!level.isClientSide) {
            stack.remove(DKComponents.PICKED_DEVICE.get());
            stack.remove(DKComponents.LINKER_FLASH.get());
            DKMessages.actionBar(player, "dynamickeycards.linker.released", ChatFormatting.WHITE);
            DKSounds.remove(level, player.blockPosition());
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** The screen changing is no reason to put the linker away and take it out again. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (picked(stack) != null) {
            tooltip.add(Component.translatable("dynamickeycards.tooltip.linker_picked").withStyle(ChatFormatting.DARK_GRAY));
        }
        DKTooltips.summary(tooltip, "linker1", "linker2", "linker3");
    }
}
