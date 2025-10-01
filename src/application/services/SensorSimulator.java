package application.services;

import application.models.SensorReading;

import java.util.Random;

public class SensorSimulator {

    private Random random = new Random();
    private double baseLevel = 50; // Mostly constant water level

    public SensorReading generateReading() {
        // Water level mostly constant ±1 cm
        double level = baseLevel + random.nextGaussian() * 1.0;

        // Logical ranges for other readings
        double ph = 6.8 + random.nextGaussian() * 0.3;        // 6.5–7.2
        double turbidity = 0.5 + random.nextGaussian() * 0.5; // 0–2 NTU
        if (turbidity < 0) turbidity = 0;

        double temp = 23 + random.nextGaussian() * 2;         // 21–25°C

        return new SensorReading(level, ph, turbidity, temp);
    }

    // Compute Water Quality Index
    public double computeWaterQuality(SensorReading reading) {
        double phScore = Math.abs(reading.getPh() - 7) * 10;
        double turbScore = reading.getTurbidity() * 2;
        double tempScore = Math.abs(reading.getTemperature() - 25) * 2;

        double wqi = 100 - (phScore + turbScore + tempScore);
        if (wqi < 0) wqi = 0;
        if (wqi > 100) wqi = 100;
        return wqi;
    }
}
