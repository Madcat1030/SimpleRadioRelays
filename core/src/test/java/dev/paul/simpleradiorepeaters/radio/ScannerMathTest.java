package dev.paul.simpleradiorepeaters.radio;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ScannerMathTest {
    @Test void weakForwardTransmitterBeatsCleanNearbyRelayBehindYou() {
        assertTrue(ScannerMath.score(0, 99.9) > ScannerMath.score(180, 0));
        assertEquals(1, ScannerMath.gain(15));
        assertTrue(ScannerMath.gain(165) < .001);
        double previous = 1;
        for (int angle = 0; angle <= 180; angle++) {
            double gain = ScannerMath.gain(angle); assertTrue(gain <= previous); previous = gain;
        }
    }
    @Test void distanceNoiseStartsAtTwoHundredAndScalesToActualRange() {
        assertEquals(0, ScannerMath.staticAmount(200, 1200));
        assertEquals(.5, ScannerMath.staticAmount(700, 1200));
        assertEquals(1, ScannerMath.staticAmount(1200, 1200));
        assertEquals(0, ScannerMath.staticAmount(100, 150));
        assertEquals(1, ScannerMath.staticAmount(500, 0));
    }
    @Test void clockAdvancesWithoutUpdatesAndOffsetsAreSeconds() {
        var clock = new ProgrammeClock(1000, 2400);
        assertEquals(45, clock.seconds(1900));
        assertTrue(clock.playing(3399)); assertFalse(clock.playing(3400));
        assertEquals(120, clock.seconds(5000));
        assertEquals(0, clock.seconds(900));
    }
}
