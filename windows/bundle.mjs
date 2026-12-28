// Puts the finished page in dist/. Pictures and music come from the Android app, so there is only one copy.
import { build } from 'esbuild';
import { cp, mkdir, readdir, rm } from 'node:fs/promises';

const res = new URL('../app/src/main/res/', import.meta.url);
const dist = new URL('dist/', import.meta.url);

await rm(dist, { recursive: true, force: true });
await mkdir(new URL('assets/', dist), { recursive: true });
for (const folder of ['drawable/', 'drawable-nodpi/', 'raw/']) {
  for (const file of await readdir(new URL(folder, res))) {
    await cp(new URL(folder + file, res), new URL('assets/' + file, dist));
  }
}
await cp(new URL('src/index.html', import.meta.url), new URL('index.html', dist));
await build({
  entryPoints: { app: new URL('src/app.js', import.meta.url).pathname.replace(/^\/([A-Za-z]:)/, '$1') },
  outdir: new URL('.', dist).pathname.replace(/^\/([A-Za-z]:)/, '$1'),
  bundle: true,
  format: 'esm',
  minify: true,
  legalComments: 'linked',
  loader: { '.woff2': 'file', '.woff': 'empty', '.md': 'text' },
});
