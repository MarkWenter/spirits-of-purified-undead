import { writeFileSync } from 'node:fs';
import { tileFbm, smooth, TAU } from '../.tools/pixelfx/src/core/math.js';
import { encodePNG } from '../.tools/pixelfx/tools/lib/png.mjs';

// Two ramps share the exact same cut and grain. Twelve 256x64 tiles per
// variant keep the old 256x1536 footprint. U wraps along the direction of cut.
const width = 256, height = 64, frames = 12;
const rgba = Buffer.alloc(width * height * frames * 2 * 4);
const ramps = [
  ['481648','842997','a946da','cf6cf5','fa9cfd','ff6099','ff947a','ffcb9d','fff8e0'],
  ['434971','6675a2','99a9da','badcfa','e2f9ff','c5ddfc','e5f6ff','fff9e8','ffffff']
].map(r => r.map(hex => Buffer.from(hex, 'hex')));
const sat = x => Math.max(0, Math.min(1, x));
const ridge = (x, center, radius) => sat(1 - Math.abs(x - center) / radius);

for (let frame = 0; frame < frames; frame++) {
  const t = frame / frames, phase = TAU * t;
  for (let x = 0; x < width; x++) {
    const u = x / width;
    const d = tileFbm(9*u - .5*Math.sin(phase), Math.cos(phase), 9, 0, 72);
    const curl = Math.sin(TAU*(u*7 - t) + d*2);
    for (let y = 0; y < height; y++) {
      // Inward distance in texels from the fixed cutting line.
      const v = 57 - y;
      const lane = u*9 - .45*Math.sin(phase) + v*.044 + curl*.18;
      const n = tileFbm(lane, v*.091 + Math.sin(phase)*.36, 9, 0, 5);
      const fold = Math.sin(TAU*(lane*1.35 + u*.85 - t + n*.4));
      const ash = smooth(.04, .36, n + fold*.13 + d*.22);
      const veil = 1 - smooth(9, 48, v - d*11);
      // Three separated hairlines with torn, wind-swept islands between.
      const stream = ridge(v, 19 + 4*curl + 8*d, 2.3) * smooth(-.27,.19,n);
      const echo = ridge(v, 11 + 2*d, 1.7);
      const seam = ridge(v, 7.5 + d, 1.5);
      const split = Math.max(stream, echo * (.58+.32*curl), seam*.65);
      let shade = 1 + Math.round(2.6*ash + .45*fold);
      let opacity = veil * (.27 + .67*ash) * (.85+.15*fold);
      if (split > .25) { shade = split > .62 ? 5 : 4; opacity = Math.max(opacity, .22 + .66*split); }
      if (v < 7) {
        shade = v < -2 ? 5 : v < 0 ? 6 : v < 3 ? 8 : v < 5 ? 7 : 5;
        opacity = v < 0 ? .89*sat(1+v/6) : v > 5 ? .53 : 1;
      }
      // The final row is reserved for untextured bevels and glints.
      for (let variant = 0; variant < 2; variant++) {
        const i = (((variant*frames+frame)*height+y)*width+x)*4;
        const c = ramps[variant][shade];
        const alpha = Math.round(24*sat(opacity))/24;
        rgba.set(y === height-1 ? [255,255,255,255] :
          [c[0],c[1],c[2],Math.round(alpha*255)],i);
      }
    }
  }
}
writeFileSync(new URL('../src/main/resources/assets/purified_undead/textures/entity/ferin_slash_dynamic.png', import.meta.url),
  encodePNG(width,height*frames*2,rgba));
