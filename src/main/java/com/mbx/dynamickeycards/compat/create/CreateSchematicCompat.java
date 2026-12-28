package com.mbx.dynamickeycards.compat.create;

import com.mbx.dynamickeycards.block.CardReaderBlock;
import com.mbx.dynamickeycards.block.CardReaderMode;
import com.mbx.dynamickeycards.registry.DKBlockEntities;
import com.mbx.dynamickeycards.registry.DKBlocks;
import com.simibubi.create.api.schematic.nbt.SafeNbtWriterRegistry;
import com.simibubi.create.api.schematic.state.SchematicStateFilterRegistry;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;

/**
 * What a Create schematic prints of this mod's devices. Create throws a block entity's data away
 * unless something vouches for it here, so without this every device comes out blank.
 *
 * <p>The answer is the same as for a device cloned onto an item in creative, by way of the same
 * method: settings and registered cards, no identity, no links, no protection. It has to be that
 * strict here whatever the design, since a schematic is a file on the player's own computer - a
 * link in one would be a way to join a stranger's reader group without its owner agreeing.
 *
 * <p>The card duplicator is left out on purpose and prints empty. What it holds is the keys of a
 * card somebody inserted, so a hand-edited schematic would be a way to write out a copy of any
 * card at all.
 */
public final class CreateSchematicCompat {

    private CreateSchematicCompat() {
    }

    public static void register() {
        for (BlockEntityType<?> type : List.of(
                DKBlockEntities.CARD_READER.get(), DKBlockEntities.MOTION_SENSOR.get(),
                DKBlockEntities.ADVANCED_SENSOR.get(), DKBlockEntities.TRANSMITTER.get(),
                DKBlockEntities.RECEIVER.get(), DKBlockEntities.SIREN.get())) {
            SafeNbtWriterRegistry.REGISTRY.register(type, CreateSchematicCompat::writeCopyableData);
        }
        // a reader saved mid-flash would otherwise come out stuck on red, or showing the register
        // display with nothing armed behind it
        for (DeferredBlock<Block> reader : List.of(
                DKBlocks.INSERT_CARD_READER, DKBlocks.TOUCH_CARD_READER, DKBlocks.SWIPE_CARD_READER,
                DKBlocks.ADVANCED_CARD_READER, DKBlocks.OBSIDIAN_CARD_READER)) {
            SchematicStateFilterRegistry.REGISTRY.register(reader.get(), (blockEntity, state) -> state
                    .setValue(CardReaderBlock.MODE, CardReaderMode.OFF)
                    .setValue(CardReaderBlock.PRESSED, false));
        }
    }

    @SuppressWarnings("deprecation") // vanilla's own marker for "only the item-cloning path calls this"
    private static void writeCopyableData(BlockEntity blockEntity, CompoundTag tag, HolderLookup.Provider registries) {
        tag.merge(blockEntity.saveCustomOnly(registries));
        blockEntity.removeComponentsFromTag(tag);
    }
}
