package simdashboard.simdash.source.acc;

import org.springframework.stereotype.Component;
import simdashboard.simdash.model.TelemetryDashBoard;
import simdashboard.simdash.source.SharedMemoryReader;
import simdashboard.simdash.source.service.GameSource;

/**
 * Assetto Corsa Competizione: физика, графическая телеметрия и статика.
 * Смещения graphics рассчитаны по ACC Shared Memory v1.8.12 (Windows wchar_t: 2 байта).
 */
@Component
public class AccSharedMemorySource implements GameSource {

    private static final String PHYSICS_BLOCK = "Local\\acpmf_physics";
    private static final String GRAPHICS_BLOCK = "Local\\acpmf_graphics";
    private static final String STATIC_BLOCK = "Local\\acpmf_static";

    // PHYSICS
    private static final int GAS = 4;
    private static final int BRAKE = 8;
    private static final int GEAR = 16;
    private static final int RPM = 20;
    private static final int STEER = 24;
    private static final int SPEED_KMH = 28;
    private static final int CLUTCH = 364;
    private static final int WATER_TEMP = 712;

    // GRAPHICS: уровни TC/ABS, а не мгновенная активность систем.
    private static final int GAME_STATUS = 4;
    private static final int LIVE = 2;
    private static final int LAP_TIME = 140;
    private static final int TC = 1268;
    private static final int TCC = 1272;
    private static final int ENGINE_MAP = 1276;
    private static final int ABS = 1280;
    private static final int FUEL_LAP = 1284;
    private static final int FUEL_USED = 1324;
    private static final int DELTA_TIME = 1360;
    private static final int DELTA_POSITIVE = 1400;

    // STATIC
    private static final int MAX_RPM = 412;

    private SharedMemoryReader physics;
    private SharedMemoryReader staticPage;
    private SharedMemoryReader graphics;

    @Override
    public boolean isAvailable() {
        if (physics == null) {
            physics = SharedMemoryReader.open(PHYSICS_BLOCK, WATER_TEMP + 4).orElse(null);
        }
        if (graphics == null) {
            graphics = SharedMemoryReader.open(GRAPHICS_BLOCK, DELTA_POSITIVE + 4).orElse(null);
        }
        if (staticPage == null) {
            staticPage = SharedMemoryReader.open(STATIC_BLOCK, MAX_RPM + 4).orElse(null);
        }
        return physics != null && graphics != null && staticPage != null;
    }

    @Override
    public boolean isInRace() {
        return isAvailable() && graphics.readInt(GAME_STATUS) == LIVE;
    }

    @Override
    public TelemetryDashBoard record() {
        if (!isAvailable()) {
            throw new IllegalStateException("ACC doesn't start: memory block is not found");
        }

        return new TelemetryDashBoard(
                physics.readSpeedKmh(SPEED_KMH),
                physics.readInt(RPM),
                staticPage.readInt(MAX_RPM),
                physics.readInt(GEAR) - 1,
                physics.readFloat(GAS),
                physics.readFloat(BRAKE),
                physics.readFloat(CLUTCH),
                physics.readFloat(STEER),
                graphics.readInt(TC),
                graphics.readInt(ENGINE_MAP),
                graphics.readInt(TCC),
                null, // APS — отдельного поля нет
                null, // S12 — отдельного поля нет
                graphics.readInt(ABS),
                graphics.readInt(LAP_TIME),
                readDelta(),
                null, // температура коробки не предоставляется
                null, // температура масла не предоставляется
                physics.readFloat(WATER_TEMP),
                graphics.readFloat(FUEL_LAP),
                graphics.readFloat(FUEL_USED)
        );
    }


    private Integer readDelta() {
        int raw = graphics.readInt(DELTA_TIME);
        if (raw == Integer.MIN_VALUE) return null;
        int magnitude = Math.abs(raw);
        return graphics.readInt(DELTA_POSITIVE) == 1 ? magnitude : -magnitude;
    }

    @Override
    public void disconnect()
    {
        if (physics != null) {
            physics.close();
            physics = null;
        }
        if (graphics != null) {
            graphics.close();
            graphics = null;
        }
        if (staticPage != null) {
            staticPage.close();
            staticPage = null;
        }
    }

    //test

//    public static void main(String[] args) throws InterruptedException {
//        AccSharedMemorySource source = new AccSharedMemorySource();
//        while (true) {
//            if (source.isAvailable()) {
//                System.out.println(source.record());
//            } else {
//                System.out.println("Жду запуск ACC...");
//            }
//            Thread.sleep(500);
//        }
//    }
}
