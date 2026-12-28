package com.mbx.dynamickeycards.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** How far a player is from a device, wherever the device's blocks are really kept. */
final class DeviceRange {

    private DeviceRange() {
    }

    /**
     * Asked of the player, never worked out from the two positions. A Create Aeronautics ship is
     * drawn where it flies, but its blocks stay in a far-off corner of the same level, and the
     * physics mod under it (Sable) accounts for that in {@code Entity#distanceToSqr}. Plain
     * arithmetic such as {@code BlockPos#closerToCenterThan} would put somebody standing right at
     * the device millions of blocks away.
     */
    static boolean isWithin(Player player, BlockPos pos, double range) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) < range * range;
    }
}
