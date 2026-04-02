/*
  AIO Bluetooth Classic Template for ESP32
  Usa BluetoothSerial nativo (SPP).

  Pinos analógicos recomendados: GPIO32, GPIO33, GPIO34, GPIO35, GPIO36, GPIO39
  Preferir ADC1 quando houver Wi-Fi em outras partes do projeto.

  Protocolo esperado pelo App 1:
  - READ
  - READ GPIO34
  - PIN GPIO34
  - PING
*/

#include <BluetoothSerial.h>

#if !defined(CONFIG_BT_ENABLED) || !defined(CONFIG_BLUEDROID_ENABLED)
#error Bluetooth Classic nao esta habilitado neste build do ESP32.
#endif

BluetoothSerial SerialBT;

const char* BLUETOOTH_NAME = "AIO_ESP32";
const char* DEVICE_ID = "ESP32_01";
const int ADC_MAX = 4095;
const float VREF = 3.3f;
String selectedPinName = "GPIO34";
int selectedPin = 34;

bool resolveAnalogPin(String pinName, int &pinValue) {
  pinName.trim();
  pinName.toUpperCase();

  if (pinName == "GPIO32") { pinValue = 32; return true; }
  if (pinName == "GPIO33") { pinValue = 33; return true; }
  if (pinName == "GPIO34") { pinValue = 34; return true; }
  if (pinName == "GPIO35") { pinValue = 35; return true; }
  if (pinName == "GPIO36") { pinValue = 36; return true; }
  if (pinName == "GPIO39") { pinValue = 39; return true; }
  return false;
}

void sendPacket(const String& pinName, int pinValue) {
  int adc = analogRead(pinValue);

  SerialBT.print("{");
  SerialBT.print("\"device_id\":\"");
  SerialBT.print(DEVICE_ID);
  SerialBT.print("\",");
  SerialBT.print("\"hardware\":\"ESP32\",");
  SerialBT.print("\"pin\":\"");
  SerialBT.print(pinName);
  SerialBT.print("\",");
  SerialBT.print("\"adc\":");
  SerialBT.print(adc);
  SerialBT.print(",");
  SerialBT.print("\"adc_max\":");
  SerialBT.print(ADC_MAX);
  SerialBT.print(",");
  SerialBT.print("\"vref\":");
  SerialBT.print(VREF, 3);
  SerialBT.print(",");
  SerialBT.print("\"status\":\"OK\"");
  SerialBT.println("}");
}

void sendError(const char* message) {
  SerialBT.print("{");
  SerialBT.print("\"device_id\":\"");
  SerialBT.print(DEVICE_ID);
  SerialBT.print("\",");
  SerialBT.print("\"hardware\":\"ESP32\",");
  SerialBT.print("\"pin\":\"");
  SerialBT.print(selectedPinName);
  SerialBT.print("\",");
  SerialBT.print("\"adc\":0,");
  SerialBT.print("\"adc_max\":");
  SerialBT.print(ADC_MAX);
  SerialBT.print(",");
  SerialBT.print("\"vref\":");
  SerialBT.print(VREF, 3);
  SerialBT.print(",");
  SerialBT.print("\"status\":\"");
  SerialBT.print(message);
  SerialBT.println("\"}");
}

void sendReady() {
  SerialBT.print("{");
  SerialBT.print("\"device_id\":\"");
  SerialBT.print(DEVICE_ID);
  SerialBT.print("\",");
  SerialBT.print("\"hardware\":\"ESP32\",");
  SerialBT.print("\"pin\":\"");
  SerialBT.print(selectedPinName);
  SerialBT.print("\",");
  SerialBT.print("\"adc\":0,");
  SerialBT.print("\"adc_max\":");
  SerialBT.print(ADC_MAX);
  SerialBT.print(",");
  SerialBT.print("\"vref\":");
  SerialBT.print(VREF, 3);
  SerialBT.print(",");
  SerialBT.print("\"status\":\"READY\"");
  SerialBT.println("}");
}

void handleCommand(String command) {
  command.trim();

  if (command == "PING") {
    sendReady();
    return;
  }

  if (command == "READ") {
    sendPacket(selectedPinName, selectedPin);
    return;
  }

  if (command.startsWith("READ ")) {
    String requestedPin = command.substring(5);
    int pinValue = 34;
    if (resolveAnalogPin(requestedPin, pinValue)) {
      selectedPinName = requestedPin;
      selectedPinName.trim();
      selectedPinName.toUpperCase();
      selectedPin = pinValue;
      sendPacket(selectedPinName, selectedPin);
    } else {
      sendError("PIN_INVALIDO");
    }
    return;
  }

  if (command.startsWith("PIN ")) {
    String requestedPin = command.substring(4);
    int pinValue = 34;
    if (resolveAnalogPin(requestedPin, pinValue)) {
      selectedPinName = requestedPin;
      selectedPinName.trim();
      selectedPinName.toUpperCase();
      selectedPin = pinValue;
      sendReady();
    } else {
      sendError("PIN_INVALIDO");
    }
    return;
  }

  sendError("COMANDO_INVALIDO");
}

void setup() {
  Serial.begin(115200);
  analogReadResolution(12);
  analogSetPinAttenuation(32, ADC_11db);
  analogSetPinAttenuation(33, ADC_11db);
  analogSetPinAttenuation(34, ADC_11db);
  analogSetPinAttenuation(35, ADC_11db);
  analogSetPinAttenuation(36, ADC_11db);
  analogSetPinAttenuation(39, ADC_11db);
  SerialBT.begin(BLUETOOTH_NAME);
  delay(300);
}

void loop() {
  if (SerialBT.available()) {
    String command = SerialBT.readStringUntil('\n');
    command.trim();
    if (command.length() > 0) {
      handleCommand(command);
    }
  }
}
