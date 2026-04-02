#include <ESP8266WiFi.h>
#include <ESP8266WebServer.h>

const char* WIFI_SSID = "SEU_WIFI";
const char* WIFI_PASS = "SUA_SENHA";
const char* DEVICE_ID = "ESP8266_01";
const int ADC_MAX = 1023;
const float VREF = 3.3f;

ESP8266WebServer server(80);

void handleRead() {
  int adc = analogRead(A0);
  unsigned long nowMs = millis();

  String json = "{";
  json += "\"device_id\":\"" + String(DEVICE_ID) + "\",";
  json += "\"hardware\":\"ESP8266\",";
  json += "\"pin\":\"A0\",";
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
  server.on("/read", handleRead);
  server.begin();
}

void loop() {
  server.handleClient();
}
