/*
  AIO Bluetooth Bridge Template for ESP8266
  O ESP8266 nao tem Bluetooth nativo.
  Use um HC-05 ou HC-06 como ponte serial Bluetooth externa.

  Ligações sugeridas:
  - HC-05 TX -> GPIO12
  - HC-05 RX <- GPIO14 (via divisor)
  - GND -> GND
  - VCC -> 5V ou 3V3 conforme o modulo usado

  Protocolo esperado pelo App 1:
  - READ
  - READ A0
  - PIN A0
  - PING
*/

#include <SoftwareSerial.h>

constexpr uint8_t BT_RX_PIN = 12;  // GPIO12
constexpr uint8_t BT_TX_PIN = 14;  // GPIO14
SoftwareSerial btPort(BT_RX_PIN, BT_TX_PIN);

const long USB_DEBUG_BAUD = 115200;
const long BT_BAUD = 9600;
const char* DEVICE_ID = "ESP8266_01";
const int ADC_MAX = 1023;
const float VREF = 3.3f;
String selectedPinName = "A0";

void sendPacket() {
  int adc = analogRead(A0);

  btPort.print("{");
  btPort.print("\"device_id\":\"");
  btPort.print(DEVICE_ID);
  btPort.print("\",");
  btPort.print("\"hardware\":\"ESP8266\",");
  btPort.print("\"pin\":\"A0\",");
  btPort.print("\"adc\":");
  btPort.print(adc);
  btPort.print(",");
  btPort.print("\"adc_max\":");
  btPort.print(ADC_MAX);
  btPort.print(",");
  btPort.print("\"vref\":");
  btPort.print(VREF, 3);
  btPort.print(",");
  btPort.print("\"status\":\"OK\"");
  btPort.println("}");
}

void sendReady() {
  btPort.print("{");
  btPort.print("\"device_id\":\"");
  btPort.print(DEVICE_ID);
  btPort.print("\",");
  btPort.print("\"hardware\":\"ESP8266\",");
  btPort.print("\"pin\":\"A0\",");
  btPort.print("\"adc\":0,");
  btPort.print("\"adc_max\":");
  btPort.print(ADC_MAX);
  btPort.print(",");
  btPort.print("\"vref\":");
  btPort.print(VREF, 3);
  btPort.print(",");
  btPort.print("\"status\":\"READY\"");
  btPort.println("}");
}

void sendError(const char* message) {
  btPort.print("{");
  btPort.print("\"device_id\":\"");
  btPort.print(DEVICE_ID);
  btPort.print("\",");
  btPort.print("\"hardware\":\"ESP8266\",");
  btPort.print("\"pin\":\"A0\",");
  btPort.print("\"adc\":0,");
  btPort.print("\"adc_max\":");
  btPort.print(ADC_MAX);
  btPort.print(",");
  btPort.print("\"vref\":");
  btPort.print(VREF, 3);
  btPort.print(",");
  btPort.print("\"status\":\"");
  btPort.print(message);
  btPort.println("\"}");
}

void handleCommand(String command) {
  command.trim();

  if (command == "PING") {
    sendReady();
    return;
  }

  if (command == "READ" || command == "READ A0" || command == "PIN A0") {
    sendPacket();
    return;
  }

  sendError("COMANDO_INVALIDO");
}

void setup() {
  Serial.begin(USB_DEBUG_BAUD);
  btPort.begin(BT_BAUD);
  delay(300);
}

void loop() {
  if (btPort.available()) {
    String command = btPort.readStringUntil('\n');
    command.trim();
    if (command.length() > 0) {
      handleCommand(command);
    }
  }
}
