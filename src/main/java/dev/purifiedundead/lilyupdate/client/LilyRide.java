package dev.purifiedundead.lilyupdate.client;

import dev.purifiedundead.lilyupdate.LilyFigure;
import dev.purifiedundead.lilyupdate.LilyMove;
import net.minecraft.util.Mth;

/** Per-figure stride clock. No world entity or passenger is involved. */
final class LilyRide {
    static final float HOUND_SCALE = .90f;
    private float previous, progress;
    private float lastBeat, beat, previousRun, run;

    static boolean groundGait(LilyMove move) {
        return move == LilyMove.WALK || move == LilyMove.RUN;
    }

    private static boolean enabled(LilyFigure figure) {
        return figure.rideEnabled() && groundGait(figure.move()) && !figure.phasing();
    }

    void tick(LilyFigure figure) {
        if (!enabled(figure)) {
            previous = progress = lastBeat = beat = previousRun = run = 0;
            return;
        }
        float target = figure.move() == LilyMove.RUN ? 1 : 0;
        if (progress == 0) run = target;
        previousRun = run;
        run += Mth.clamp(target - run, -.33f, .33f);
        previous = progress;
        progress = Math.min(1, progress + .25f);
        lastBeat = beat;
        // Both gaits represent one stride, over 18 or 10 ticks respectively.
        beat += Mth.lerp(run, 1f / 18, 1f / 10);
        if (beat >= 1) {
            beat -= 1;
            lastBeat -= 1;
        }
    }

    float weight(LilyFigure figure, float partial) {
        if (progress == 0 || !enabled(figure)) return 0;
        float t = Mth.lerp(partial, previous, progress);
        return t * t * (3 - 2 * t);
    }

    float run(float partial) { return Mth.lerp(partial, previousRun, run); }

    float stride(float partial) {
        float t = Mth.lerp(partial, lastBeat, beat);
        return t < 0 ? t + 1 : t;
    }

    float phase(float partial) { return stride(partial) * Mth.TWO_PI; }
}
