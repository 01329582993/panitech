package application.models;

public class SensorReading {

    private double level;
    private double ph;
    private double turbidity;
    private double temperature;

    public SensorReading(double level, double ph, double turbidity, double temperature) {
        this.level = level;
        this.ph = ph;
        this.turbidity = turbidity;
        this.temperature = temperature;
    }

    public double getLevel() { return level; }
    public double getPh() { return ph; }
    public double getTurbidity() { return turbidity; }
    public double getTemperature() { return temperature; }
}
