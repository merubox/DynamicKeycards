package com.mbx.dynamickeycards.compat.jade;

import com.mbx.dynamickeycards.DynamicKeycards;
import com.mbx.dynamickeycards.block.AdvancedCeilingSensorBlock;
import com.mbx.dynamickeycards.block.AdvancedSensorBlockEntity;
import com.mbx.dynamickeycards.block.AdvancedWallSensorBlock;
import com.mbx.dynamickeycards.block.CardDuplicatorBlock;
import com.mbx.dynamickeycards.block.CardReaderBlock;
import com.mbx.dynamickeycards.block.CardReaderBlockEntity;
import com.mbx.dynamickeycards.block.ReceiverBlock;
import com.mbx.dynamickeycards.block.ReceiverBlockEntity;
import com.mbx.dynamickeycards.block.SirenBlock;
import com.mbx.dynamickeycards.block.SirenBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

import java.util.List;

/**
 * Jade (WAILA) integration: looking at a card reader shows its owner and whether register
 * mode is armed; looking at a duplicator shows whether a copy is pending; looking at a receiver
 * or an advanced sensor bound to a reader/another sensor shows what kind of hub it's connected
 * to (see {@link ReceiverProvider}/{@link AdvancedSensorProvider}) - deliberately not shown for a
 * reader's own reader-to-reader link, which only shares registered/blocked cards rather than
 * actually coupling either reader's behavior (see {@code CardReaderBlockEntity#linkedReaderIds}).
 * Any of them says so when it is protected (see {@link ProtectionProvider}).
 * Only loaded when Jade is installed (it is an optional, compile-only dependency); Jade
 * instantiates {@code @WailaPlugin} classes itself.
 */
@WailaPlugin(DynamicKeycards.MOD_ID)
public class DKJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
        // the owner's name and the receiver's source kind are both resolved server-side (works
        // for offline players/unloaded chunks too) - see each provider's own doc
        registration.registerBlockDataProvider(CardReaderProvider.INSTANCE, CardReaderBlockEntity.class);
        registration.registerBlockDataProvider(ReceiverProvider.INSTANCE, ReceiverBlockEntity.class);
        for (Class<? extends BlockEntity> device : List.of(CardReaderBlockEntity.class, ReceiverBlockEntity.class,
                AdvancedSensorBlockEntity.class, SirenBlockEntity.class)) {
            registration.registerBlockDataProvider(ProtectionProvider.INSTANCE, device);
        }
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(CardReaderProvider.INSTANCE, CardReaderBlock.class);
        registration.registerBlockComponent(CardDuplicatorProvider.INSTANCE, CardDuplicatorBlock.class);
        registration.registerBlockComponent(ReceiverProvider.INSTANCE, ReceiverBlock.class);
        registration.registerBlockComponent(AdvancedSensorProvider.INSTANCE, AdvancedWallSensorBlock.class);
        registration.registerBlockComponent(AdvancedSensorProvider.INSTANCE, AdvancedCeilingSensorBlock.class);
        for (Class<? extends Block> device : List.of(CardReaderBlock.class, ReceiverBlock.class,
                AdvancedWallSensorBlock.class, AdvancedCeilingSensorBlock.class, SirenBlock.class)) {
            registration.registerBlockComponent(ProtectionProvider.INSTANCE, device);
        }
    }
}
