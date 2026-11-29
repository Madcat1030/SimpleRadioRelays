package dev.paul.simpleradiorepeaters.radio;

/** A saved server-world clock, independent of chunks, listeners and audio routing. */
public record ProgrammeClock(long startTick, int durationTicks) {
    public boolean playing(long now) { return durationTicks > 0 && now >= startTick && now - startTick < durationTicks; }
    public float seconds(long now) { return Math.max(0, Math.min(durationTicks, now - startTick)) / 20f; }
}
