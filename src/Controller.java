class Controller {

    private double threshold = 30;

    public void setThreshold(double threshold) {
        this.threshold = threshold;
    }

    public String getDecision(SensorData data) {

        if (data.isRainExpected()) {
            return "Rain expected -> Skip irrigation";
        } else if (data.getMoisture() < threshold) {

            if (data.getTemperature() > 35) {
                return "High temperature -> Increase watering";
            } else {
                return "Soil dry -> Start irrigation";
            }

        } else {
            return "Moisture sufficient -> No irrigation";
        }
    }
}
