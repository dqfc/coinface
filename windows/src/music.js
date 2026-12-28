// Background music, which picks up where it stopped.
import { musicOn } from './store.js';

const VOLUME = 0.5;
const MENU_SECONDS = 10; // menu.ogg repeats exactly every 10 seconds. The file runs slightly longer.

const context = new AudioContext();
const volume = new GainNode(context, { gain: VOLUME });
volume.connect(context.destination);

let wanted = null; // 'menu', 'game' or null
let menuSound = null;
let menuSource = null;
let menuStarted = 0;
let menuOffset = 0;

const tracks = ['bgm1', 'bgm2', 'bgm3'];
let track = 0;
const player = new Audio(`assets/${tracks[track]}.ogg`);
player.volume = VOLUME;
player.addEventListener('ended', () => {
  track = (track + 1) % tracks.length;
  player.src = `assets/${tracks[track]}.ogg`;
  if (wanted === 'game') player.play().catch(console.warn);
});

async function startMenu() {
  menuSound ??= fetch('assets/menu.ogg').then((r) => r.arrayBuffer()).then((data) => context.decodeAudioData(data));
  const buffer = await menuSound;
  if (wanted !== 'menu' || menuSource) return;
  menuSource = new AudioBufferSourceNode(context, { buffer, loop: true, loopStart: 0, loopEnd: MENU_SECONDS });
  menuSource.connect(volume);
  menuSource.start(0, menuOffset);
  menuStarted = context.currentTime;
}

/** Plays 'menu' or 'game' music, or nothing. Asking for what is already playing changes nothing. */
export function play(kind) {
  const next = musicOn() ? kind : null;
  if (next === wanted) return;
  wanted = next;
  if (next !== 'menu' && menuSource) {
    menuOffset = (menuOffset + context.currentTime - menuStarted) % MENU_SECONDS;
    menuSource.stop();
    menuSource = null;
  }
  if (next !== 'game') player.pause();
  if (next === 'menu') startMenu().catch(console.warn);
  if (next === 'game') player.play().catch(console.warn);
}

export const playing = () => ({ kind: wanted, menu: menuSource !== null, game: !player.paused });
