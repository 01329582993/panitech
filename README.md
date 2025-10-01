
<img width="248" height="406" alt="iut_logo"  src="https://github.com/user-attachments/assets/01531aa5-bdfb-49a7-a5cf-b135835c33f4" class = "center"/><br> </br>

# PaniTech – Smart Water Level and Quality Monitoring System

## Project Overview

PaniTech is an IoT-based water monitoring system designed to track **water level, quality, temperature, and pH** in real-time. The system provides alerts for unsafe conditions, helping ensure water safety and availability.

---

## Motivation

Water is a critical resource, and monitoring its safety and availability is essential. This project aims to **automate water quality and level monitoring** to prevent emergencies, reduce human error, and provide timely notifications for action.


## Tools & Technologies

* **Hardware:** Sensors for water level, temperature, pH, microcontroller (e.g., Arduino/Raspberry Pi)
* **Software:** Python, Arduino IDE, or any IoT platform for data collection and processing
* **Alternative Tools:** NodeMCU, ESP32, MATLAB for simulation
* **Dependencies:** Sensor libraries, MQTT/HTTP APIs for communication

---


## Installation

1. Clone the repository:

   ```bash
   git clone https://github.com/01329582993/PaniTech.git
   ```

2. Connect sensors and configure the microcontroller according to 

---

## Team Members & Contributions

| Name     | Student ID | Contribution                       |
| -------- | ---------- | ---------------------------------- |
| Member 1 | 220041158  | Project coordination, backend code |
| Member 2 | 220041159  | Sensor integration, hardware setup |
| Member 3 | 220041167  | Dashboard design, documentation    |

# Application Use Cases

## 🎨 Toggle Theme

The application provides a **theme toggle** feature, allowing users to switch between:

- **Dark Mode** – optimized for low-light environments with a black background and high-contrast text.  
- **Light Mode** – optimized for bright environments with a clean background and colorful highlights.  

### Screenshots

**Dark Mode**

![WhatsApp Image 2025-10-01 at 21 39 19_a4f1a0c2](https://github.com/user-attachments/assets/57efa211-cac7-449d-9e12-2fa2b8754bde)


**Light Mode**

![WhatsApp Image 2025-10-01 at 21 39 19_15078246](https://github.com/user-attachments/assets/863f4db0-ffbb-40a4-a6a1-c17da99df87d)



## ⚡ Simulation vs Real Mode

The application supports **two modes of operation**:

- **Simulation Mode**  
  Generates **random sensor readings** for testing and demonstration purposes.  
  Useful when hardware is not connected.  

- **Real Mode**  
  Connects to an **Arduino via the available COM port**.  
  - If the Arduino is detected, real-time readings are displayed.  
  - If no Arduino is found, a **notification** is shown: *"No Arduino port found."*  

### Screenshots

**Simulation Mode**

![WhatsApp Image 2025-10-01 at 21 39 19_d68db7fa](https://github.com/user-attachments/assets/c1a958ca-bbf7-4d7f-ad5f-5f1494ca2691)


**Real Mode (Arduino Connected)**

![WhatsApp Image 2025-10-01 at 21 51 51_fc75ef41](https://github.com/user-attachments/assets/9599831f-1f7c-4f2e-bbd5-f7b3c71e3748)


**No Arduino Found**

![WhatsApp Image 2025-10-01 at 21 54 51_8f2dbc57](https://github.com/user-attachments/assets/2d74acd2-76a7-4883-8dde-5b71b603b534)


# 🛠️ Arduino Sensor Serial Interface (Proposed)

This Arduino code provides a **proposed structure** for reading water quality and level sensors, and sending their measurements over the **serial interface** to a connected Java application.  

> **Note**: This code is **not obligatory**. It is a suggested reference for real hardware setup.  
> The **order and naming of the serial output must be preserved** (`TEMP`, `TURB`, `PH`, `LEVEL`) to ensure compatibility with the existing Java parser and alert system.

---

## 📟 Supported Sensors (Proposed)

| Sensor        | Pin       | Output Type       |
|---------------|----------|-------------------|
| Temperature   | Digital 3 | °C (numeric)      |
| Turbidity     | A0       | NTU (numeric)     |
| pH            | A1       | pH value (numeric)|
| Water Level   | A2       | Percentage (0–100%)|

- The specific sensor models are **left to the implementer’s choice**.  
- This code assumes:
  - **Analog sensors** for turbidity, pH, and water level.  
  - A **DS18B20** for temperature.  

---

## 💻 Arduino Code (Proposed)

```cpp
#include <OneWire.h>
#include <DallasTemperature.h>

// ----- Pins -----
#define ONE_WIRE_BUS 3       // DS18B20 Temperature
#define TURBIDITY_PIN A0     // Analog
#define PH_PIN       A1      // Analog
#define LEVEL_PIN    A2      // Analog (numeric water level sensor)

// ----- Temperature Setup -----
OneWire oneWire(ONE_WIRE_BUS);
DallasTemperature sensors(&oneWire);

void setup() {
  Serial.begin(9600);
  sensors.begin();
}

void loop() {
  // Read Temperature
  sensors.requestTemperatures();
  float temperature = sensors.getTempCByIndex(0);

  // Read Turbidity
  int turbRaw = analogRead(TURBIDITY_PIN);
  float turbidity = map(turbRaw, 0, 1023, 0, 500) / 100.0; // Example 0–5 NTU

  // Read pH
  int phRaw = analogRead(PH_PIN);
  float voltage = phRaw * (5.0 / 1023.0);
  float phValue = 3.5 * voltage; // Example calibration

  // Read Water Level (0–100%)
  int levelRaw = analogRead(LEVEL_PIN);
  float waterLevel = map(levelRaw, 0, 1023, 0, 100);

  // Send all readings via Serial (comma-separated)
  Serial.print("TEMP:"); Serial.print(temperature); Serial.print(",");
  Serial.print("TURB:"); Serial.print(turbidity); Serial.print(",");
  Serial.print("PH:"); Serial.print(phValue); Serial.print(",");
  Serial.print("LEVEL:"); Serial.println(waterLevel);

  delay(2000); // 2 sec interval
}

```
<br> </br>
🔗 Serial Output Format
The order and labels must be preserved for the Java alert system to parse readings correctly:

ruby
Copy code
TEMP:<value>,TURB:<value>,PH:<value>,LEVEL:<value>
Example
pgsql
Copy code
TEMP:24.5,TURB:1.23,PH:7.2,LEVEL:75
📌 Notes
Replace pin assignments and calibration formulas according to your hardware.

Water Level can be measured with any analog sensor; the output is normalized to 0–100%.

The serial output interval is currently set to 2 seconds (delay(2000)), but can be adjusted.

If no Arduino is connected, or sensors are not physically present, the Java application will fall back to simulated or default values and will not trigger real alerts.


## 📊 More Details – Individual Sensor Charts

The **More Details** button allows users to view **dedicated charts** for each sensor reading.  
This feature is designed for deeper analysis of sensor data beyond the main dashboard summary.

### Supported Sensor Charts
When expanded, the following charts are displayed individually:

- 🌡️ **Temperature (°C)** – Tracks real-time changes in water temperature.  
- 💧 **Turbidity (NTU)** – Shows water clarity levels over time.  
- ⚗️ **pH Value** – Displays the acidity/alkalinity of the water.  
- 📈 **Water Level (%)** – Monitors water volume or height in the container/tank.  

### Usage
1. On the main dashboard, click **More Details**.  
2. A new view opens showing **separate line charts** for each sensor.  
3. Data updates in real-time (Simulation or Real Mode depending on toggle).  

### Screenshots

**Main Dashboard → More Details Button**

![WhatsApp Image 2025-10-01 at 21 40 36_049af0ea](https://github.com/user-attachments/assets/0124039b-7f1b-464b-a22d-ec64f7702a01)


## 📂 Data Export

The application provides built-in **export options** to download historical sensor readings in **CSV format** for further analysis.

### Available Export Options
- ⏱️ **Last Hour** – Exports sensor data collected in the past 60 minutes.  
- 📅 **Last 24 Hours** – Exports sensor data collected in the past day.  
- 📊 **Last Week** – Exports sensor data collected in the past 7 days.  

### Export Format
Data is exported as a **CSV file** with the following structure:

| Timestamp           | Temperature (°C) | Turbidity (NTU) | pH | Water Level (%) |
|---------------------|------------------|-----------------|----|-----------------|
| 2025-09-30 10:15:00 | 24.5             | 1.23            | 7.2| 75              |
| 2025-09-30 10:17:00 | 24.6             | 1.19            | 7.3| 74              |

**CSV Output Example:**
Timestamp,Temperature,Turbidity,pH,WaterLevel
2025-09-30 10:15:00,24.5,1.23,7.2,75
2025-09-30 10:17:00,24.6,1.19,7.3,74

markdown
Copy code

### Usage
1. Navigate to the **File** menu in the top menu bar.  
2. Select one of the export options:  
   - *Export Last Hour Data*  
   - *Export Last 24 Hours Data*  
   - *Export Last Week Data*  
3. The application generates a **CSV file** and saves it to the chosen location.  

### Screenshots

**Export Menu**

![WhatsApp Image 2025-10-01 at 21 58 19_48798bde](https://github.com/user-attachments/assets/840bae09-2bc2-4962-92ae-658146ba72df)


**Sample CSV in Excel**

![WhatsApp Image 2025-10-01 at 22 01 11_d7c7eb82](https://github.com/user-attachments/assets/c3d26249-5dab-42ba-8bde-07a6352151a9)




### ✏️ Edit Features

- **Threshold Editing**  
  - Users can directly modify threshold values for each sensor.  
  - Changes to thresholds are immediately reflected in the monitoring dashboard.  

- **Undo/Redo Support**  
  - Supports undo and redo actions for threshold changes.
- **Preferences**  
  - A preferences panel is available where users can configure global or sensor-specific threshold values.  
  - These preferences are saved and loaded automatically when the application restarts.  

**Screenshot – Preferences Panel**

![WhatsApp Image 2025-10-01 at 21 56 04_e3d11813](https://github.com/user-attachments/assets/e2131ca0-9778-4d10-bd7b-141c1b5cf739)




## 📧 Alerts – Email & SMS Notifications

The application sends **real-time alerts** when any sensor reading exceeds the configured thresholds.  
Alerts are sent via **Email** and **SMS**, ensuring timely notification for critical changes in water quality or level.

### Features
- **Email Alerts** – Sends detailed sensor readings to the registered email address.  
- **SMS Alerts** – Sends concise alerts to the registered phone number.  
- Notifications trigger **only when thresholds are exceeded**.  

### Screenshots

**Email Alert Example**

![WhatsApp Image 2025-10-01 at 21 57 50_35e340ba](https://github.com/user-attachments/assets/287ad055-b551-4bc5-8211-8f1e40a69dc1)


**SMS Alert Example**

![WhatsApp Image 2025-10-01 at 22 07 40_fc2c26a4](https://github.com/user-attachments/assets/b7541e37-0c72-47bf-80d2-aefe53bdec59)


