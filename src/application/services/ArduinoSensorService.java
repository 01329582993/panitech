package application.services;

import application.models.SensorReading;
import com.fazecast.jSerialComm.SerialPort;
import java.util.Scanner;

public class ArduinoSensorService {

    private SerialPort serialPort;
    private Scanner scanner;

    public ArduinoSensorService(String portDescriptor) {
        serialPort = SerialPort.getCommPort(portDescriptor);
        serialPort.setBaudRate(9600); // match Arduino baud rate
        serialPort.openPort();
        scanner = new Scanner(serialPort.getInputStream());
    }

    public SensorReading readSensorData() {
        try {
            if (scanner.hasNextLine()) {
                String line = scanner.nextLine(); // Arduino should send comma-separated values
                // Example format: level,ph,turbidity,temp
                String[] parts = line.split(",");
                double level = Double.parseDouble(parts[0]);
                double ph = Double.parseDouble(parts[1]);
                double turbidity = Double.parseDouble(parts[2]);
                double temp = Double.parseDouble(parts[3]);
                return new SensorReading(level, ph, turbidity, temp);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    public void close() {
        scanner.close();
        serialPort.closePort();
    }
}
