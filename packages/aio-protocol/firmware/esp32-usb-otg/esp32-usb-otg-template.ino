/*
  AIO USB Serial OTG Template for ESP32
  Recommended analog pins: GPIO32, GPIO33, GPIO34, GPIO35, GPIO36, GPIO39
  Prefer ADC1 pins when Wi-Fi is used elsewhere.
*/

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

void sendError(const char* message) {
  Serial.print("{");
  Serial.print("\"device_id\":\"ESP32_01\",");
  Serial.print("\"hardware\":\"ESP32\",");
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
  Serial.print("\"device_id\":\"ESP32_01\",");
  Serial.print("\"hardware\":\"ESP32\",");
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
  delay(300);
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
