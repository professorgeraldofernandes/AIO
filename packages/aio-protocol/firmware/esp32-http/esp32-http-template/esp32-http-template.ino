#include <WiFi.h>
#include <WebServer.h>

const char* WIFI_SSID = "SEU_WIFI";
const char* WIFI_PASS = "SUA_SENHA";
const char* DEVICE_ID = "ESP32_01";
const char* PIN_NAME = "GPIO34";
const int ADC_PIN = 34;
const int ADC_MAX = 4095;
const float VREF = 3.3f;

WebServer server(80);

void handleRead() {
  int adc = analogRead(ADC_PIN);
  unsigned long nowMs = millis();

  String json = "{";
  json += "\"device_id\":\"" + String(DEVICE_ID) + "\",";
  json += "\"hardware\":\"ESP32\",";
  json += "\"pin\":\"" + String(PIN_NAME) + "\",";
  json += "\"adc\":" + String(adc) + ",";
  json += "\"adc_max\":" + String(ADC_MAX) + ",";
  json += "\"vref\":" + String(VREF, 3) + ",";
  json += "\"timestamp\":" + String(nowMs);
  json += "}";

  server.send(200, "application/json", json);
}

void setup() {
  Serial.begin(115200);
  WiFi.begin(WIFI_SSID, WIFI_PASS);
  while (WiFi.status() != WL_CONNECTED) {
    delay(500);
  }
  analogReadResolution(12);
  server.on("/read", handleRead);
  server.begin();
}

void loop() {
  server.handleClient();
}
