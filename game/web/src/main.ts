const canvas = document.getElementById('game') as HTMLCanvasElement;
const ctx = canvas.getContext('2d')!;

function frame(t: number): void {
  const dpr = Math.min(window.devicePixelRatio || 1, 3);
  const w = Math.round(window.innerWidth * dpr);
  const h = Math.round(window.innerHeight * dpr);
  if (canvas.width !== w || canvas.height !== h) {
    canvas.width = w;
    canvas.height = h;
  }
  ctx.fillStyle = '#05060f';
  ctx.fillRect(0, 0, w, h);
  const r = Math.min(w, h) * (0.12 + 0.02 * Math.sin(t / 400));
  ctx.fillStyle = '#7ad7ff';
  ctx.beginPath();
  ctx.arc(w / 2, h / 2, r, 0, Math.PI * 2);
  ctx.fill();
  requestAnimationFrame(frame);
}
requestAnimationFrame(frame);
