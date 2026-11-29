package dev.paul.simpleradiostations.radio;
import dev.paul.simpleradiorepeaters.radio.*;

/** One voice-chat input event can reach several wired microphones; copies retain its identity. */
public final class EmissionScope {
    private static final ThreadLocal<RelayFrame> FRAME = new ThreadLocal<>();
    private EmissionScope() {}
    public static void begin() { FRAME.set(new RelayFrame()); }
    public static RelayFrame current() { return FRAME.get(); }
    public static void end() { FRAME.remove(); }
}
