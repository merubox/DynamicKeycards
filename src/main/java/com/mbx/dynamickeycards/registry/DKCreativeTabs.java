package com.mbx.dynamickeycards.registry;

import com.mbx.dynamickeycards.DynamicKeycards;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class DKCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DynamicKeycards.MOD_ID);

    public static final Supplier<CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.dynamickeycards"))
                    .icon(() -> new ItemStack(DKItems.GOLDEN_KEYCARD.get()))
                    .displayItems((params, output) -> {
                        // DKBlocks.SIREN is the last block registered, so this lands the chip
                        // right after it, ahead of every card - see DKItems.DK_CHIP's own doc.
                        DKBlocks.TAB_BLOCKS.forEach(item -> output.accept(item.get()));
                        output.accept(DKItems.DK_CHIP.get());
                        output.accept(DKItems.LINKER.get());
                        DKItems.TAB_ITEMS.forEach(item -> output.accept(item.get()));
                    })
                    .build());
}
