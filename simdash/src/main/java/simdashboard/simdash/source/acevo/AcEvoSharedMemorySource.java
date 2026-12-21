package simdashboard.simdash.source.acevo;

import org.springframework.stereotype.Component;
import simdashboard.simdash.model.TelemetryDashBoard;
import simdashboard.simdash.source.SharedMemoryReader;
import simdashboard.simdash.source.service.GameSource;


/**
 * AC EVO: offsets graphics по публичному описанию и community SDK
 * (4-байтовое выравнивание, уровни электроники имеют тип int8).
 */
@Component
public class AcEvoSharedMemorySource implements GameSource
{
    private static final String PHYSICS_BLOCK = "Local\\acevo_pmf_physics";
    private static final String GRAPHICS_BLOCK = "Local\\acevo_pmf_graphics";

    // PHYSICS
    private static final int GAS = 4;
    private static final int BRAKE = 8;
    private static final int GEAR = 16;
    private static final int RPM = 20;
    private static final int STEER = 24;
    private static final int SPEED_KMH = 28;
    private static final int CLUTCH = 364;
    private static final int MAX_RPM = 588;
    private static final int WATER_TEMP = 712;

    // GRAPHICS
    private static final int GAME_STATUS = 4;
    private static final int LIVE = 2;
    private static final int OIL_TEMP = 120;
    private static final int DELTA_TIME = 184;
    private static final int LAP_TIME = 188;
    private static final int FUEL_USED = 1456;
    private static final int FUEL_LAP = 1460;
    private static final int ELECTRONICS = 1872;
    private static final int TC = ELECTRONICS;
    private static final int TCC = ELECTRONICS + 1;
    private static final int ABS = ELECTRONICS + 2;
    private static final int ENGINE_MAP = ELECTRONICS + 12;

    private SharedMemoryReader physics;
    private SharedMemoryReader graphics;

    @Override
    public boolean isAvailable() {
        if (physics == null) {
            physics = SharedMemoryReader.open(PHYSICS_BLOCK, WATER_TEMP + 4).orElse(null);
        }
        if (graphics == null) {
            graphics = SharedMemoryReader.open(GRAPHICS_BLOCK, ENGINE_MAP + 1).orElse(null);
        }
        return physics != null && graphics != null;
    }

    @Override
    public boolean isInRace()
    {
        return isAvailable() && graphics.readInt(GAME_STATUS) == LIVE;
    }

    @Override
    public TelemetryDashBoard record() {
        if (!isAvailable()) {
            throw new IllegalStateException("AC Evo doesn't start: memory block is not found");
        }

        return new TelemetryDashBoard(
                physics.readSpeedKmh(SPEED_KMH),
                physics.readInt(RPM),
                physics.readInt(MAX_RPM),
                physics.readInt(GEAR) - 1,
                physics.readFloat(GAS),
                physics.readFloat(BRAKE),
                physics.readFloat(CLUTCH),
                physics.readFloat(STEER),
                readLevel(TC),
                readLevel(ENGINE_MAP),
                readLevel(TCC),
                null, // APS
                null, // S12
                readLevel(ABS),
                graphics.readInt(LAP_TIME),
                graphics.readInt(DELTA_TIME),
                null, // температура коробки
                graphics.readFloat(OIL_TEMP),
                physics.readFloat(WATER_TEMP),
                graphics.readFloat(FUEL_LAP),
                graphics.readFloat(FUEL_USED)
        );
    }

    private Integer readLevel(int offset) {
        int level = graphics.readByte(offset);
        return level < 0 ? null : level;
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
    }

    //test

//        public static void main(String[] args) throws InterruptedException {
//           AcEvoSharedMemorySource source = new AcEvoSharedMemorySource();
//            while (true) {
//                if (source.isAvailable()) {
//                    System.out.println(source.record());
//                } else {
//                    System.out.println("Жду запуск AC Evo...");
//                }
//                Thread.sleep(500);
//            }
//        }
}
