// The flying game's rules, the same as FlyView on Android. It draws nothing, so it can be tested on its own.
const PIPE_SHAPE = 421 / 559; // height / width of pipe.jpg

export class Game {
  constructor(random = Math.random) {
    this.random = random;
    this.resize(1, 1);
  }

  /** Starts over, because every size depends on the window. */
  resize(width, height) {
    const s = Math.min(width, height);
    this.width = width;
    this.height = height;
    this.birdSize = s * 0.14;
    this.birdX = width * 0.28;
    this.pipeW = s * 0.2;
    this.capW = this.pipeW * 1.15;
    this.capH = this.capW * PIPE_SHAPE;
    this.gap = Math.max(height * 0.27, this.birdSize * 3.2);
    // Based on the shorter side, so wide windows get more pipes instead of longer waits.
    this.spacing = s * 0.8;
    this.speed = s * 0.5;
    this.gravity = height * 2.4;
    this.flapVelocity = -height * 0.72;
    this.reset();
  }

  reset() {
    this.pipes = [];
    this.birdY = this.height / 2 - this.birdSize / 2;
    this.velocity = 0;
    this.score = 0;
    this.started = false;
    this.crashed = false;
    this.idleTime = 0;
  }

  flap() {
    if (this.crashed) return;
    if (!this.started) {
      this.started = true;
      this.spawn(this.width + this.pipeW);
    }
    this.velocity = this.flapVelocity;
  }

  spawn(x) {
    const margin = this.capH + this.birdSize * 0.5;
    const min = margin + this.gap / 2;
    const max = this.height - margin - this.gap / 2;
    this.pipes.push({ x, center: max > min ? min + this.random() * (max - min) : this.height / 2, scored: false });
  }

  /** The four solid parts of a pipe: body and cap above the gap, cap and body below it. */
  parts(pipe) {
    const { pipeW, capW, capH, height } = this;
    const capX = pipe.x - (capW - pipeW) / 2;
    const top = pipe.center - this.gap / 2;
    const bottom = pipe.center + this.gap / 2;
    return [
      { x: pipe.x, y: 0, w: pipeW, h: top - capH },
      { x: capX, y: top - capH, w: capW, h: capH },
      { x: capX, y: bottom, w: capW, h: capH },
      { x: pipe.x, y: bottom + capH, w: pipeW, h: height - bottom - capH },
    ];
  }

  get angle() {
    if (!this.started) return 0;
    return Math.min(70, Math.max(-25, (this.velocity / -this.flapVelocity) * 35));
  }

  update(dt) {
    if (this.crashed) return;
    if (!this.started) {
      this.idleTime += dt;
      this.birdY = this.height / 2 - this.birdSize / 2 + Math.sin(this.idleTime * 5) * this.birdSize * 0.15;
      return;
    }
    this.velocity += this.gravity * dt;
    this.birdY += this.velocity * dt;
    if (this.birdY < 0) {
      this.birdY = 0;
      this.velocity = 0;
    }

    for (const pipe of this.pipes) pipe.x -= this.speed * dt;
    this.pipes = this.pipes.filter((pipe) => pipe.x + this.capW >= 0);
    const last = this.pipes.at(-1);
    if (!last) this.spawn(this.width + this.pipeW);
    else if (last.x < this.width + this.pipeW - this.spacing) this.spawn(last.x + this.spacing);

    const inset = this.birdSize * 0.12;
    const left = this.birdX + inset;
    const right = this.birdX + this.birdSize - inset;
    const top = this.birdY + inset;
    const bottom = this.birdY + this.birdSize - inset;
    let hit = this.birdY + this.birdSize >= this.height;
    for (const pipe of this.pipes) {
      if (!pipe.scored && pipe.x + this.pipeW < this.birdX) {
        pipe.scored = true;
        this.score++;
      }
      for (const p of this.parts(pipe)) {
        if (p.h > 0 && left < p.x + p.w && p.x < right && top < p.y + p.h && p.y < bottom) hit = true;
      }
    }
    this.crashed = hit;
  }
}
