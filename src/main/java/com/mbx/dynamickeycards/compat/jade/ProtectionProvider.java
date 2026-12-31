package com.mbx.dynamickeycards.compat.jade;

import com.mbx.dynamickeycards.DynamicKeycards;
import com.mbx.dynamickeycards.block.DeviceProtection;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/**
 * A "protected" line on a reader under {@code /dynamickeycards protect} and on everything linked
 * to it. Asked of the server even for the reader, which does know it client-side: a peripheral
 * only has its reader's id, and nothing on the client can look that up.
 */
public enum ProtectionProvider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
    INSTANCE;

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(DynamicKeycards.MOD_ID, "protection");
    private static final String PROTECTED_KEY = "DKProtected";

    @Override
    public void appendServerData(CompoundTag data, BlockAccessor accessor) {
        if (accessor.getLevel() instanceof ServerLevel level && DeviceProtection.isProtectedIfLoaded(level, accessor.getPosition())) {
            data.putBoolean(PROTECTED_KEY, true);
        }
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        if (accessor.getServerData().getBoolean(PROTECTED_KEY)) {
            tooltip.add(Component.translatable("dynamickeycards.jade.protected"));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
