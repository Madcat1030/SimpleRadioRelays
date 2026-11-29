package dev.paul.simpleradiorepeaters.radio;

import com.codinglitch.simpleradio.SimpleRadioApi;
import com.codinglitch.simpleradio.ServerSimpleRadioApi;
import com.codinglitch.simpleradio.central.Frequency;
import com.codinglitch.simpleradio.radio.*;
import com.codinglitch.simpleradio.routers.Router;

/** Native global removal does not remove channel/speaker membership. Always retire both. */
public final class RadioRouters {
    private RadioRouters() {}
    public static void unregister(Router router, boolean client) {
        if (router == null) return;
        if (router instanceof RadioReceiver receiver && receiver.frequency != null) receiver.frequency.removeReceiver(receiver);
        if (router instanceof RadioTransmitter transmitter && transmitter.frequency != null) transmitter.frequency.removeTransmitter(transmitter);
        if (!client) {
            var api = ServerSimpleRadioApi.getInstance();
            if (router instanceof RadioSpeaker) api.speakers().contents().removeIf(other -> other == router);
            if (router instanceof RadioListener) api.listeners().contents().removeIf(other -> other == router);
        }
        SimpleRadioApi.removeRouterSided(router, client);
        router.invalidate(); router.setActive(false);
        // Old native garbage collectors must never reclaim a subsequently reused identifier.
        if (router instanceof RadioRouter radio) radio.identifier = Short.MAX_VALUE;
    }
    public static void retune(RadioReceiver receiver, Frequency frequency, boolean client) {
        if (receiver.frequency == frequency && receiver.valid) return;
        String number = frequency.getFrequency(); Frequency.Modulation mode = frequency.getModulation();
        unregister(receiver, client);
        frequency = SimpleRadioApi.getInstance(client).frequencies().getOrCreate(number, mode);
        receiver.frequency(frequency); receiver.valid = true; receiver.active = true;
        SimpleRadioApi.registerRouterSided(receiver, client, frequency);
    }
    public static void retune(RadioTransmitter transmitter, Frequency frequency, boolean client) {
        if (transmitter.frequency == frequency && transmitter.valid) return;
        String number = frequency.getFrequency(); Frequency.Modulation mode = frequency.getModulation();
        boolean active = transmitter.active;
        unregister(transmitter, client);
        frequency = SimpleRadioApi.getInstance(client).frequencies().getOrCreate(number, mode);
        transmitter.frequency(frequency); transmitter.valid = true; transmitter.active = active;
        SimpleRadioApi.registerRouterSided(transmitter, client, frequency);
    }
}
