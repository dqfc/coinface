import assert from 'node:assert/strict';
import test from 'node:test';
import { Game } from '../src/game.js';

const STEP = 1 / 60;

for (const [width, height] of [[1000, 720], [400, 500], [1920, 1040], [500, 1000]]) {
  test(`a careful player can keep going at ${width}x${height}`, () => {
    let seed = 7;
    const game = new Game(() => (seed = (seed * 16807) % 2147483647) / 2147483647);
    game.resize(width, height);
    game.flap();
    for (let i = 0; i < 60 * 60 && !game.crashed; i++) {
      const next = game.pipes.find((p) => p.x + game.capW > game.birdX);
      const target = (next?.center ?? height / 2) + game.gap * 0.28;
      if (game.birdY + game.birdSize > target && game.velocity > 0) game.flap();
      game.update(STEP);
    }
    assert.equal(game.crashed, false, `crashed at ${game.score}`);
    assert.ok(game.score > 20, `only scored ${game.score}`);
  });
}

test('waits for the first flap, then falls and crashes', () => {
  const game = new Game();
  game.resize(1000, 720);
  for (let i = 0; i < 300; i++) game.update(STEP);
  assert.equal(game.started, false);
  assert.equal(game.crashed, false);
  game.flap();
  for (let i = 0; i < 300; i++) game.update(STEP);
  assert.equal(game.crashed, true);
  assert.equal(game.score, 0);
});

test('hitting a pipe crashes', () => {
  const game = new Game();
  game.resize(1000, 720);
  game.flap();
  game.pipes = [{ x: game.birdX, center: 600, scored: false }];
  game.birdY = 100;
  game.update(STEP);
  assert.equal(game.crashed, true);
});
