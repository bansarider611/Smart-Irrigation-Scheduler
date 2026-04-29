class SensorData {
    private double moisture;
    private double temperature;
    private boolean rainExpected;

    public SensorData(double moisture, double temperature, boolean rainExpected) {
        this.moisture = moisture;
        this.temperature = temperature;
        this.rainExpected = rainExpected;
    }

    public double getMoisture() { return moisture; }
    public double getTemperature() { return temperature; }
    public boolean isRainExpected() { return rainExpected; }
}