class Scheduler {
    public void schedule(int seconds) {
        try {
            Thread.sleep(seconds * 1000);
        } catch (Exception e) {
            System.out.println("Scheduler error");
        }
    }
}