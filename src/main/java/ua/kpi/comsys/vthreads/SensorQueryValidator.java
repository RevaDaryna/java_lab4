package ua.kpi.comsys.vthreads;

import java.util.Set;
import java.util.regex.Pattern;

final class SensorQueryValidator {

    private static final Pattern DEVICE_ID_PATTERN = Pattern.compile("DEV-[A-Z0-9]{4,8}");
    private static final Set<String> METRIC_TYPES =
            Set.of("TEMPERATURE", "HUMIDITY", "PRESSURE", "VOLTAGE");

    private SensorQueryValidator() {
    }

    static void validate(SensorQuery query) {
        if (query == null) {
            throw new IllegalArgumentException("query cannot be null");
        }
        String deviceId = query.deviceId();
        if (deviceId == null || !DEVICE_ID_PATTERN.matcher(deviceId).matches()) {
            throw new IllegalArgumentException("Invalid deviceId: " + deviceId);
        }
        String metricType = query.metricType();
        if (metricType == null || !METRIC_TYPES.contains(metricType)) {
            throw new IllegalArgumentException("Invalid metricType: " + metricType);
        }
    }
}
