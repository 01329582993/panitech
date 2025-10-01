package application.controllers;

import application.models.SensorReading;
import application.services.SensorSimulator;
import application.services.AlertService;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.layout.GridPane;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.FileWriter;
import java.io.IOException;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DashboardController {

    // Labels for sensor values
    @FXML private Label levelLabel;
    @FXML private Label phLabel;
    @FXML private Label turbidityLabel;
    @FXML private Label tempLabel;

    // Card boxes for colored indicators
    @FXML private VBox levelCard;
    @FXML private VBox phCard;
    @FXML private VBox turbidityCard;
    @FXML private VBox tempCard;

    // Conclusion labels + cards
    @FXML private Label qualityConclusionLabel;
    @FXML private Label levelConclusionLabel;
    @FXML private VBox qualityConclusionCard;
    @FXML private VBox levelConclusionCard;

    // Main chart and details button
    @FXML private LineChart<Number, Number> waterLevelChart;
    @FXML private Button moreDetailsButton;

    // Toggles
    @FXML private ToggleButton toggleSimulated;
    @FXML private ToggleButton darkLightToggle;

    // Menu items (File/Export)
    @FXML private MenuItem newFileItem;
    @FXML private MenuItem openFileItem;
    @FXML private MenuItem saveFileItem;
    @FXML private MenuItem exitItem;
    @FXML private MenuItem preferencesItem;

    private XYChart.Series<Number, Number> qualitySeries;
    private SensorSimulator simulator;

    private boolean useSimulated = true;
    private boolean darkMode = false;

    private static final int WINDOW_SECONDS = 60; // 1-minute sliding window
    private static final int UPDATE_INTERVAL_MS = 2000; // 2 seconds per update
    private DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");

    // Default thresholds
    private double minTemp = 22, maxTemp = 25;
    private double minPh = 6.5, maxPh = 7.5;
    private double minLevel = 45, maxLevel = 55;
    private double maxTurbidity = 1;

    // Buffer to keep all readings with timestamp
    private final List<TimedReading> readingBuffer = Collections.synchronizedList(new ArrayList<>());

    @FXML
    public void initialize() {
        simulator = new SensorSimulator();

        // --- Menu actions ---
        exitItem.setOnAction(e -> Platform.exit());

        // Export menu items
        newFileItem.setOnAction(e -> exportData("last-hour.csv", 3600));
        openFileItem.setOnAction(e -> exportData("last-24h.csv", 24*3600));
        saveFileItem.setOnAction(e -> exportData("last-week.csv", 7*24*3600));

        // Preferences menu: thresholds
        preferencesItem.setOnAction(e -> showThresholdConfigDialog());

        // --- Dark/Light toggle ---
        darkLightToggle.setOnAction(e -> toggleTheme());

        // Simulated toggle
        toggleSimulated.setSelected(true);
        toggleSimulated.setText("Simulated");
        toggleSimulated.setOnAction(e -> handleToggle());

        // Main water quality chart
        qualitySeries = new XYChart.Series<>();
        qualitySeries.setName("Water Quality");
        waterLevelChart.getData().add(qualitySeries);

        NumberAxis xAxis = (NumberAxis) waterLevelChart.getXAxis();
        xAxis.setLabel("Time");
        xAxis.setAutoRanging(false);

        long now = Instant.now().getEpochSecond();
        xAxis.setLowerBound(now);
        xAxis.setUpperBound(now + WINDOW_SECONDS);
        xAxis.setTickLabelFormatter(new NumberAxis.DefaultFormatter(xAxis) {
            @Override
            public String toString(Number object) {
                long epochSec = object.longValue();
                LocalTime time = Instant.ofEpochSecond(epochSec)
                        .atZone(ZoneId.systemDefault()).toLocalTime();
                return time.format(timeFormatter);
            }
        });

        NumberAxis yAxis = (NumberAxis) waterLevelChart.getYAxis();
        yAxis.setLabel("Water Quality (0-100)");
        yAxis.setLowerBound(0);
        yAxis.setUpperBound(100);

        // Start data feed
        startDataFeed(xAxis);

        // Button for detailed graphs
        moreDetailsButton.setOnAction(e -> openDetailedGraphs(xAxis));
    }

    private void handleToggle() {
        if (toggleSimulated.isSelected()) {
            useSimulated = true;
            toggleSimulated.setText("Simulated");
        } else {
            boolean arduinoAvailable = checkArduinoConnection();
            if (!arduinoAvailable) {
                toggleSimulated.setSelected(true); // revert
                useSimulated = true;
                toggleSimulated.setText("Simulated");
                showNoArduinoAlert();
            } else {
                useSimulated = false;
                toggleSimulated.setText("Real");
            }
        }
    }

    private boolean checkArduinoConnection() {
        // TODO: implement real port detection
        return false; // simulate no connection
    }

    private void showNoArduinoAlert() {
        Platform.runLater(() -> {
            Alert alert =
                    new Alert(Alert.AlertType.WARNING);
            alert.setTitle("Arduino Not Found");
            alert.setHeaderText(null);
            alert.setContentText("No Arduino detected. Staying in simulated mode.");
            alert.showAndWait();
        });
    }

    private void startDataFeed(NumberAxis xAxis) {
        Timer timer = new Timer(true);
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                SensorReading reading = useSimulated ? simulator.generateReading() : getRealReading();
                double wqi = simulator.computeWaterQuality(reading);
                long currentEpoch = Instant.now().getEpochSecond();

                // Add to buffer
                readingBuffer.add(new TimedReading(currentEpoch, reading));

                Platform.runLater(() -> {
                    levelLabel.setText(String.format("%.2f", reading.getLevel()));
                    phLabel.setText(String.format("%.2f", reading.getPh()));
                    turbidityLabel.setText(String.format("%.2f", reading.getTurbidity()));
                    tempLabel.setText(String.format("%.2f", reading.getTemperature()));

                    updateCardColor(levelCard, reading.getLevel(), minLevel, maxLevel);
                    updateCardColor(phCard, reading.getPh(), minPh, maxPh);
                    updateCardColor(turbidityCard, reading.getTurbidity(), 0, maxTurbidity);
                    updateCardColor(tempCard, reading.getTemperature(), minTemp, maxTemp);

                    // Update conclusions
                    updateQualityConclusion(wqi);
                    updateLevelConclusion(reading.getLevel());

                    checkThresholds(reading);

                    qualitySeries.getData().add(new XYChart.Data<>(currentEpoch, wqi));

                    if (currentEpoch > xAxis.getLowerBound() + WINDOW_SECONDS) {
                        xAxis.setLowerBound(currentEpoch - WINDOW_SECONDS);
                        xAxis.setUpperBound(currentEpoch);
                    }

                    while (!qualitySeries.getData().isEmpty() &&
                            qualitySeries.getData().get(0).getXValue().longValue() < xAxis.getLowerBound()) {
                        qualitySeries.getData().remove(0);
                    }
                });
            }
        }, 0, UPDATE_INTERVAL_MS);
    }

    private void updateQualityConclusion(double wqi) {
        String text;
        String color;

        if (wqi >= 92) { text = "Excellent"; color = "lightgreen"; }
        else if (wqi >= 80) { text = "Good"; color = "palegreen"; }
        else if (wqi >= 75) { text = "Moderate"; color = "khaki"; }
        else if (wqi >= 65) { text = "Poor"; color = "orange"; }
        else { text = "Very Bad"; color = "tomato"; }

        qualityConclusionLabel.setText(text);
        qualityConclusionCard.setStyle("-fx-background-color: " + color + "; -fx-padding: 20px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
    }

    private void updateLevelConclusion(double level) {
        String text;
        String color;

        if (level < minLevel * 0.5) { text = "Empty"; color = "tomato"; }
        else if (level < minLevel) { text = "Low"; color = "orange"; }
        else if (level <= maxLevel) { text = "Normal"; color = "lightgreen"; }
        else if (level <= maxLevel * 1.2) { text = "High"; color = "khaki"; }
        else { text = "Overflow"; color = "red"; }

        levelConclusionLabel.setText(text);
        levelConclusionCard.setStyle("-fx-background-color: " + color + "; -fx-padding: 20px; -fx-border-radius: 8px; -fx-background-radius: 8px;");
    }

    private void checkThresholds(SensorReading r) {
        if (r.getLevel() < minLevel || r.getLevel() > maxLevel) {
            AlertService.sendAlert("Water Level", r.getLevel(),
                    "Maintain reservoir level within " + minLevel + "–" + maxLevel + " cm.",
                    "+123456789", "recipient@gmail.com");
        }
        if (r.getPh() < minPh || r.getPh() > maxPh) {
            AlertService.sendAlert("pH", r.getPh(),
                    "Keep water between " + minPh + "–" + maxPh,
                    "+123456789", "recipient@gmail.com");
        }
        if (r.getTurbidity() > maxTurbidity) {
            AlertService.sendAlert("Turbidity", r.getTurbidity(),
                    "Turbidity above " + maxTurbidity + " detected.",
                    "+123456789", "recipient@gmail.com");
        }
        if (r.getTemperature() < minTemp || r.getTemperature() > maxTemp) {
            AlertService.sendAlert("Temperature", r.getTemperature(),
                    "Temperature out of " + minTemp + "–" + maxTemp + " °C range.",
                    "+123456789", "recipient@gmail.com");
        }
    }

    private void openDetailedGraphs(NumberAxis mainXAxis) {
        Stage stage = new Stage();
        stage.setTitle("Detailed Sensor Graphs");

        VBox root = new VBox(15);
        root.setPadding(new javafx.geometry.Insets(10));

        LineChart<Number, Number> levelChart = createSlidingChart("Water Level (cm)", 0, 100, mainXAxis);
        LineChart<Number, Number> phChart = createSlidingChart("pH", 5, 9, mainXAxis);
        LineChart<Number, Number> turbChart = createSlidingChart("Turbidity (NTU)", 0, 5, mainXAxis);
        LineChart<Number, Number> tempChart = createSlidingChart("Temperature (°C)", 15, 35, mainXAxis);

        root.getChildren().addAll(levelChart, phChart, turbChart, tempChart);

        Scene scene = new Scene(root, 800, 1000);
        stage.setScene(scene);
        stage.show();

        // --- Add series for each chart ---
        XYChart.Series<Number, Number> levelSeries = new XYChart.Series<>();
        XYChart.Series<Number, Number> phSeries = new XYChart.Series<>();
        XYChart.Series<Number, Number> turbSeries = new XYChart.Series<>();
        XYChart.Series<Number, Number> tempSeries = new XYChart.Series<>();

        levelChart.getData().add(levelSeries);
        phChart.getData().add(phSeries);
        turbChart.getData().add(turbSeries);
        tempChart.getData().add(tempSeries);

        // --- Start timer to feed data ---
        Timer detailTimer = new Timer(true);
        detailTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                SensorReading reading = useSimulated ? simulator.generateReading() : getRealReading();
                long currentEpoch = Instant.now().getEpochSecond();

                Platform.runLater(() -> {
                    levelSeries.getData().add(new XYChart.Data<>(currentEpoch, reading.getLevel()));
                    phSeries.getData().add(new XYChart.Data<>(currentEpoch, reading.getPh()));
                    turbSeries.getData().add(new XYChart.Data<>(currentEpoch, reading.getTurbidity()));
                    tempSeries.getData().add(new XYChart.Data<>(currentEpoch, reading.getTemperature()));

                    // Slide window + remove old points
                    slideXAxis(levelChart, currentEpoch);
                    slideXAxis(phChart, currentEpoch);
                    slideXAxis(turbChart, currentEpoch);
                    slideXAxis(tempChart, currentEpoch);

                    removeOldPoints(levelSeries, currentEpoch);
                    removeOldPoints(phSeries, currentEpoch);
                    removeOldPoints(turbSeries, currentEpoch);
                    removeOldPoints(tempSeries, currentEpoch);
                });
            }
        }, 0, UPDATE_INTERVAL_MS);
    }

    private LineChart<Number, Number> createSlidingChart(String title, double yMin, double yMax, NumberAxis referenceXAxis) {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Time");
        xAxis.setAutoRanging(false);
        xAxis.setLowerBound(referenceXAxis.getLowerBound());
        xAxis.setUpperBound(referenceXAxis.getUpperBound());
        xAxis.setTickLabelFormatter(referenceXAxis.getTickLabelFormatter());

        NumberAxis yAxis = new NumberAxis(yMin, yMax, (yMax-yMin)/10);
        yAxis.setLabel(title);

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setCreateSymbols(false);
        chart.setPrefHeight(200);
        chart.setPrefWidth(750);

        return chart;
    }

    private void updateCardColor(VBox card, double value, double minGood, double maxGood) {
        double ratio;
        if (value < minGood) ratio = 0;
        else if (value > maxGood) ratio = 1;
        else ratio = (value - minGood) / (maxGood - minGood);

        int r = (int) (255 * ratio);
        int g = (int) (255 * (1 - ratio));
        card.setStyle(String.format(
                "-fx-background-color: rgb(%d,%d,0); -fx-padding: 20px; -fx-border-radius: 8px; -fx-background-radius: 8px;",
                r, g));
    }

    // Export data with timestamp filtering
    private void exportData(String defaultName, int secondsBack) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setInitialFileName(defaultName);
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV Files", "*.csv"));
        Stage stage = new Stage();
        java.io.File file = fileChooser.showSaveDialog(stage);

        if (file != null) {
            long cutoff = Instant.now().getEpochSecond() - secondsBack;

            try (FileWriter writer = new FileWriter(file)) {
                writer.write("timestamp,level,ph,turbidity,temp\n");

                synchronized (readingBuffer) {
                    for (TimedReading tr : readingBuffer) {
                        if (tr.timestamp >= cutoff) {
                            writer.write(tr.timestamp + "," +
                                    tr.reading.getLevel() + "," +
                                    tr.reading.getPh() + "," +
                                    tr.reading.getTurbidity() + "," +
                                    tr.reading.getTemperature() + "\n");
                        }
                    }
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // --- Threshold config dialog ---
    private void showThresholdConfigDialog() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Configure Thresholds");
        dialog.setHeaderText("Set water quality thresholds");

        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        TextField tempMinField = new TextField(String.valueOf(minTemp));
        TextField tempMaxField = new TextField(String.valueOf(maxTemp));
        TextField phMinField = new TextField(String.valueOf(minPh));
        TextField phMaxField = new TextField(String.valueOf(maxPh));
        TextField turbidityMaxField = new TextField(String.valueOf(maxTurbidity));
        TextField levelMinField = new TextField(String.valueOf(minLevel));
        TextField levelMaxField = new TextField(String.valueOf(maxLevel));

        grid.add(new Label("Temperature Min (°C):"), 0, 0);
        grid.add(tempMinField, 1, 0);
        grid.add(new Label("Temperature Max (°C):"), 0, 1);
        grid.add(tempMaxField, 1, 1);

        grid.add(new Label("pH Min:"), 0, 2);
        grid.add(phMinField, 1, 2);
        grid.add(new Label("pH Max:"), 0, 3);
        grid.add(phMaxField, 1, 3);

        grid.add(new Label("Turbidity Max (NTU):"), 0, 4);
        grid.add(turbidityMaxField, 1, 4);

        grid.add(new Label("Water Level Min (cm):"), 0, 5);
        grid.add(levelMinField, 1, 5);
        grid.add(new Label("Water Level Max (cm):"), 0, 6);
        grid.add(levelMaxField, 1, 6);

        dialog.getDialogPane().setContent(grid);
        Platform.runLater(tempMinField::requestFocus);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == ButtonType.OK) {
                try {
                    minTemp = Double.parseDouble(tempMinField.getText());
                    maxTemp = Double.parseDouble(tempMaxField.getText());
                    minPh = Double.parseDouble(phMinField.getText());
                    maxPh = Double.parseDouble(phMaxField.getText());
                    maxTurbidity = Double.parseDouble(turbidityMaxField.getText());
                    minLevel = Double.parseDouble(levelMinField.getText());
                    maxLevel = Double.parseDouble(levelMaxField.getText());
                } catch (NumberFormatException ex) {
                    Alert alert = new Alert(Alert.AlertType.ERROR, "Invalid input! Please enter numbers only.");
                    alert.showAndWait();
                }
            }
            return null;
        });

        dialog.showAndWait();
    }

    private void toggleTheme() {
        Stage stage = (Stage) waterLevelChart.getScene().getWindow();
        Scene scene = stage.getScene();
        scene.getStylesheets().clear();

        if (darkMode) {
            scene.getStylesheets().add(getClass().getResource("/css/light.css").toExternalForm());
            darkMode = false;
        } else {
            scene.getStylesheets().add(getClass().getResource("/css/dark.css").toExternalForm());
            darkMode = true;
        }
    }

    private SensorReading getRealReading() {
        return simulator.generateReading(); // TODO: Replace with actual Arduino
    }

    // --- Sliding window helpers ---
    private void slideXAxis(LineChart<Number, Number> chart, long currentEpoch) {
        NumberAxis xAxis = (NumberAxis) chart.getXAxis();
        if (currentEpoch > xAxis.getLowerBound() + WINDOW_SECONDS) {
            xAxis.setLowerBound(currentEpoch - WINDOW_SECONDS);
            xAxis.setUpperBound(currentEpoch);
        }
    }

    private void removeOldPoints(XYChart.Series<Number, Number> series, long currentEpoch) {
        while (!series.getData().isEmpty() &&
                series.getData().get(0).getXValue().longValue() < currentEpoch - WINDOW_SECONDS) {
            series.getData().remove(0);
        }
    }

    // --- Helper inner class for timestamped readings ---
    private static class TimedReading {
        long timestamp;
        SensorReading reading;
        TimedReading(long timestamp, SensorReading reading) {
            this.timestamp = timestamp;
            this.reading = reading;
        }
    }
}
