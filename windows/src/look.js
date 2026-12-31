// The Windows look: Material 3. The iOS and web versions use look-plain.js instead.
import '@material/web/button/filled-button.js';
import '@material/web/button/filled-tonal-button.js';
import '@material/web/button/text-button.js';
import '@material/web/progress/linear-progress.js';
import '@material/web/switch/switch.js';
import { el } from './el.js';

export const button = (kind, text, onclick, props) => el(`md-${kind}-button`, { onclick, ...props }, text);

export function musicSwitch(on, change) {
  const toggle = el('md-switch', { selected: on, icons: true, ariaLabel: 'Music' });
  toggle.addEventListener('change', () => change(toggle.selected));
  return el('label', { className: 'row' }, 'Music', toggle);
}

export const progress = (value, name) => el('md-linear-progress', { value, ariaLabel: `${name} progress` });
