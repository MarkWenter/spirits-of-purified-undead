import { existsSync, mkdirSync, writeFileSync } from 'node:fs';
import { clamp, fbm, smooth, TAU, tileFbm } from '../.tools/pixelfx/src/core/math.js';
import { encodePNG } from '../.tools/pixelfx/tools/lib/png.mjs';

// 12 cyclic heads pointing left. Last row holds a trail cross-section and a spark.
// The renderer follows the flight path, so only the short flare rotates with the head.
const size = 256, tile = 64;
const pixels = Buffer.alloc(size * size * 4);
const ramp = ['341754','631897','ac31da','f75798','ff7342','ffa358',
  'ffd397','fff5d2','fffef9'].map(h => Buffer.from(h,'hex'));
const bell = x => Math.exp(-x*x);
function put(i, color, alpha) {
  pixels.set(color, i);
  pixels[i+3] = Math.round(255 * Math.round(32*clamp(alpha))/32);
}

for (let f=0; f<12; f++) {
  const t = f/12, w = TAU*t;
  for (let v=0; v<tile; v++) for (let u=0; u<tile; u++) {
    const x = u-31.5, y = v-31.5, r = Math.hypot(x,y), a = Math.atan2(y,x);
    const s = Math.sin(w), c = Math.cos(w);
    const grain = fbm(.41*x-.63*s,.41*y+.63*c,91);
    const wave = tileFbm(6*a/TAU-t, .17*r-3*t,6,3,16);
    const ring = r + 2.6*wave + 1.2*Math.sin(3*a+w) - .11*x;
    const curl = .5 + .5*Math.sin(3*a-w+.36*r+1.6*wave);
    const outer = bell((ring-20)/4.2)*(.14+.51*curl);
    let color = ramp[curl>.76 ? 1 : 0];
    let alpha = outer + .34*bell(r/19);
    // Two broken, counter-rotating violet crescents.
    if ((Math.abs(ring-22)<.85 && curl>.64) ||
        (Math.abs(ring-17)<.7 && Math.sin(4*a+w)>.64)) {
      color = ramp[curl>.88 ? 2 : 1]; alpha = .52;
    }
    const heat = r - 1.6*Math.sin(5*a+w+.23*r) - grain*5.1 - wave*4.6;
    const back = smooth(0,8,x)*(1-smooth(9,30,x));
    const plume = Math.max(
      bell((y+.58*x+2.7*s+wave*2.6)/(2+2*back)),
      bell((y+.16*x+c+grain)/(1.1+back)),
      .56*bell((y-.37*x-1.8*c+wave*2.6)/(1.3+back))*(1-smooth(10,24,x))
    ) * back;
    const flame = Math.max(1-smooth(5,17,heat), plume*(1+.63*grain));
    if (flame>.09) {
      color = ramp[flame>.85 ? 6 : flame>.63 ? 5 : flame>.33 ? 4 : 3];
      alpha = Math.max(alpha,.16+flame);
    }
    const core = r - grain*1.3 - .45*Math.sin(2*w);
    if (core < 7) {
      color = ramp[core<4.8 ? 8 : core<6 ? 7 : 6];
      alpha = 1;
    }
    if (r>8 && r<18 && grain+.7*wave>.49) {color = ramp[5]; alpha=.86;}
    // Embers shear away from the advancing rim, with short gaps of cool violet.
    if (r>8 && r<21 && grain > .44 && Math.sin(8*a-w)>.15) {
      color = ramp[grain>.57 ? 7 : 4];
      alpha = .91;
    }
    if (x>6 && x<25 && Math.abs(y+1+s+x*.15)<.55 && wave>-.12) {
      color = ramp[6]; alpha = Math.max(alpha,.82);
    }
    put(((v+(f>>2)*tile)*size+u+(f%4)*tile)*4,color,alpha);
  }
}

for (let y=0; y<tile; y++) for (let x=0; x<tile; x++) {
  const i = 4*((192+y)*size+x), dy = (y-31.5)/32, dx = (x-31.5)/32;
  put(i, ramp[Math.abs(dy)<.10 ? 3 : Math.abs(dy)<.34 ? 2 : 1],
      .58*bell(dy*2.2)+.36*bell(dy*9));
  const d = Math.abs(dx)*1.25+Math.abs(dy)*.82;
  put(i+tile*4, d<.21 ? [255,239,255] : d<.37 ? [250,116,255] : [185,44,255],
      d<.37 ? 1 : .84*bell(Math.hypot(dx,dy)*2.25));
}
const png = encodePNG(size,size,pixels);
for (const host of ['','1.21.1neoforge版本/']) {
  if (host && !existsSync(new URL('../'+host+'src/main/resources/',import.meta.url))) continue;
  const path = host+'src/main/resources/assets/purified_undead/textures/entity/eleine_orb.png';
  writeFileSync(new URL('../'+path,import.meta.url),png);
}
if (process.argv.includes('--preview')) {
  const dest = new URL('../outputs/eleine-qa/',import.meta.url);
  mkdirSync(dest,{recursive:true});
  const preview = Buffer.alloc(768*576*4);
  for (let y=0; y<576; y++) for (let x=0; x<768; x++) {
    const i = (Math.floor(y/3)*size+Math.floor(x/3))*4, a = pixels[i+3]/255;
    const bg = y<384 ? [37,23,25] : [143,177,201], j = (y*768+x)*4;
    for (let b=0; b<3; b++) preview[j+b] = Math.round(pixels[i+b]*a+bg[b]*(1-a));
    preview[j+3] = 255;
  }
  writeFileSync(new URL('contact.png',dest),encodePNG(768,576,preview));
}
