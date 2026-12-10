package ca.udes.smartagent.simulator;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SensorSimulatorTest {

    // Access the simulator's existing private helpers without changing production code.
    private static final Class<?> ROOM = nestedClass("Piece");
    private static final double TOLERANCE = 1e-9;

    @Test
    void salleATemperatureOutageStartsAtTwentySecondsAndEndsAtSixty() throws Exception {
        assertFalse(outage("salleA", 19_999));
        assertTrue(outage("salleA", 20_000));
        assertTrue(outage("salleA", 59_999));
        assertFalse(outage("salleA", 60_000));
    }

    @Test
    void simulatedOutageDoesNotAffectOtherRooms() throws Exception {
        assertFalse(outage("salleB", 30_000));
        assertFalse(outage("cuisine", 30_000));
    }

    @Test
    void thermostatApproachesSetpointInBoundedStepsWithoutOvershoot() throws Exception {
        Object room = roomAt(22.0);
        setpoint(room, 22.3);
        assertEquals(22.2, nextTemperature(room), TOLERANCE);
        assertEquals(22.3, nextTemperature(room), TOLERANCE);
        assertEquals(22.3, nextTemperature(room), TOLERANCE);

        setpoint(room, 20.0);
        assertEquals(22.1, nextTemperature(room), TOLERANCE);
    }

    @Test
    void simulatedTemperatureStaysWithinConfiguredBounds() throws Exception {
        Object warm = roomAt(27.95);
        Object cool = roomAt(18.05);
        setpoint(warm, 35.0);
        setpoint(cool, 10.0);
        assertEquals(28.0, nextTemperature(warm), TOLERANCE);
        assertEquals(18.0, nextTemperature(cool), TOLERANCE);
    }

    private static Class<?> nestedClass(String name) {
        try {
            return Class.forName(SensorSimulator.class.getName() + "$" + name);
        } catch (ClassNotFoundException exception) {
            throw new AssertionError(exception);
        }
    }

    private static Method method(Class<?> type, String name, Class<?>... signature)
            throws ReflectiveOperationException {
        Method method = type.getDeclaredMethod(name, signature);
        method.setAccessible(true);
        return method;
    }

    private static boolean outage(String room, long elapsed) throws ReflectiveOperationException {
        return (boolean) method(SensorSimulator.class, "panneTemperatureSalleA", String.class, long.class)
                .invoke(null, room, elapsed);
    }

    private static Object roomAt(double temperature) throws ReflectiveOperationException {
        var constructor = ROOM.getDeclaredConstructor(String.class, double.class, int.class, boolean.class);
        constructor.setAccessible(true);
        return constructor.newInstance("salleA", temperature, 450, true);
    }

    private static void setpoint(Object room, double temperature) throws ReflectiveOperationException {
        method(ROOM, "definirConsigne", double.class).invoke(room, temperature);
    }

    private static double nextTemperature(Object room) throws ReflectiveOperationException {
        Object measurements = method(ROOM, "actualiser").invoke(room);
        var temperature = measurements.getClass().getDeclaredField("temperature");
        temperature.setAccessible(true);
        return temperature.getDouble(measurements);
    }
}
