// Puts the finished page in dist/, or in ../ios/web/ with "node bundle.mjs ios".
// Pictures and music come from the Android app, so there is only one copy.
import { build } from 'esbuild';
import { execFile } from 'node:child_process';
import { cp, mkdir, readdir, rm } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import { promisify } from 'node:util';

const res = new URL('../app/src/main/res/', import.meta.url);
const ios = process.argv[2] === 'ios';
const dist = new URL(ios ? '../ios/web/' : 'dist/', import.meta.url);
const path = (name, base) => fileURLToPath(new URL(name, base));

/** iPhones only play Ogg since iOS 18.4. The menu music stays lossless, because AAC adds silence that breaks its loop. */
function convert(file) {
  const codec = file === 'menu.ogg' ? ['alac'] : ['aac', '-b:a', '96k'];
  const to = path('assets/' + file.replace('.ogg', '.m4a'), dist);
  return promisify(execFile)('ffmpeg', ['-v', 'error', '-i', path('raw/' + file, res), '-vn', '-c:a', ...codec, '-movflags', '+faststart', to]);
}

await rm(dist, { recursive: true, force: true });
await mkdir(new URL('assets/', dist), { recursive: true });
for (const folder of ['drawable/', 'drawable-nodpi/', 'raw/']) {
  const files = await readdir(new URL(folder, res));
  await Promise.all(files.map((file) => (ios && file.endsWith('.ogg')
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
  conditions: ios ? ['ios'] : [], // picks the look, see "imports" in package.json
  target: ios ? 'safari16.4' : 'chrome140',
  define: { MUSIC_TYPE: ios ? '"m4a"' : '"ogg"' },
  loader: { '.woff2': 'file', '.woff': 'empty', '.md': 'text' },
});
