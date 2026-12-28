const { app, BrowserWindow, Menu, net, protocol, shell } = require('electron');
const path = require('node:path');
const { pathToFileURL } = require('node:url');

const DIST = path.join(__dirname, '..', 'dist');
const HOME = 'app://coinface/index.html';

protocol.registerSchemesAsPrivileged([
  { scheme: 'app', privileges: { standard: true, secure: true, supportFetchAPI: true, stream: true } },
]);

let window = null;

/** Links open in the player's browser, never inside the game. */
function openOutside(url) {
  if (url.startsWith('https://')) shell.openExternal(url);
}

function serve(request) {
  const file = path.normalize(path.join(DIST, decodeURIComponent(new URL(request.url).pathname)));
  if (!file.startsWith(DIST + path.sep)) return new Response('Not found', { status: 404 });
  return net.fetch(pathToFileURL(file).toString());
}

function open() {
  window = new BrowserWindow({
    width: 1000,
    height: 760,
    minWidth: 400,
    minHeight: 520,
    title: 'Mr.CoinFace App',
    backgroundColor: '#fff9eb',
    webPreferences: { autoplayPolicy: 'no-user-gesture-required' },
  });
  window.webContents.setWindowOpenHandler(({ url }) => {
    openOutside(url);
    return { action: 'deny' };
  });
  window.webContents.on('will-navigate', (event) => {
    event.preventDefault();
    openOutside(event.url);
  });
  window.on('closed', () => { window = null; });
  window.loadURL(HOME);
}

// A second copy would fight over the saved progress, so bring the first one forward instead.
if (!app.requestSingleInstanceLock()) {
  app.quit();
} else {
  app.on('second-instance', () => {
    if (!window) return;
    if (window.isMinimized()) window.restore();
    window.focus();
  });
  Menu.setApplicationMenu(null);
  app.whenReady().then(() => {
    protocol.handle('app', serve);
    open();
  });
  app.on('window-all-closed', () => app.quit());
}
