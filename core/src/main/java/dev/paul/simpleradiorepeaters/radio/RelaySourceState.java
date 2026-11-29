package dev.paul.simpleradiorepeaters.radio;

public interface RelaySourceState {
    java.util.UUID repeaters$getStreamOwner();
    void repeaters$setStreamOwner(java.util.UUID owner);
    java.util.UUID repeaters$getProgramme();
    void repeaters$setProgramme(java.util.UUID station);
    RelayFrame repeaters$getFrame();
    void repeaters$setFrame(RelayFrame frame);
    double repeaters$getInheritedSeverity();
    void repeaters$setInheritedSeverity(double severity);
    int repeaters$getRelayCount();
    void repeaters$setRelayCount(int count);
    int repeaters$getDecayCount();
    void repeaters$setDecayCount(int count);
}
