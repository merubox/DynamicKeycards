package com.mbx.dynamickeycards.mixin.create;

import com.mbx.dynamickeycards.block.DeviceProtection;
import com.simibubi.create.content.schematics.SchematicPrinter;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops a schematic being printed over a protected device. A schematicannon set to replace block
 * entities puts its blocks straight into the level - nothing is broken, so no event fires and no
 * tag is consulted, and Create offers no hook of its own for this one. The printer already skips
 * positions it may not touch (bedrock, outside the border); this adds one more reason to.
 *
 * <p>{@code require = 0}: if a Create update moves this method, the game still starts and only
 * this one protection is lost. The config is {@code required: false} for the same reason, and for
 * when Create isn't installed at all.
 */
@Mixin(value = SchematicPrinter.class, remap = false)
abstract class SchematicPrinterMixin {

    @Inject(method = "shouldPlaceBlock", at = @At("HEAD"), cancellable = true, require = 0)
    private void dynamickeycards$skipProtected(Level level, SchematicPrinter.PlacementPredicate predicate,
                                               BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (level instanceof ServerLevel serverLevel && DeviceProtection.isProtected(serverLevel, pos)) {
            cir.setReturnValue(false);
        }
    }
}
