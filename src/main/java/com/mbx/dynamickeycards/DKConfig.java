package com.mbx.dynamickeycards;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Common config: config/dynamickeycards-common.toml. Not synced, so a client may hold other values
 * than the server it is on: read these in server-side logic only.
 */
public class DKConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.IntValue MAX_REGISTRATIONS_PER_READER;
    public static final ModConfigSpec.IntValue DEFAULT_PULSE_LENGTH_TICKS;
    public static final ModConfigSpec.IntValue REGISTER_MODE_RANGE;
    public static final ModConfigSpec.IntValue SENSOR_MAX_REACH;
    public static final ModConfigSpec.IntValue SENSOR_MAX_SIDE_REACH;
    public static final ModConfigSpec.BooleanValue ALLOW_KEYCARD_DUPLICATION;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        MAX_REGISTRATIONS_PER_READER = builder
                .comment("Maximum number of keycards that can be registered on a single card reader.")
                .defineInRange("maxRegistrationsPerReader", 128, 1, 65536);
        DEFAULT_PULSE_LENGTH_TICKS = builder
                .comment("Default redstone pulse length of card readers, in ticks (20 ticks = 1 second).",
                        "Individual readers can override this per block; this value applies to every",
                        "reader without its own override.")
                .defineInRange("defaultPulseLengthTicks", 60, 1, 72000);
        REGISTER_MODE_RANGE = builder
                .comment("How far, in blocks, the player who turned on a card reader's register mode can go",
                        "before it turns off by itself.")
                .defineInRange("registerModeRange", 32, 4, 256);
        SENSOR_MAX_REACH = builder
                .comment("How far an advanced sensor's detection range can be extended, in blocks: straight down,",
                        "and for wall sensors also straight out from the wall.",
                        "Lowering this shrinks larger ranges the next time their chunk loads.")
                .defineInRange("sensorMaxReach", 2, 1, 16);
        SENSOR_MAX_SIDE_REACH = builder
                .comment("How far an advanced sensor's detection range can be extended to each side, in blocks.",
                        "For ceiling sensors this is all four horizontal directions.",
                        "Lowering this shrinks larger ranges the next time their chunk loads.")
                .defineInRange("sensorMaxSideReach", 1, 0, 16);
        ALLOW_KEYCARD_DUPLICATION = builder
                .comment("Whether the card duplicator can copy keycards. When false, it still issues member",
                        "and manager access cards from a manager access card.")
                .define("allowKeycardDuplication", true);
        SPEC = builder.build();
    }
}
