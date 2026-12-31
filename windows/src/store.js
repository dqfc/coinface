// Everything the game remembers, saved on this computer.
export const AD_PRICE = 10;

// Cheapest first. The ids are saved, so don't rename them.
export const ICONS = [
  { id: 'COIN', name: 'Mr.CoinFace', rarity: 'Starter', color: '#616161', image: 'coinface', price: 0 },
  { id: 'DOOR', name: 'Mr.DoorFace', rarity: 'Common', color: '#6d4c41', image: 'doorface', price: 1 },
  { id: 'BRICK', name: 'Mr.BrickFace', rarity: 'Uncommon', color: '#2e7d32', image: 'brickface', price: 2 },
  { id: 'APPLE', name: 'Mr.AppleFace', rarity: 'Rare', color: '#1565c0', image: 'appleface', price: 3 },
  { id: 'HAIR', name: 'Mr.HairFace', rarity: 'Super rare', color: '#00838f', image: 'hairface', price: 4 },
  { id: 'BOOK', name: 'Mr.BookFace', rarity: 'Epic', color: '#7b1fa2', image: 'bookface', price: 5 },
  { id: 'BELARUS', name: 'Belarus', rarity: 'Super epic', color: '#ad1457', image: 'belarus', price: 6 },
  { id: 'PHONE', name: 'Mr.Phone', rarity: 'Legendary', color: '#bf5000', image: 'phone', price: 7 },
  { id: 'DOLLAR', name: 'Mr.DollarFace', rarity: 'Exotic', color: '#33691e', image: 'dollarface', price: 8 },
  { id: 'FOENEM', name: 'Mr.FoenemFace', rarity: 'Mythic', color: '#c62828', image: 'foenemface', price: 9 },
  { id: 'PARAGRAPH', name: 'Mr.Paragraph', rarity: 'Celestial', color: '#283593', image: 'paragraph', price: 15 },
  { id: 'CRAIG', name: 'Mr.CraigFace', rarity: 'Godly', color: '#6a1b9a', image: 'craigface', price: 20 },
];

export const picture = (icon) => `assets/${icon.image}.png`;

const number = (key) => Number(localStorage.getItem(key)) || 0;

export const adsWatched = (icon) => number('ads_' + icon.id);
export const isUnlocked = (icon) => adsWatched(icon) >= icon.price;
export const equip = (icon) => localStorage.setItem('icon', icon.id);
export const equipped = () =>
  ICONS.find((icon) => icon.id === localStorage.getItem('icon') && isUnlocked(icon)) ?? ICONS[0];

/** Counts one ad towards the icon and equips it once it is paid for. Returns true if that unlocked it. */
export function addAd(icon) {
  if (isUnlocked(icon)) return false;
  localStorage.setItem('ads_' + icon.id, adsWatched(icon) + 1);
  if (!isUnlocked(icon)) return false;
  equip(icon);
  return true;
}

export const coins = () => number('coins');
export const addCoins = (amount) => localStorage.setItem('coins', Math.max(0, coins() + amount));

export const musicOn = () => localStorage.getItem('music') !== 'off';
export const setMusicOn = (on) => localStorage.setItem('music', on ? 'on' : 'off');
