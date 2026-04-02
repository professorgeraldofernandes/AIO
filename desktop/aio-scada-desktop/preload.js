const { contextBridge, ipcRenderer } = require("electron");

contextBridge.exposeInMainWorld("aioDesktop", {
  isAvailable: true,
  getBootstrap: () => ipcRenderer.invoke("aio:get-bootstrap"),
  listSerialPorts: (selection) => ipcRenderer.invoke("aio:list-serial-ports", selection),
  connect: (config) => ipcRenderer.invoke("aio:connect", config),
  disconnect: () => ipcRenderer.invoke("aio:disconnect"),
  refreshNow: () => ipcRenderer.invoke("aio:refresh-now"),
  startPolling: (intervalMs) => ipcRenderer.invoke("aio:start-polling", intervalMs),
  stopPolling: () => ipcRenderer.invoke("aio:stop-polling"),
  onSample: (callback) => {
    const listener = (_event, payload) => callback(payload);
    ipcRenderer.on("aio:sample", listener);
    return () => ipcRenderer.removeListener("aio:sample", listener);
  },
  onStatus: (callback) => {
    const listener = (_event, payload) => callback(payload);
    ipcRenderer.on("aio:status", listener);
    return () => ipcRenderer.removeListener("aio:status", listener);
  }
});