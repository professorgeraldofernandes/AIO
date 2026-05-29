const { EventEmitter } = require("events");

let SerialPortModule = null;
try {
  SerialPortModule = require("serialport");
} catch (_error) {
  SerialPortModule = null;
}

const HARDWARE_PROFILES = [
  { id: "ESP32", displayName: "ESP32", adcMax: 4095, vref: 3.3, pins: ["GPIO32", "GPIO33", "GPIO34", "GPIO35", "GPIO36", "GPIO39"] },
  { id: "ESP8266", displayName: "ESP8266", adcMax: 1023, vref: 3.3, pins: ["A0"] },
  { id: "ARDUINO_NANO", displayName: "Arduino Nano", adcMax: 1023, vref: 5, pins: ["A0", "A1", "A2", "A3", "A4", "A5", "A6", "A7"] },
  { id: "ARDUINO_UNO", displayName: "Arduino Uno", adcMax: 1023, vref: 5, pins: ["A0", "A1", "A2", "A3", "A4", "A5"] },
  { id: "ARDUINO_MEGA", displayName: "Arduino Mega", adcMax: 1023, vref: 5, pins: ["A0", "A1", "A2", "A3", "A4", "A5", "A6", "A7", "A8", "A9", "A10", "A11", "A12", "A13", "A14", "A15"] }
];

const COMMUNICATION_MODES = [
  { id: "wifi_http", displayName: "Wi-Fi HTTP" },
  { id: "usb_serial", displayName: "USB Serial / COM" },
  { id: "bluetooth_classic", displayName: "Bluetooth SPP / COM" }
];

class DesktopAnalogService extends EventEmitter {
  constructor() {
    super();
    this.config = this.sanitizeConfig({ hardwareId: "ESP32" });
    this.pollTimer = null;
    this.activePort = null;
    this.activePortPath = "";
    this.activeBaudRate = 0;
    this.readInFlight = false;
  }

  getBootstrap() {
    return {
      hardwareProfiles: HARDWARE_PROFILES,
      communicationModes: COMMUNICATION_MODES,
      defaultConfig: this.config
    };
  }

  async listSerialPorts(selection = {}) {
    const SerialPort = this.getSerialPortCtor();
    const ports = await SerialPort.list();
    const context = {
      hardwareId: selection.hardwareId || this.config.hardwareId,
      communicationMode: selection.communicationMode || this.config.communicationMode
    };

    return ports
      .map((port) => this.toPortOption(port, context))
      .sort((left, right) => {
        if (right.score !== left.score) return right.score - left.score;
        return left.path.localeCompare(right.path, "pt-BR");
      })
      .map((port, index) => ({
        ...port,
        recommended: index === 0 && port.score >= 0
      }));
  }

  async connect(inputConfig) {
    this.config = await this.prepareConfig(inputConfig);
    const sample = await this.readCurrentSample();
    const autoPortMessage = this.config.autoDetectedPort ? ` Porta recomendada: ${this.config.portPath}.` : "";
    this.emitStatus({
      connected: true,
      reading: false,
      message: `Conectado via ${this.communicationLabel(this.config.communicationMode)}.${autoPortMessage}`
    });
    this.emit("sample", sample);
    return { ok: true, sample, config: this.config };
  }

  async disconnect() {
    await this.stopPolling();
    await this.closeSerialPort();
    this.emitStatus({ connected: false, reading: false, message: "Desconectado do hardware no PC." });
    return { ok: true };
  }

  async refreshNow() {
    this.config = await this.prepareConfig(this.config);
    const sample = await this.readCurrentSample();
    this.emit("sample", sample);
    this.emitStatus({ connected: true, reading: Boolean(this.pollTimer), message: "Leitura atualizada no PC." });
    return sample;
  }

  async startPolling(intervalMs) {
    const safeInterval = Math.min(Math.max(Number(intervalMs) || 1000, 250), 60000);
    await this.stopPolling();
    this.pollTimer = setInterval(async () => {
      if (this.readInFlight) return;
      this.readInFlight = true;
      try {
        this.config = await this.prepareConfig(this.config);
        const sample = await this.readCurrentSample();
        this.emit("sample", sample);
      } catch (error) {
        this.emitStatus({ connected: false, reading: false, message: `Falha de leitura no PC: ${this.errorMessage(error)}` });
      } finally {
        this.readInFlight = false;
      }
    }, safeInterval);
    this.emitStatus({ connected: true, reading: true, message: `Aquisição contínua iniciada (${safeInterval} ms).` });
    return { ok: true, intervalMs: safeInterval };
  }

  async stopPolling() {
    if (this.pollTimer) {
      clearInterval(this.pollTimer);
      this.pollTimer = null;
      this.emitStatus({ connected: true, reading: false, message: "Aquisição contínua parada." });
    }
    return { ok: true };
  }

  async readCurrentSample() {
    const config = this.config;
    const fallback = this.buildFallbackSample(config);
    const payloadText = config.communicationMode === "wifi_http"
      ? await this.readHttpPayload(config.endpointUrl)
      : await this.readSerialPayload(config);
    return this.parseTransportPayload(payloadText, fallback, config);
  }

  sanitizeConfig(inputConfig = {}) {
    const profile = this.hardwareProfile(inputConfig.hardwareId) || HARDWARE_PROFILES[0];
    const communicationMode = COMMUNICATION_MODES.some((item) => item.id === inputConfig.communicationMode)
      ? inputConfig.communicationMode
      : "usb_serial";
    const pin = profile.pins.includes(inputConfig.pin) ? inputConfig.pin : profile.pins[0];
    return {
      hardwareId: profile.id,
      hardwareDisplayName: profile.displayName,
      communicationMode,
      pin,
      deviceId: this.cleanString(inputConfig.deviceId) || this.defaultDeviceId(profile),
      endpointUrl: this.cleanString(inputConfig.endpointUrl) || "http://192.168.4.1/read",
      portPath: this.cleanString(inputConfig.portPath) || "",
      baudRate: this.normalizeBaudRate(inputConfig.baudRate),
      engMin: Number.isFinite(Number(inputConfig.engMin)) ? Number(inputConfig.engMin) : 0,
      engMax: Number.isFinite(Number(inputConfig.engMax)) ? Number(inputConfig.engMax) : 100,
      engUnit: this.cleanString(inputConfig.engUnit) || "%",
      autoDetectedPort: false,
      portHint: this.cleanString(inputConfig.portHint)
    };
  }

  async prepareConfig(inputConfig = {}) {
    const baseConfig = this.sanitizeConfig(inputConfig);
    if (baseConfig.communicationMode === "wifi_http") {
      return baseConfig;
    }

    const ports = await this.listSerialPorts({
      hardwareId: baseConfig.hardwareId,
      communicationMode: baseConfig.communicationMode
    });

    if (!ports.length) {
      throw new Error("Nenhuma porta COM compativel foi detectada no PC.");
    }

    const selected = ports.find((port) => port.path === baseConfig.portPath) || ports[0];
    return {
      ...baseConfig,
      portPath: selected.path,
      autoDetectedPort: baseConfig.portPath !== selected.path,
      portHint: selected.hint || ""
    };
  }

  buildFallbackSample(config) {
    const profile = this.hardwareProfile(config.hardwareId) || HARDWARE_PROFILES[0];
    return {
      deviceId: config.deviceId,
      hardware: profile.displayName,
      pin: config.pin,
      adc: Math.round(profile.adcMax / 2),
      adcMax: profile.adcMax,
      vref: profile.vref,
      voltage: null,
      percent: null,
      currentMa: null,
      engValue: null,
      engUnit: config.engUnit,
      status: "OK",
      timestamp: Date.now()
    };
  }

  parseTransportPayload(payloadText, fallback, config) {
    const trimmedPayload = String(payloadText || "").trim();
    if (!trimmedPayload) {
      throw new Error("Resposta vazia do hardware no PC.");
    }

    if (trimmedPayload.startsWith("{")) {
      let json;
      try {
        json = JSON.parse(trimmedPayload);
      } catch (error) {
        if (!trimmedPayload.endsWith("}")) {
          throw new Error("Resposta JSON incompleta do hardware no PC. Aguarde o reinicio da placa e tente novamente.");
        }
        throw new Error(`JSON invalido recebido do hardware no PC: ${this.payloadPreview(trimmedPayload)}`);
      }
      return this.normalizeSample({
        deviceId: this.cleanString(json.device_id) || fallback.deviceId,
        hardware: this.cleanString(json.hardware) || fallback.hardware,
        pin: this.cleanString(json.pin) || fallback.pin,
        adc: this.normalizeAdc(json.adc, fallback.adcMax, fallback.adc),
        adcMax: this.normalizePositiveInt(json.adc_max, fallback.adcMax),
        vref: this.normalizePositiveNumber(json.vref, fallback.vref),
        voltage: this.optionalNumber(json.voltage),
        percent: this.optionalNumber(json.percent),
        currentMa: this.optionalNumber(json.current_ma),
        engValue: this.optionalNumber(json.eng_value),
        engUnit: this.cleanString(json.eng_unit) || config.engUnit,
        status: this.cleanString(json.status) || fallback.status,
        timestamp: this.normalizeTransportTimestamp(Number(json.timestamp) || 0)
      }, config, true);
    }

    return this.normalizeSample({
      ...fallback,
      adc: this.extractAdcValue(trimmedPayload),
      timestamp: Date.now()
    }, config, false);
  }

  normalizeSample(sample, config, preserveStatus) {
    const adcMax = Math.max(Number(sample.adcMax) || 1, 1);
    const safeAdc = Math.max(Math.min(Number(sample.adc) || 0, adcMax), 0);
    const safePercent = sample.percent ?? ((safeAdc / adcMax) * 100);
    const safeVoltage = sample.voltage ?? ((safeAdc / adcMax) * (Number(sample.vref) || 0));
    const safeCurrentMa = sample.currentMa ?? (4 + (safePercent * 16 / 100));
    const safeEngValue = sample.engValue ?? (config.engMin + ((safePercent / 100) * (config.engMax - config.engMin)));

    return {
      deviceId: sample.deviceId,
      hardware: sample.hardware,
      pin: sample.pin,
      adc: safeAdc,
      adcMax,
      vref: Number(sample.vref) || 0,
      voltage: safeVoltage,
      percent: safePercent,
      currentMa: safeCurrentMa,
      engValue: safeEngValue,
      engUnit: sample.engUnit || config.engUnit,
      status: preserveStatus && sample.status ? sample.status : this.signalStatus(safeCurrentMa),
      timestamp: this.normalizeTransportTimestamp(sample.timestamp)
    };
  }

  normalizeTransportTimestamp(rawTimestamp) {
    if (!rawTimestamp || rawTimestamp <= 0) return Date.now();
    if (rawTimestamp >= 1000000000 && rawTimestamp <= 9999999999) return rawTimestamp * 1000;
    if (rawTimestamp < 1600000000000) return Date.now();
    return rawTimestamp;
  }

  async readHttpPayload(endpointUrl) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), 2500);
    try {
      const response = await fetch(endpointUrl, {
        method: "GET",
        cache: "no-store",
        signal: controller.signal,
        headers: { Accept: "application/json,text/plain;q=0.9,*/*;q=0.8" }
      });
      if (!response.ok) throw new Error(`HTTP ${response.status}`);
      return await response.text();
    } finally {
      clearTimeout(timer);
    }
  }

  async readSerialPayload(config) {
    const port = await this.ensureSerialPort(config.portPath, config.baudRate, config.hardwareId);
    const commands = [`READ ${config.pin}`, "READ"];
    let lastError = null;

    for (let attempt = 0; attempt < 2; attempt += 1) {
      await this.discardPendingInput(port);
      for (const command of commands) {
        try {
          return await this.sendSerialCommand(port, command);
        } catch (error) {
          lastError = error;
        }
      }
      await this.sleep(this.retryDelayMs(config.hardwareId, attempt));
    }

    throw lastError || new Error("Tempo esgotado aguardando resposta serial no PC.");
  }

  async sendSerialCommand(port, command) {
    return new Promise((resolve, reject) => {
      let buffer = "";
      const timeout = setTimeout(() => {
        cleanup();
        const frame = this.extractDataFrame(buffer);
        if (frame) {
          resolve(frame);
          return;
        }
        const partial = String(buffer || "").trim();
        if (this.looksLikeJsonStart(partial)) {
          reject(new Error("Resposta JSON incompleta do hardware no PC. Aguarde o reinicio da placa e tente novamente."));
          return;
        }
        reject(new Error("Tempo esgotado aguardando resposta serial no PC."));
      }, 4000);

      const onData = (chunk) => {
        buffer += Buffer.from(chunk).toString("utf8");
        const frame = this.extractDataFrame(buffer);
        if (frame) {
          cleanup();
          resolve(frame);
        }
      };

      const cleanup = () => {
        clearTimeout(timeout);
        port.off("data", onData);
      };

      port.on("data", onData);
      port.write(`${command}\n`, "utf8", (error) => {
        if (error) {
          cleanup();
          reject(error);
          return;
        }
        port.drain(() => {});
      });
    });
  }

  async discardPendingInput(port) {
    return new Promise((resolve) => {
      const chunks = [];
      const onData = (chunk) => {
        chunks.push(chunk);
      };
      port.on("data", onData);
      setTimeout(() => {
        port.off("data", onData);
        resolve(chunks.length);
      }, 80);
    });
  }

  async ensureSerialPort(portPath, baudRate, hardwareId) {
    const SerialPort = this.getSerialPortCtor();
    const safePortPath = this.cleanString(portPath);
    if (!safePortPath) throw new Error("Selecione ou deixe o App detectar a melhor porta COM.");

    if (this.activePort && this.activePort.isOpen && this.activePortPath === safePortPath && this.activeBaudRate === baudRate) {
      return this.activePort;
    }

    await this.closeSerialPort();
    this.activePort = new SerialPort({ path: safePortPath, baudRate, autoOpen: false });
    try {
      await new Promise((resolve, reject) => this.activePort.open((error) => error ? reject(error) : resolve()));
    } catch (error) {
      this.activePort = null;
      this.activePortPath = "";
      this.activeBaudRate = 0;
      const rawMessage = String(error?.message || error || "").trim();
      if (/access denied|permission denied|resource busy|busy/i.test(rawMessage)) {
        throw new Error(`A porta ${safePortPath} esta em uso por outro programa. Feche o Monitor Serial, Arduino IDE, PlatformIO ou outro terminal e tente novamente.`);
      }
      throw new Error(`Falha ao abrir ${safePortPath}: ${rawMessage || 'erro serial desconhecido'}`);
    }
    this.activePortPath = safePortPath;
    this.activeBaudRate = baudRate;

    await this.sleep(this.serialWarmupDelayMs(hardwareId));
    await this.discardPendingInput(this.activePort);
    return this.activePort;
  }

  serialWarmupDelayMs(hardwareId) {
    if (hardwareId === "ARDUINO_UNO" || hardwareId === "ARDUINO_NANO" || hardwareId === "ARDUINO_MEGA") {
      return 3200;
    }
    if (hardwareId === "ESP32") {
      return 700;
    }
    if (hardwareId === "ESP8266") {
      return 900;
    }
    return 800;
  }

  retryDelayMs(hardwareId, attempt) {
    if (attempt === 0) {
      return this.serialWarmupDelayMs(hardwareId);
    }
    if (hardwareId === "ARDUINO_UNO" || hardwareId === "ARDUINO_NANO" || hardwareId === "ARDUINO_MEGA") {
      return 900;
    }
    return 300;
  }

  async closeSerialPort() {
    if (!this.activePort) {
      this.activePortPath = "";
      this.activeBaudRate = 0;
      return;
    }

    const port = this.activePort;
    this.activePort = null;
    this.activePortPath = "";
    this.activeBaudRate = 0;
    await new Promise((resolve) => !port.isOpen ? resolve() : port.close(() => resolve()));
  }

  getSerialPortCtor() {
    const SerialPort = SerialPortModule && (SerialPortModule.SerialPort || SerialPortModule.default || SerialPortModule);
    if (!SerialPort) throw new Error("A dependencia serialport ainda nao foi instalada no App 3 desktop.");
    return SerialPort;
  }

  emitStatus(partial) {
    this.emit("status", {
      connected: Boolean(partial.connected),
      reading: Boolean(partial.reading),
      message: partial.message || "Status atualizado.",
      communicationMode: this.config.communicationMode,
      communicationLabel: this.communicationLabel(this.config.communicationMode),
      portPath: this.config.portPath,
      endpointUrl: this.config.endpointUrl,
      hardwareId: this.config.hardwareId,
      hardwareLabel: this.config.hardwareDisplayName,
      pin: this.config.pin,
      deviceId: this.config.deviceId,
      autoDetectedPort: Boolean(this.config.autoDetectedPort),
      portHint: this.config.portHint || ""
    });
  }

  communicationLabel(modeId) {
    return COMMUNICATION_MODES.find((item) => item.id === modeId)?.displayName || modeId;
  }

  hardwareProfile(hardwareId) {
    return HARDWARE_PROFILES.find((item) => item.id === hardwareId);
  }

  defaultDeviceId(profile) {
    return profile.displayName.toUpperCase().replace(/\s+/g, "_") + "_01";
  }

  toPortOption(port, context) {
    const text = [
      port.path,
      port.manufacturer,
      port.friendlyName,
      port.pnpId,
      port.vendorId,
      port.productId,
      port.serialNumber
    ].filter(Boolean).join(" ").toLowerCase();

    let score = 0;
    const hints = [];

    if (context.communicationMode === "bluetooth_classic") {
      if (text.includes("bluetooth") || text.includes("bthenum") || text.includes("rfcomm") || text.includes("serial over bluetooth")) {
        score += 100;
        hints.push("Bluetooth SPP detectado");
      }
      if (text.includes("com")) score += 4;
      if (text.includes("usb")) score -= 18;
    } else {
      if (text.includes("cp210") || text.includes("silicon labs")) { score += 80; hints.push("CP210x"); }
      if (text.includes("ch340") || text.includes("ch341") || text.includes("wch") || text.includes("qinheng")) { score += 74; hints.push("CH34x"); }
      if (text.includes("ftdi")) { score += 72; hints.push("FTDI"); }
      if (text.includes("arduino") || text.includes("usb serial")) { score += 60; hints.push("Arduino/USB serial"); }
      if (text.includes("espressif") || text.includes("esp32") || text.includes("esp8266")) { score += 68; hints.push("Espressif"); }
      if (text.includes("bluetooth") || text.includes("bthenum")) score -= 25;
      if (text.includes("usb")) score += 8;
      if (text.includes("serial")) score += 6;
    }

    if (context.hardwareId === "ESP32" && (text.includes("esp32") || text.includes("espressif") || text.includes("cp210") || text.includes("ch340"))) score += 26;
    if (context.hardwareId === "ESP8266" && (text.includes("esp8266") || text.includes("ch340") || text.includes("cp210"))) score += 24;
    if (String(context.hardwareId).startsWith("ARDUINO") && (text.includes("arduino") || text.includes("ch340") || text.includes("ftdi") || text.includes("mega") || text.includes("uno") || text.includes("nano"))) score += 22;

    const hint = hints.length
      ? hints.join(" • ")
      : (context.communicationMode === "bluetooth_classic" ? "Porta COM para Bluetooth SPP" : "Porta COM serial detectada");

    return {
      path: port.path,
      label: this.describePort(port),
      hint,
      score
    };
  }

  describePort(port) {
    const parts = [port.path];
    if (port.manufacturer) parts.push(port.manufacturer);
    if (port.friendlyName) parts.push(port.friendlyName);
    if (port.productId && port.vendorId) parts.push(`VID:${port.vendorId} PID:${port.productId}`);
    return parts.join(" • ");
  }

  extractDataFrame(buffer) {
    const jsonFrame = this.extractJsonObject(buffer);
    if (jsonFrame) return jsonFrame;
    return this.extractLine(buffer);
  }

  extractLine(buffer) {
    const normalized = String(buffer || "");
    const lines = normalized.split(/\r?\n/).map((line) => line.trim()).filter(Boolean);
    for (let index = lines.length - 1; index >= 0; index -= 1) {
      if (this.looksLikeDataLine(lines[index])) {
        return lines[index];
      }
    }
    const trimmed = normalized.trim();
    if (this.looksLikeDataLine(trimmed)) return trimmed;
    return "";
  }

  extractJsonObject(buffer) {
    const text = String(buffer || "");
    const startIndex = text.indexOf("{");
    if (startIndex < 0) return "";

    let depth = 0;
    let inString = false;
    let escaped = false;
    for (let index = startIndex; index < text.length; index += 1) {
      const char = text[index];

      if (inString) {
        if (escaped) {
          escaped = false;
          continue;
        }
        if (char === "\\") {
          escaped = true;
          continue;
        }
        if (char === "\"") {
          inString = false;
        }
        continue;
      }

      if (char === "\"") {
        inString = true;
        continue;
      }

      if (char === "{") {
        depth += 1;
        continue;
      }

      if (char === "}") {
        depth -= 1;
        if (depth === 0) {
          return text.slice(startIndex, index + 1).trim();
        }
      }
    }

    return "";
  }

  looksLikeJsonStart(text) {
    return String(text || "").trim().startsWith("{");
  }

  looksLikeDataLine(text) {
    const trimmed = String(text || "").trim();
    if (!trimmed) return false;
    if (trimmed.startsWith("{") && trimmed.endsWith("}")) return true;
    if (/^\d{1,5}$/.test(trimmed)) return true;
    if (/(?:adc|ADC|A\d+)\s*[:=]\s*\d{1,5}/.test(trimmed)) return true;
    return false;
  }

  extractAdcValue(text) {
    const trimmed = String(text || "").trim();
    const direct = Number.parseInt(trimmed, 10);
    if (Number.isFinite(direct)) return direct;
    const match = trimmed.match(/(?:adc|ADC|A\d+)\s*[:=]\s*(\d{1,5})/);
    if (match) return Number.parseInt(match[1], 10);
    throw new Error(`Payload analogico invalido: ${trimmed}`);
  }

  normalizeAdc(value, adcMax, fallback) {
    const numeric = Number.parseInt(value, 10);
    if (!Number.isFinite(numeric)) return fallback;
    return Math.max(Math.min(numeric, adcMax), 0);
  }

  normalizePositiveInt(value, fallback) {
    const numeric = Number.parseInt(value, 10);
    return Number.isFinite(numeric) && numeric > 0 ? numeric : fallback;
  }

  normalizePositiveNumber(value, fallback) {
    const numeric = Number(value);
    return Number.isFinite(numeric) && numeric > 0 ? numeric : fallback;
  }

  optionalNumber(value) {
    const numeric = Number(value);
    return Number.isFinite(numeric) ? numeric : null;
  }

  normalizeBaudRate(value) {
    const numeric = Number.parseInt(value, 10);
    if (!Number.isFinite(numeric)) return 115200;
    return Math.min(Math.max(numeric, 1200), 2000000);
  }

  signalStatus(currentMa) {
    if (currentMa < 4) return "ABAIXO_DA_FAIXA";
    if (currentMa > 20) return "SATURADO";
    return "OK";
  }

  cleanString(value) {
    return String(value || "").trim();
  }

  errorMessage(error) {
    return error && error.message ? error.message : "erro desconhecido";
  }

  payloadPreview(text) {
    const trimmed = String(text || "").replace(/\s+/g, " ").trim();
    if (trimmed.length <= 140) return trimmed;
    return `${trimmed.slice(0, 137)}...`;
  }

  sleep(durationMs) {
    return new Promise((resolve) => setTimeout(resolve, durationMs));
  }
}

module.exports = { DesktopAnalogService };
