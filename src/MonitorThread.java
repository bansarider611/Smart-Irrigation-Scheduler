class MonitorThread extends Thread {

    interface MonitorListener {
        void onUpdate(SensorData data, String result);
        void onStop();
    }

    private SensorData data;
    private final Controller controller;
    private final MonitorListener listener;
    private volatile boolean running = true;

    public MonitorThread(SensorData data, Controller controller) {
        this(data, controller, null);
    }

    public MonitorThread(SensorData data, Controller controller, MonitorListener listener) {
        this.data = data;
        this.controller = controller;
        this.listener = listener;
    }

    public void stopThread() {
        running = false;
        interrupt();
    }

    @Override
    public void run() {
        try {
            while (running && !isInterrupted()) {
                String result = controller.getDecision(data);
                System.out.println(result);
                DataLogger.log(result);

                if (listener != null) {
                    listener.onUpdate(data, result);
                }

                data = new SensorData(
                    Math.max(0, data.getMoisture() - 1),
                    data.getTemperature() + 0.5,
                    data.isRainExpected()
                );

                Thread.sleep(3000);
            }
        } catch (InterruptedException e) {
            interrupt();
        } finally {
            if (listener != null) {
                listener.onStop();
            }
        }
    }
}
