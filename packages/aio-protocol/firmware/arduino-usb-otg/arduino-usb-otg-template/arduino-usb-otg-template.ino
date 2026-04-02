/*
  AIO USB Serial OTG Template
  Compatível com Arduino Nano, Uno e Mega.

  Protocolo esperado pelo App 1 (AIO Analog):
  - O app envia: READ A0\n
  - O Arduino responde: uma linha JSON com adc, adc_max, vref e metadados.

  Taxa serial padrão: 115200 baud
*/

const int ADC_MAX = 1023;
const float VREF = 5.0f;
String selectedPinName = "A0";
int selectedPin = A0;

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

void sendError(const char* message) {
  Serial.print("{");
  Serial.print("\"device_id\":\"");
  Serial.print(deviceId());
  Serial.print("\",");
  Serial.print("\"hardware\":\"");
  Serial.print(hardwareName());
  Serial.print("\",");
  Serial.print("\"pin\":\"");
  Serial.print(selectedPinName);
  Serial.print("\",");
  Serial.print("\"adc\":0,");
  Serial.print("\"adc_max\":");
  Serial.print(ADC_MAX);
  Serial.print(",");
  Serial.print("\"vref\":");
  Serial.print(VREF, 3);
  Serial.print(",");
  Serial.print("\"status\":\"");
  Serial.print(message);
  Serial.println("\"}");
}

void sendPacket(const String& pinName, int pinValue) {
  int adc = analogRead(pinValue);

  Serial.print("{");
  Serial.print("\"device_id\":\"");
  Serial.print(deviceId());
  Serial.print("\",");
  Serial.print("\"hardware\":\"");
  Serial.print(hardwareName());
  Serial.print("\",");
  Serial.print("\"pin\":\"");
  Serial.print(pinName);
  Serial.print("\",");
  Serial.print("\"adc\":");
  Serial.print(adc);
  Serial.print(",");
  Serial.print("\"adc_max\":");
  Serial.print(ADC_MAX);
  Serial.print(",");
  Serial.print("\"vref\":");
  Serial.print(VREF, 3);
  Serial.print(",");
  Serial.print("\"status\":\"OK\"");
  Serial.println("}");
}

void handleReadCommand(String command) {
  command.trim();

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
      sendPacket(selectedPinName, selectedPin);
    } else {
      sendError("PIN_INVALIDO");
    }
    return;
  }

  sendError("COMANDO_INVALIDO");
}

void setup() {
  Serial.begin(115200);
  analogReference(DEFAULT);
  delay(1200);
}

void loop() {
  if (Serial.available()) {
    String command = Serial.readStringUntil('\n');
    command.trim();
    if (command.length() > 0) {
      handleReadCommand(command);
    }
  }
}
