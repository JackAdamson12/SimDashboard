package simdashboard.simdash.source.service;

import simdashboard.simdash.source.TelemetrySource;

public interface GameSource extends TelemetrySource
{

    boolean isAvailable();
    boolean isInRace();
    void disconnect();
}
