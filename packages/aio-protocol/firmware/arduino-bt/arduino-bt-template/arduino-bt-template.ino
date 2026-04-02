/*
  AIO Bluetooth Classic Template
  Compatível com Arduino Nano, Uno e Mega.

  Protocolo esperado pelo App 1 (AIO Analog):
  - O app envia: READ\n
  - O app envia: READ A0\n
  - O app envia: PIN A0\n
  - O firmware responde: uma linha JSON AIO

  Uso típico:
  - Nano/Uno com HC-05 ou HC-06 em SoftwareSerial
  - Mega com HC-05 ou HC-06 em Serial1

  Ligações sugeridas:
  - Nano/Uno: HC-05 TX -> D10 | HC-05 RX <- D11 (via divisor) | GND -> GND | VCC -> 5V
  - Mega: HC-05 TX -> RX1(19) | HC-05 RX <- TX1(18) | GND -> GND | VCC -> 5V
*/

#if defined(ARDUINO_AVR_MEGA2560)
#define AIO_BT_USE_SERIAL1
#else
#include <SoftwareSerial.h>
constexpr uint8_t BT_RX_PIN = 10;
constexpr uint8_t BT_TX_PIN = 11;
SoftwareSerial btSerial(BT_RX_PIN, BT_TX_PIN);
#endif

const long USB_DEBUG_BAUD = 115200;
const long BT_BAUD = 9600;
const int ADC_MAX = 1023;
const float VREF = 5.0f;
String selectedPinName = "A0";
int selectedPin = A0;

#if defined(AIO_BT_USE_SERIAL1)
HardwareSerial& btPort = Serial1;
#else
SoftwareSerial& btPort = btSerial;
#endif

const char* hardwareName() {
#if defined(ARDUINO_AVR_UNO)
  return "Arduino Uno";
#elif defined(ARDUINO_AVR_NANO)
  return "Arduino Nano";
#elif defined(ARDUINO_AVR_MEGA2560)
  return "Arduino Mega";
#else
  return "Arduino";
#endif
}

const char* deviceId() {
#if defined(ARDUINO_AVR_UNO)
  return "ARDUINO_UNO_01";
#elif defined(ARDUINO_AVR_NANO)
  return "ARDUINO_NANO_01";
#elif defined(ARDUINO_AVR_MEGA2560)
  return "ARDUINO_MEGA_01";
#else
  return "ARDUINO_01";
#endif
}

bool resolveAnalogPin(String pinName, int &pinValue) {
  pinName.trim();
  pinName.toUpperCase();

  if (pinName == "A0") { pinValue = A0; return true; }
  if (pinName == "A1") { pinValue = A1; return true; }
  if (pinName == "A2") { pinValue = A2; return true; }
  if (pinName == "A3") { pinValue = A3; return true; }
  if (pinName == "A4") { pinValue = A4; return true; }
  if (pinName == "A5") { pinValue = A5; return true; }

#if defined(A6)
  if (pinName == "A6") { pinValue = A6; return true; }
#endif
#if defined(A7)
  if (pinName == "A7") { pinValue = A7; return true; }
#endif
#if defined(A8)
  if (pinName == "A8") { pinValue = A8; return true; }
#endif
#if defined(A9)
  if (pinName == "A9") { pinValue = A9; return true; }
#endif
#if defined(A10)
  if (pinName == "A10") { pinValue = A10; return true; }
#endif
#if defined(A11)
  if (pinName == "A11") { pinValue = A11; return true; }
#endif
#if defined(A12)
  if (pinName == "A12") { pinValue = A12; return true; }
#endif
#if defined(A13)
  if (pinName == "A13") { pinValue = A13; return true; }
#endif
#if defined(A14)
  if (pinName == "A14") { pinValue = A14; return true; }
#endif
#if defined(A15)
  if (pinName == "A15") { pinValue = A15; return true; }
#endif

  return false;
}

void sendPacket(const String& pinName, int pinValue) {
  int adc = analogRead(pinValue);

  btPort.print("{");
  btPort.print("\"device_id\":\"");
  btPort.print(deviceId());
  btPort.print("\",");
  btPort.print("\"hardware\":\"");
  btPort.print(hardwareName());
  btPort.print("\",");
  btPort.print("\"pin\":\"");
  btPort.print(pinName);
  btPort.print("\",");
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

void sendError(const char* message) {
  btPort.print("{");
  btPort.print("\"device_id\":\"");
  btPort.print(deviceId());
  btPort.print("\",");
  btPort.print("\"hardware\":\"");
  btPort.print(hardwareName());
  btPort.print("\",");
  btPort.print("\"pin\":\"");
  btPort.print(selectedPinName);
  btPort.print("\",");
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

void sendReady() {
  btPort.print("{");
  btPort.print("\"device_id\":\"");
  btPort.print(deviceId());
  btPort.print("\",");
  btPort.print("\"hardware\":\"");
  btPort.print(hardwareName());
  btPort.print("\",");
  btPort.print("\"pin\":\"");
  btPort.print(selectedPinName);
  btPort.print("\",");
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
    int pinValue = A0;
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
    int pinValue = A0;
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
  Serial.begin(USB_DEBUG_BAUD);
  btPort.begin(BT_BAUD);
  analogReference(DEFAULT);
  delay(400);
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
