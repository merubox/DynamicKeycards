package com.mbx.dynamickeycards.client;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/**
 * What the bind-target box ({@code DKClientEvents}) and the link lines ({@link LinkLineRenderer})
 * have in common, so that the two read as one thing: colors, line width, and the way they go away.
 */
public final class HighlightStyle {

    /** The two colors a highlight alternates between. */
    private static final int COLOR_A = 0x708DAD;
    private static final int COLOR_B = 0x90ADCD;
    /** The same for a device waiting to be linked again. Not red - that is the detection range's ({@code SensorRangeClientHandler}). */
    private static final int LOST_COLOR_A = 0xD9A441;
    private static final int LOST_COLOR_B = 0xEBBF6B;
    public static final float LINE_WIDTH = 1 / 32f;
    /** Below this alpha, stop rendering entirely - see {@link Fade} for the curve this pairs with. */
    public static final float ALPHA_CUTOFF = 1 / 8f;

    public static final RenderType EDGE_LIT =
            BoxRenderUtil.opaqueLitBoxType("dynamickeycards:sensor_outline_edges", BoxRenderUtil.WHITE_TEXTURE);

    private HighlightStyle() {
    }

    public static int color(int renderTick) {
        return (renderTick % 16 < 8) ? COLOR_A : COLOR_B;
    }

    public static int lostLinkColor(int renderTick) {
        return (renderTick % 16 < 8) ? LOST_COLOR_A : LOST_COLOR_B;
    }

    /**
     * Not shown until refreshed - no fade-<em>in</em>. Once no longer refreshed (item put away), a
     * highlight stays alive for {@link #FADE_TICKS} more ticks, with the alpha each frame computed
     * as {@code lerp(prevTick, curTick)³} and rendering stopping entirely once that drops below
     * {@link #ALPHA_CUTOFF}. The line width scales by that same cubed alpha, so the shrink is slow
     * and gradual at first (cubing a value near 1 barely moves it) and rapid at the very end - the
     * width is still 1/8 of full (a real, visible thin line, not a sliver) at the instant the hard
     * cutoff removes it, so it reads as "shrinks to a hairline, then snaps away" rather than fading
     * smoothly to nothing. Cubic rather than linear on purpose: a linear width spends an even
     * amount of time at every width, including the imperceptibly thin ones, so it reads as
     * giving up earlier and less decisively.
     */
    public static final class Fade {

        private static final int FADE_TICKS = 8;
        private static final int TTL = 2;

        private int ticksTillRemoval = -FADE_TICKS - 1;

        /** Once per client tick, with whether there is still something to show. */
        public void tick(boolean refreshed) {
            if (refreshed) {
                ticksTillRemoval = TTL;
            } else {
                ticksTillRemoval--;
            }
        }

        public boolean isOver() {
            return ticksTillRemoval < -FADE_TICKS;
        }

        public float alpha(float partialTick) {
            if (ticksTillRemoval >= 0) {
                return 1f;
            }
            int prevTicks = ticksTillRemoval + 1;
            float lastAlpha = prevTicks >= 0 ? 1f : 1f + (prevTicks / (float) FADE_TICKS);
            float thisAlpha = 1f + (ticksTillRemoval / (float) FADE_TICKS);
            float alpha = Mth.lerp(partialTick, lastAlpha, thisAlpha);
            return alpha * alpha * alpha;
        }
    }
}
