// Puts the finished page in dist/ for Windows, in ../ios/web/ with "node bundle.mjs ios", or in ../web/ with
// "node bundle.mjs web", which is what the gh-pages branch holds.
// Pictures and music come from the Android app, so there is only one copy.
import { build } from 'esbuild';
import { execFile } from 'node:child_process';
import { cp, mkdir, readdir, rm, writeFile } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { promisify } from 'node:util';

const res = new URL('../app/src/main/res/', import.meta.url);
// iPhones only play Ogg since iOS 18.4, so the music gets converted. The menu music stays lossless, because
// MP3 and AAC add silence that breaks its loop.
const targets = {
  windows: { folder: 'dist/', menu: 'ogg', game: 'ogg', browsers: ['chrome140'] },
  ios: { folder: '../ios/web/', menu: 'm4a', game: 'm4a', browsers: ['safari16.4'], look: 'plain' },
  web: { folder: '../web/', menu: 'flac', game: 'mp3', browsers: ['chrome111', 'firefox113', 'safari16.4'], look: 'plain' },
};
const name = process.argv[2] ?? 'windows';
const target = targets[name];
if (!target) throw new Error(`Unknown target ${name}`);
const dist = new URL(target.folder, import.meta.url);
const path = (name, base) => fileURLToPath(new URL(name, base));

function convert(file) {
  const [type, codec] = file === 'menu.ogg'
    ? [target.menu, { m4a: ['alac'], flac: ['flac', '-sample_fmt', 's16'] }[target.menu]]
    : [target.game, { m4a: ['aac', '-b:a', '96k'], mp3: ['libmp3lame', '-b:a', '96k'] }[target.game]];
  const to = path('assets/' + file.replace('.ogg', '.' + type), dist);
  const start = type === 'm4a' ? ['-movflags', '+faststart'] : [];
  return promisify(execFile)('ffmpeg', ['-v', 'error', '-i', path('raw/' + file, res), '-vn', '-c:a', ...codec, ...start, to]);
}

await rm(dist, { recursive: true, force: true });
await mkdir(new URL('assets/', dist), { recursive: true });
for (const folder of ['drawable/', 'drawable-nodpi/', 'raw/']) {
  const files = await readdir(new URL(folder, res));
  await Promise.all(files.map((file) => (name !== 'windows' && file.endsWith('.ogg')
    ? convert(file)
    : cp(new URL(folder + file, res), new URL('assets/' + file, dist)))));
}
await cp(new URL('src/index.html', import.meta.url), new URL('index.html', dist));
await build({
  entryPoints: { app: path('src/app.js', import.meta.url) },
  outdir: path('.', dist),
  bundle: true,
  format: 'esm',
  minify: true,
  legalComments: 'linked',
  conditions: target.look ? [target.look] : [], // picks the look, see "imports" in package.json
  target: target.browsers,
  define: {
    TARGET: JSON.stringify(name),
    MENU_TYPE: JSON.stringify(target.menu),
    GAME_TYPE: JSON.stringify(target.game),
  },
  loader: { '.woff2': 'file', '.woff': 'empty', '.md': 'text' },
});
if (name === 'web') await writeFile(new URL('.nojekyll', dist), ''); // GitHub Pages should serve the files as they are
