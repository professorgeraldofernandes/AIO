(function () {
  if (!window.aioDesktop || !window.aioDesktop.isAvailable) {
    return;
  }

  const desktopState = {
    bootstrap: null,
    samples: [],
    serialPorts: [],
    signal: "voltage",
    windowMs: 60000,
    hardwareId: "ESP32",
    communicationMode: "usb_serial",
    pin: "GPIO34",
    deviceId: "ESP32_01",
    endpointUrl: "http://192.168.4.1/read",
    portPath: "",
    baudRate: 115200,
    intervalMs: 1000,
    engMin: 0,
    engMax: 100,
    engUnit: "%",
    connected: false,
    reading: false,
    unsubscribeSample: null,
    unsubscribeStatus: null
  };

  const signalOptions = [
    { id: "adc", label: "ADC" },
    { id: "voltage", label: "Tensão" },
    { id: "percent", label: "Percentual" },
    { id: "current_ma", label: "4-20 mA" },
    { id: "eng_value", label: "Engenharia" }
  ];

  const windowOptions = [
    { id: "30000", label: "30 s" },
    { id: "60000", label: "60 s" },
    { id: "300000", label: "5 min" },
    { id: "900000", label: "15 min" }
  ];

  const intervalOptions = [
    { id: "250", label: "250 ms" },
    { id: "500", label: "500 ms" },
    { id: "1000", label: "1000 ms" },
    { id: "2000", label: "2000 ms" }
  ];

  function currentProfile() {
    return desktopState.bootstrap?.hardwareProfiles?.find((item) => item.id === desktopState.hardwareId) || null;
  }

  function defaultDeviceId(profile) {
    return (profile?.displayName || "AIO").toUpperCase().replace(/\s+/g, "_") + "_01";
  }

  function resolveSignalValue(sample, signalId) {
    switch (signalId) {
      case "adc":
        return Number(sample.adc || 0);
      case "percent":
        return Number(sample.percent || 0);
      case "current_ma":
        return Number(sample.currentMa ?? sample.current_ma ?? 0);
      case "eng_value":
        return Number(sample.engValue ?? sample.eng_value ?? 0);
      default:
        return Number(sample.voltage || 0);
    }
  }

  function resolveSignalUnit(signalId) {
    const lastSample = desktopState.samples[desktopState.samples.length - 1] || null;
    switch (signalId) {
      case "adc": return "ADC";
      case "percent": return "%";
      case "current_ma": return "mA";
      case "eng_value": return lastSample?.engUnit || lastSample?.eng_unit || desktopState.engUnit || "%";
      default: return "V";
    }
  }

  function pruneSamples() {
    if (!desktopState.samples.length) return;
    const referenceTimestamp = Number(desktopState.samples[desktopState.samples.length - 1].timestamp) || Date.now();
    const cutoff = referenceTimestamp - desktopState.windowMs;
    desktopState.samples = desktopState.samples.filter((sample) => Number(sample.timestamp || 0) >= cutoff);
  }

  function pushReplace() {
    if (!window.AIOChartRuntime || typeof window.AIOChartRuntime.push !== "function") return;
    pruneSamples();
    const points = desktopState.samples.map((sample) => ({
      timestamp: Number(sample.timestamp || Date.now()),
      value: resolveSignalValue(sample, desktopState.signal)
    }));
    window.AIOChartRuntime.push({
      type: "replace",
      title: desktopState.deviceId || "AIO PC",
      signal: desktopState.signal,
      unit: resolveSignalUnit(desktopState.signal),
      windowMs: desktopState.windowMs,
      points
    });
  }

  function setDesktopStatus(message, tone) {
    const statusEl = document.getElementById("desktopStatusValue");
    if (!statusEl) return;
    statusEl.textContent = message;
    statusEl.dataset.tone = tone || "idle";
  }

  function normalizeDesktopError(error, fallbackMessage) {
    const rawMessage = String(error?.message || error || "").trim();
    if (!rawMessage) return fallbackMessage;
    return rawMessage.replace(/^Error invoking remote method '[^']+':\s*/i, "");
  }

  function serialSectionVisible() {
    return desktopState.communicationMode !== "wifi_http";
  }

  function syncFieldVisibility() {
    const serialSection = document.getElementById("desktopSerialSection");
    const endpointSection = document.getElementById("desktopEndpointSection");
    if (serialSection) serialSection.style.display = serialSectionVisible() ? "grid" : "none";
    if (endpointSection) endpointSection.style.display = serialSectionVisible() ? "none" : "grid";
  }

  function renderPins() {
    const pinSelect = document.getElementById("desktopPinSelect");
    const profile = currentProfile();
    if (!pinSelect || !profile) return;
    desktopState.pin = profile.pins.includes(desktopState.pin) ? desktopState.pin : profile.pins[0];
    pinSelect.innerHTML = "";
    profile.pins.forEach((pin) => {
      const option = document.createElement("option");
      option.value = pin;
      option.textContent = pin;
      option.selected = pin === desktopState.pin;
      pinSelect.appendChild(option);
    });
  }

  function renderSelect(selectId, options, currentValue, valueKey, labelKey) {
    const select = document.getElementById(selectId);
    if (!select) return;
    select.innerHTML = "";
    options.forEach((item) => {
      const option = document.createElement("option");
      option.value = item[valueKey];
      option.textContent = item[labelKey];
      option.selected = item[valueKey] === currentValue;
      select.appendChild(option);
    });
  }

  async function renderSerialPorts() {
    const portSelect = document.getElementById("desktopPortSelect");
    const portHint = document.getElementById("desktopPortHint");
    if (!portSelect || !serialSectionVisible()) return;

    const ports = await window.aioDesktop.listSerialPorts({
      hardwareId: desktopState.hardwareId,
      communicationMode: desktopState.communicationMode
    });
    desktopState.serialPorts = ports;

    const currentStillExists = ports.some((port) => port.path === desktopState.portPath);
    if ((!desktopState.portPath || !currentStillExists) && ports.length > 0) {
      desktopState.portPath = ports[0].path;
    }

    portSelect.innerHTML = "";
    if (!ports.length) {
      const option = document.createElement("option");
      option.value = "";
      option.textContent = "Nenhuma porta COM detectada";
      portSelect.appendChild(option);
      if (portHint) portHint.textContent = "Conecte o hardware e atualize as portas.";
      return;
    }

    ports.forEach((port) => {
      const option = document.createElement("option");
      option.value = port.path;
      option.textContent = port.recommended ? `${port.label} • Recomendada` : port.label;
      option.selected = port.path === desktopState.portPath;
      portSelect.appendChild(option);
    });

    const selectedPort = ports.find((port) => port.path === desktopState.portPath) || ports[0];
    if (portHint) {
      portHint.textContent = selectedPort?.hint || "";
    }
  }

  function renderFields() {
    const profile = currentProfile();
    if (profile && !desktopState.deviceId) desktopState.deviceId = defaultDeviceId(profile);
    renderSelect("desktopHardwareSelect", desktopState.bootstrap.hardwareProfiles, desktopState.hardwareId, "id", "displayName");
    renderSelect("desktopCommunicationSelect", desktopState.bootstrap.communicationModes, desktopState.communicationMode, "id", "displayName");
    renderSelect("desktopSignalSelect", signalOptions, desktopState.signal, "id", "label");
    renderSelect("desktopWindowSelect", windowOptions, String(desktopState.windowMs), "id", "label");
    renderSelect("desktopIntervalSelect", intervalOptions, String(desktopState.intervalMs), "id", "label");
    renderPins();
    syncFieldVisibility();
    const deviceIdInput = document.getElementById("desktopDeviceIdInput");
    const endpointInput = document.getElementById("desktopEndpointInput");
    const baudInput = document.getElementById("desktopBaudInput");
    if (deviceIdInput) deviceIdInput.value = desktopState.deviceId;
    if (endpointInput) endpointInput.value = desktopState.endpointUrl;
    if (baudInput) baudInput.value = String(desktopState.baudRate);
  }

  function collectConfig() {
    return {
      hardwareId: desktopState.hardwareId,
      communicationMode: desktopState.communicationMode,
      pin: desktopState.pin,
      deviceId: desktopState.deviceId,
      endpointUrl: desktopState.endpointUrl,
      portPath: desktopState.portPath,
      baudRate: desktopState.baudRate,
      engMin: desktopState.engMin,
      engMax: desktopState.engMax,
      engUnit: desktopState.engUnit
    };
  }

  function applySample(sample) {
    desktopState.samples.push(sample);
    desktopState.deviceId = sample.deviceId || desktopState.deviceId;
    desktopState.engUnit = sample.engUnit || sample.eng_unit || desktopState.engUnit;
    pushReplace();
  }

  function bindEvents() {
    document.getElementById("desktopHardwareSelect")?.addEventListener("change", async (event) => {
      desktopState.hardwareId = event.target.value;
      const profile = currentProfile();
      desktopState.pin = profile?.pins?.[0] || desktopState.pin;
      desktopState.deviceId = defaultDeviceId(profile);
      renderFields();
      await renderSerialPorts();
      pushReplace();
    });

    document.getElementById("desktopCommunicationSelect")?.addEventListener("change", async (event) => {
      desktopState.communicationMode = event.target.value;
      syncFieldVisibility();
      if (serialSectionVisible()) await renderSerialPorts();
    });

    document.getElementById("desktopPinSelect")?.addEventListener("change", (event) => { desktopState.pin = event.target.value; });
    document.getElementById("desktopSignalSelect")?.addEventListener("change", (event) => { desktopState.signal = event.target.value; pushReplace(); });
    document.getElementById("desktopWindowSelect")?.addEventListener("change", (event) => { desktopState.windowMs = Number(event.target.value) || 60000; pushReplace(); });
    document.getElementById("desktopIntervalSelect")?.addEventListener("change", (event) => { desktopState.intervalMs = Number(event.target.value) || 1000; });
    document.getElementById("desktopPortSelect")?.addEventListener("change", (event) => {
      desktopState.portPath = event.target.value;
      const selectedPort = desktopState.serialPorts.find((port) => port.path === desktopState.portPath);
      const portHint = document.getElementById("desktopPortHint");
      if (portHint) portHint.textContent = selectedPort?.hint || "";
    });
    document.getElementById("desktopDeviceIdInput")?.addEventListener("input", (event) => { desktopState.deviceId = String(event.target.value || "").trim(); });
    document.getElementById("desktopEndpointInput")?.addEventListener("input", (event) => { desktopState.endpointUrl = String(event.target.value || "").trim(); });
    document.getElementById("desktopBaudInput")?.addEventListener("input", (event) => {
      const parsed = Number.parseInt(event.target.value, 10);
      desktopState.baudRate = Number.isFinite(parsed) ? parsed : 115200;
    });

    document.getElementById("desktopRefreshPorts")?.addEventListener("click", async () => {
      await renderSerialPorts();
      const best = desktopState.serialPorts[0];
      setDesktopStatus(best ? `Porta recomendada: ${best.path}.` : "Lista de portas COM atualizada.", "ok");
    });

    document.getElementById("desktopConnect")?.addEventListener("click", async () => {
      try {
        const result = await window.aioDesktop.connect(collectConfig());
        desktopState.connected = true;
        if (result?.config?.portPath) {
          desktopState.portPath = result.config.portPath;
          await renderSerialPorts();
        }
        if (result?.sample) applySample(result.sample);
        setDesktopStatus(result?.config?.autoDetectedPort ? `Conectado. Porta detectada automaticamente: ${result.config.portPath}.` : "Conectado ao hardware no PC.", "ok");
      } catch (error) {
        setDesktopStatus(normalizeDesktopError(error, "Falha ao conectar no PC."), "error");
      }
    });

    document.getElementById("desktopRefresh")?.addEventListener("click", async () => {
      try {
        const sample = await window.aioDesktop.refreshNow();
        desktopState.connected = true;
        applySample(sample);
        setDesktopStatus("Leitura atualizada no PC.", "ok");
      } catch (error) {
        setDesktopStatus(normalizeDesktopError(error, "Falha na leitura do PC."), "error");
      }
    });

    document.getElementById("desktopStart")?.addEventListener("click", async () => {
      try {
        await window.aioDesktop.startPolling(desktopState.intervalMs);
        desktopState.reading = true;
        setDesktopStatus("Aquisição contínua ativa no PC.", "ok");
      } catch (error) {
        setDesktopStatus(normalizeDesktopError(error, "Falha ao iniciar aquisição no PC."), "error");
      }
    });

    document.getElementById("desktopStop")?.addEventListener("click", async () => {
      await window.aioDesktop.stopPolling();
      desktopState.reading = false;
      setDesktopStatus("Aquisição contínua parada no PC.", "idle");
    });

    document.getElementById("desktopDisconnect")?.addEventListener("click", async () => {
      await window.aioDesktop.disconnect();
      desktopState.connected = false;
      desktopState.reading = false;
      setDesktopStatus("Desconectado do hardware no PC.", "idle");
    });
  }

  function injectStyles() {
    const style = document.createElement("style");
    style.textContent = `
      .desktop-shell { display:grid; gap:10px; border:1px solid var(--grid); background:linear-gradient(180deg, rgba(20, 38, 61, 0.92), rgba(9, 19, 31, 0.98)); padding:12px; }
      .desktop-head { display:flex; align-items:center; justify-content:space-between; gap:12px; }
      .desktop-head-title { font-size:12px; font-weight:700; letter-spacing:0.16em; text-transform:uppercase; color:var(--accent); }
      .desktop-status { font-size:12px; font-weight:700; color:var(--muted); }
      .desktop-status-value[data-tone="ok"] { color:var(--accent); }
      .desktop-status-value[data-tone="error"] { color:var(--danger); }
      .desktop-grid { display:grid; grid-template-columns:repeat(4, minmax(0, 1fr)); gap:10px; }
      .desktop-field { display:grid; gap:6px; }
      .desktop-field.wide { grid-column:span 2; }
      .desktop-field label { font-size:11px; font-weight:700; letter-spacing:0.12em; text-transform:uppercase; color:var(--muted); }
      .desktop-field select, .desktop-field input { width:100%; height:40px; border:1px solid var(--grid); background:rgba(9, 19, 31, 0.94); color:var(--text); padding:0 12px; font:600 14px "Bahnschrift SemiCondensed", "Segoe UI", sans-serif; }
      .desktop-field small { color:var(--muted); font-size:11px; line-height:1.4; }
      .desktop-actions { display:flex; flex-wrap:wrap; gap:10px; }
      .desktop-actions button, #desktopRefreshPorts { min-width:132px; height:40px; border:1px solid var(--grid); background:linear-gradient(180deg, rgba(30, 58, 95, 0.92), rgba(20, 38, 61, 0.98)); color:var(--text); font:700 13px "Bahnschrift SemiCondensed", "Segoe UI", sans-serif; letter-spacing:0.08em; text-transform:uppercase; cursor:pointer; }
      .desktop-actions button:hover, #desktopRefreshPorts:hover { border-color:var(--accent); box-shadow:0 0 0 1px rgba(0, 200, 83, 0.16) inset; }
      @media (max-width:980px) { .desktop-grid { grid-template-columns:repeat(2, minmax(0, 1fr)); } .desktop-field.wide { grid-column:span 2; } }
      @media (max-width:640px) { .desktop-grid { grid-template-columns:1fr; } .desktop-field.wide { grid-column:span 1; } .desktop-head { flex-direction:column; align-items:flex-start; } }
    `;
    document.head.appendChild(style);
  }

  function injectLayout() {
    const panel = document.querySelector(".panel");
    const topbar = document.querySelector(".topbar");
    if (!panel || !topbar) return;
    const shell = document.createElement("section");
    shell.className = "desktop-shell";
    shell.innerHTML = `
      <div class="desktop-head">
        <div class="desktop-head-title">Aquisição Local no PC</div>
        <div class="desktop-status">Status <strong id="desktopStatusValue" class="desktop-status-value" data-tone="idle">Aguardando configuração do hardware</strong></div>
      </div>
      <div class="desktop-grid">
        <div class="desktop-field"><label for="desktopHardwareSelect">Hardware</label><select id="desktopHardwareSelect"></select></div>
        <div class="desktop-field"><label for="desktopCommunicationSelect">Comunicação</label><select id="desktopCommunicationSelect"></select></div>
        <div class="desktop-field"><label for="desktopPinSelect">Pino analógico</label><select id="desktopPinSelect"></select></div>
        <div class="desktop-field"><label for="desktopSignalSelect">Sinal do gráfico</label><select id="desktopSignalSelect"></select></div>
        <div class="desktop-field"><label for="desktopWindowSelect">Janela de tempo</label><select id="desktopWindowSelect"></select></div>
        <div class="desktop-field"><label for="desktopIntervalSelect">Intervalo</label><select id="desktopIntervalSelect"></select></div>
        <div class="desktop-field"><label for="desktopBaudInput">Baud rate</label><input id="desktopBaudInput" type="number" step="1" min="1200" max="2000000"></div>
        <div class="desktop-field wide"><label for="desktopDeviceIdInput">Device ID</label><input id="desktopDeviceIdInput" type="text" autocomplete="off"></div>
        <div class="desktop-field wide" id="desktopSerialSection"><label for="desktopPortSelect">Porta COM / Serial</label><div style="display:grid;grid-template-columns:minmax(0,1fr) auto;gap:10px;"><select id="desktopPortSelect"></select><button id="desktopRefreshPorts" type="button">Atualizar portas</button></div><small id="desktopPortHint">O App vai sugerir a melhor COM automaticamente.</small></div>
        <div class="desktop-field wide" id="desktopEndpointSection" style="display:none;"><label for="desktopEndpointInput">Endpoint Wi‑Fi</label><input id="desktopEndpointInput" type="text" autocomplete="off"></div>
      </div>
      <div class="desktop-actions">
        <button id="desktopConnect" type="button">Conectar</button>
        <button id="desktopRefresh" type="button">Atualizar</button>
        <button id="desktopStart" type="button">Iniciar leitura</button>
        <button id="desktopStop" type="button">Parar leitura</button>
        <button id="desktopDisconnect" type="button">Desconectar</button>
      </div>
    `;
    panel.insertBefore(shell, topbar.nextSibling);
  }

  async function bootstrapDesktop() {
    injectStyles();
    injectLayout();
    desktopState.bootstrap = await window.aioDesktop.getBootstrap();
    const defaultConfig = desktopState.bootstrap.defaultConfig || {};
    desktopState.hardwareId = defaultConfig.hardwareId || desktopState.hardwareId;
    desktopState.communicationMode = defaultConfig.communicationMode || desktopState.communicationMode;
    desktopState.pin = defaultConfig.pin || desktopState.pin;
    desktopState.deviceId = defaultConfig.deviceId || desktopState.deviceId;
    desktopState.endpointUrl = defaultConfig.endpointUrl || desktopState.endpointUrl;
    desktopState.portPath = defaultConfig.portPath || desktopState.portPath;
    desktopState.baudRate = Number(defaultConfig.baudRate || desktopState.baudRate);
    bindEvents();
    renderFields();
    await renderSerialPorts();
    setDesktopStatus("Runtime desktop pronto para USB, COM, Bluetooth SPP e Wi‑Fi.", "ok");
    desktopState.unsubscribeSample = window.aioDesktop.onSample((sample) => {
      desktopState.connected = true;
      applySample(sample);
      setDesktopStatus(`Amostra recebida de ${sample.deviceId || "AIO"}.`, "ok");
    });
    desktopState.unsubscribeStatus = window.aioDesktop.onStatus(async (status) => {
      desktopState.connected = Boolean(status.connected);
      desktopState.reading = Boolean(status.reading);
      if (status.portPath) {
        desktopState.portPath = status.portPath;
        if (serialSectionVisible()) {
          await renderSerialPorts();
        }
      }
      if (status.message) {
        setDesktopStatus(status.message, status.connected ? "ok" : "idle");
      }
    });
    pushReplace();
  }

  if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", bootstrapDesktop, { once: true });
  } else {
    bootstrapDesktop();
  }
})();