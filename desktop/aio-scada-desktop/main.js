const fs = require("fs");
const path = require("path");
const { app, BrowserWindow, ipcMain } = require("electron");
const { DesktopAnalogService } = require("./src/main/desktopAnalogService");

const analogService = new DesktopAnalogService();
let mainWindow = null;

function chartRuntimePath() {
  if (app.isPackaged) {
    return path.join(process.resourcesPath, "chart-runtime", "chart.html");
  }
  return path.resolve(__dirname, "..", "..", "packages", "chart-runtime", "chart.html");
}

function windowIconPath() {
  const devIcon = path.join(__dirname, "build-resources", "icon.png");
  return fs.existsSync(devIcon) ? devIcon : undefined;
}

function loadRuntime(windowInstance) {
  const runtimePath = chartRuntimePath();
  if (!fs.existsSync(runtimePath)) {
    const html = `
      <html lang="pt-BR">
        <body style="margin:0;background:#0d1724;color:#e8eef5;font-family:Segoe UI, sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;">
          <div style="max-width:760px;padding:24px;line-height:1.6;">
            <h1 style="margin-top:0;color:#00c853;">AIO SCADA Desktop</h1>
            <p>O runtime gráfico não foi encontrado.</p>
            <p><strong>Caminho esperado:</strong><br>${runtimePath}</p>
          </div>
        </body>
      </html>
    `;
    windowInstance.loadURL(`data:text/html;charset=utf-8,${encodeURIComponent(html)}`);
    return;
  }

  windowInstance.loadFile(runtimePath).catch((error) => {
    const html = `
      <html lang="pt-BR">
        <body style="margin:0;background:#0d1724;color:#e8eef5;font-family:Segoe UI, sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;">
          <div style="max-width:760px;padding:24px;line-height:1.6;">
            <h1 style="margin-top:0;color:#00c853;">AIO SCADA Desktop</h1>
            <p>Falha ao carregar o runtime gráfico.</p>
            <p><strong>Detalhe:</strong><br>${error?.message || error}</p>
            <p><strong>Caminho:</strong><br>${runtimePath}</p>
          </div>
        </body>
      </html>
    `;
    windowInstance.loadURL(`data:text/html;charset=utf-8,${encodeURIComponent(html)}`);
  });
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 1480,
    height: 940,
    minWidth: 1120,
    minHeight: 760,
    backgroundColor: "#0d1724",
    title: "AIO SCADA Desktop",
    icon: windowIconPath(),
    autoHideMenuBar: true,
    webPreferences: {
      preload: path.join(__dirname, "preload.js"),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: false
    }
  });

  loadRuntime(mainWindow);

  analogService.on("sample", (sample) => {
    mainWindow?.webContents.send("aio:sample", sample);
  });

  analogService.on("status", (status) => {
    mainWindow?.webContents.send("aio:status", status);
  });

  mainWindow.webContents.on("did-fail-load", (_event, errorCode, errorDescription, validatedURL) => {
    console.error("Falha ao carregar desktop runtime:", errorCode, errorDescription, validatedURL);
  });

  mainWindow.on("closed", () => {
    mainWindow = null;
  });
}

ipcMain.handle("aio:get-bootstrap", async () => analogService.getBootstrap());
ipcMain.handle("aio:list-serial-ports", async (_event, selection) => analogService.listSerialPorts(selection));
ipcMain.handle("aio:connect", async (_event, config) => analogService.connect(config));
ipcMain.handle("aio:disconnect", async () => analogService.disconnect());
ipcMain.handle("aio:refresh-now", async () => analogService.refreshNow());
ipcMain.handle("aio:start-polling", async (_event, intervalMs) => analogService.startPolling(intervalMs));
ipcMain.handle("aio:stop-polling", async () => analogService.stopPolling());

app.whenReady().then(() => {
  app.setAppUserModelId("br.com.dmakerlabs.aioscada");
  createWindow();
  app.on("activate", () => {
    if (BrowserWindow.getAllWindows().length === 0) {
      createWindow();
    }
  });
});

app.on("window-all-closed", async () => {
  await analogService.disconnect();
  if (process.platform !== "darwin") {
    app.quit();
  }
});