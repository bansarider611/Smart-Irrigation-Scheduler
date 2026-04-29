import java.util.Scanner;

public class Main {

    public static void main(String[] args) {

        Scanner sc = new Scanner(System.in);

        System.out.print("Enter soil moisture (%): ");
        double moisture = sc.nextDouble();

        System.out.print("Enter temperature (C): ");
        double temperature = sc.nextDouble();

        System.out.print("Rain expected? (true/false): ");
        boolean rain = sc.nextBoolean();

        SensorData data = new SensorData(moisture, temperature, rain);
        Controller controller = new Controller();

        Scheduler scheduler = new Scheduler();
        scheduler.schedule(3);

        MonitorThread thread = new MonitorThread(data, controller);
        thread.start();

        sc.close();
    }
}
