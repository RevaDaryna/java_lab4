package ua.kpi.comsys.vthreads;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SensorQueryValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"DEV-IOT01", "DEV-SENSOR99", "DEV-ABCD", "DEV-12345678"})
    void acceptsValidDeviceIds(String deviceId) {
        assertDoesNotThrow(() -> SensorQueryValidator.validate(new SensorQuery(deviceId, "TEMPERATURE")));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"DEV-ABC", "DEV-123456789", "dev-IOT01", "DEV-iot01", "DEV_IOT01", "XDEV-IOT01", "DEV-IOT01 "})
    void rejectsInvalidDeviceIds(String deviceId) {
        assertThrows(IllegalArgumentException.class,
                () -> SensorQueryValidator.validate(new SensorQuery(deviceId, "TEMPERATURE")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"TEMPERATURE", "HUMIDITY", "PRESSURE", "VOLTAGE"})
    void acceptsValidMetricTypes(String metricType) {
        assertDoesNotThrow(() -> SensorQueryValidator.validate(new SensorQuery("DEV-IOT01", metricType)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"temperature", "WIND", "VOLTAGE "})
    void rejectsInvalidMetricTypes(String metricType) {
        assertThrows(IllegalArgumentException.class,
                () -> SensorQueryValidator.validate(new SensorQuery("DEV-IOT01", metricType)));
    }

    @Test
    void rejectsNullQuery() {
        assertThrows(IllegalArgumentException.class, () -> SensorQueryValidator.validate(null));
    }
}
