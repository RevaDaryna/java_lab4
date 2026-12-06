package ua.kpi.comsys.vthreads;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.concurrent.CancellationException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReplicaSimulatorTest {

    @ParameterizedTest
    @CsvSource({
            "TEMPERATURE, -40, 85",
            "HUMIDITY, 0, 100",
            "PRESSURE, 900, 1100",
            "VOLTAGE, 3.0, 24.0"
    })
    void generatesValuesInAllowedRange(String metricType, double min, double max) {
        ReplicaSimulator simulator = new ReplicaSimulator(0, 0);
        SensorQuery query = new SensorQuery("DEV-IOT01", metricType);

        for (int i = 0; i < 100; i++) {
            double value = simulator.ping("Replica-A", query).metricValue();
            assertTrue(value >= min && value <= max, "value out of range: " + value);
        }
    }

    @Test
    void pingContainsDeviceAndReplica() {
        ReplicaSimulator simulator = new ReplicaSimulator(0, 0);

        SensorPing ping = simulator.ping("Replica-B", new SensorQuery("DEV-IOT01", "HUMIDITY"));

        assertEquals("DEV-IOT01", ping.deviceId());
        assertEquals("Replica-B", ping.replicaNode());
    }

    @Test
    void interruptedPingThrowsCancellationException() {
        ReplicaSimulator simulator = new ReplicaSimulator(1000, 1000);
        Thread.currentThread().interrupt();
        try {
            assertThrows(CancellationException.class,
                    () -> simulator.ping("Replica-A", new SensorQuery("DEV-IOT01", "VOLTAGE")));
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void rejectsInvalidDelayRange() {
        assertThrows(IllegalArgumentException.class, () -> new ReplicaSimulator(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> new ReplicaSimulator(20, 10));
    }
}
