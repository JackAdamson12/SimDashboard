package simdashboard.simdash.model;

public record TelemetryDashBoard(
        Integer speedKmh,
        double rpm,
        double maxRpm,
        int gear,
        double gas,
        double brake,
        double clutch,
        float wheal,

        // null означает, что симулятор не предоставляет этот показатель.
        Integer tc,
        Integer map,
        Integer tcc,
        Integer aps,
        Integer s12,
        Integer abs,
        Integer lapTime, // миллисекунды
        Integer diff,    // миллисекунды, со знаком
        Float tgear,     // температура коробки
        Float toil,      // температура масла
        Float tmot,      // температура охлаждающей жидкости
        Float fuelLap,   // литры на круг
        Float fuelUsed   // израсходовано литров
) {}
