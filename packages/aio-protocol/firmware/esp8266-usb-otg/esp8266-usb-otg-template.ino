/*
  AIO USB Serial OTG Template for ESP8266
  Analog input available: A0
*/

const int ADC_MAX = 1023;
const float VREF = 3.3f;
const int ADC_PIN = A0;
const char* PIN_NAME = "A0";

void sendError(const char* message) {
  Serial.print("{");
  Serial.print("\"device_id\":\"ESP8266_01\",");
  Serial.print("\"hardware\":\"ESP8266\",");
  Serial.print("\"pin\":\"");
  Serial.print(PIN_NAME);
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

void sendPacket() {
  int adc = analogRead(ADC_PIN);

  Serial.print("{");
  Serial.print("\"device_id\":\"ESP8266_01\",");
  Serial.print("\"hardware\":\"ESP8266\",");
  Serial.print("\"pin\":\"");
  Serial.print(PIN_NAME);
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
  command.toUpperCase();

  if (command == "READ" || command == "READ A0") {
    sendPacket();
    return;
  }

  sendError("COMANDO_INVALIDO");
}

void setup() {
  Serial.begin(115200);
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
