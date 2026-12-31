// The look of the iOS and web versions: the same as the Android app, with its plain gray buttons.
import './look-plain.css';
import { el } from './el.js';

// The label is for VoiceOver, which would spell out words in capitals.
export const button = (kind, text, onclick, { className = '', ...props } = {}) =>
  el('button', { onclick, ariaLabel: text, className: `${kind} ${className}`, ...props }, text);

export function musicSwitch(on, change) {
  const text = () => `Music: ${on ? 'on' : 'off'}`;
  const toggle = button('filled', text(), () => {
    on = !on;
    toggle.textContent = toggle.ariaLabel = text();
    change(on);
  });
  return toggle;
}

export const progress = () => '';
