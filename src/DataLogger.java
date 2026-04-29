import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDateTime;

class DataLogger {

    public static void log(String message) {

        try {
            FileWriter fw = new FileWriter("irrigation_log.txt", true);

            fw.write(LocalDateTime.now() + " : " + message + "\n");

            fw.close();

        } catch (IOException e) {
            System.out.println("Error writing log!");
        }
    }
}