CREATE DATABASE IF NOT EXISTS smart_irrigation;

USE smart_irrigation;

CREATE TABLE IF NOT EXISTS irrigation_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    log_time DATETIME NOT NULL,
    moisture DOUBLE NOT NULL,
    temperature DOUBLE NOT NULL,
    rain_expected BOOLEAN NOT NULL,
    decision VARCHAR(255) NOT NULL,
    pump_status VARCHAR(50) NOT NULL,
    mode VARCHAR(50) NOT NULL
);
