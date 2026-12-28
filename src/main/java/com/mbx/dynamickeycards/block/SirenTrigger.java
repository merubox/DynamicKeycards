package com.mbx.dynamickeycards.block;

/**
 * Which of a card reader's two answers a siren bound to it runs on: {@link #APPROVE} for the
 * accept signal, {@link #DENY} for a card being turned away. An entry indicator against an
 * intruder alarm.
 *
 * <p>Only a card reader has an answer to give. Bound to a transmitter or a sensor, a siren set to
 * {@link #DENY} never fires - nothing else in the mod turns anything away
 * ({@link SignalSource#getRejectedSignalStrength}).
 *
 * <p>The two are not the same length. An accept signal runs for the reader's configured signal
 * length; a rejection is a fixed one-second flash ({@code CardReaderBlock.DENIED_TICKS}), so on
 * {@link #DENY} the siren's own release delay is what decides how long it actually runs.
 */
public enum SirenTrigger {
    APPROVE,
    DENY;

    /** Falls back to {@link #APPROVE} for an unrecognized or missing name (e.g. corrupt NBT). */
    public static SirenTrigger byName(String name) {
        for (SirenTrigger trigger : values()) {
            if (trigger.name().equals(name)) {
                return trigger;
            }
        }
        return APPROVE;
    }
}
