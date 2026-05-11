const fs = require('fs');
const path = require('path');
const sharp = require('sharp');

const outDir = path.join(__dirname, '..', 'assets', 'banners');
fs.mkdirSync(outDir, { recursive: true });

const svg = (width, height, body) => `
<svg width="${width}" height="${height}" viewBox="0 0 ${width} ${height}" xmlns="http://www.w3.org/2000/svg">
  <defs>
    <filter id="softGlow" x="-40%" y="-40%" width="180%" height="180%">
      <feGaussianBlur stdDeviation="7" result="blur"/>
      <feColorMatrix in="blur" type="matrix" values="0 0 0 0 0.18 0 0 0 0 0.45 0 0 0 0 1 0 0 0 .75 0"/>
      <feMerge><feMergeNode/><feMergeNode in="SourceGraphic"/></feMerge>
    </filter>
    <filter id="violetGlow" x="-40%" y="-40%" width="180%" height="180%">
      <feGaussianBlur stdDeviation="9" result="blur"/>
      <feColorMatrix in="blur" type="matrix" values="0 0 0 0 .65 0 0 0 0 .1 0 0 0 0 .95 0 0 0 .9 0"/>
      <feMerge><feMergeNode/><feMergeNode in="SourceGraphic"/></feMerge>
    </filter>
    <filter id="hardShadow" x="-20%" y="-20%" width="140%" height="140%">
      <feDropShadow dx="0" dy="8" stdDeviation="0" flood-color="#0b0712" flood-opacity="0.95"/>
      <feDropShadow dx="0" dy="14" stdDeviation="4" flood-color="#000000" flood-opacity="0.65"/>
    </filter>
    <linearGradient id="blueStone" x1="0" x2="0" y1="0" y2="1">
      <stop offset="0" stop-color="#e4f2ff"/>
      <stop offset=".18" stop-color="#85bdff"/>
      <stop offset=".52" stop-color="#3482ef"/>
      <stop offset=".54" stop-color="#1450aa"/>
      <stop offset="1" stop-color="#092a71"/>
    </linearGradient>
    <linearGradient id="purpleStone" x1="0" x2="0" y1="0" y2="1">
      <stop offset="0" stop-color="#f7a4ff"/>
      <stop offset=".2" stop-color="#c74cff"/>
      <stop offset=".58" stop-color="#8023b8"/>
      <stop offset=".6" stop-color="#4f1579"/>
      <stop offset="1" stop-color="#2a0e45"/>
    </linearGradient>
    <linearGradient id="goldStone" x1="0" x2="0" y1="0" y2="1">
      <stop offset="0" stop-color="#fff4ad"/>
      <stop offset=".28" stop-color="#ffd34d"/>
      <stop offset=".62" stop-color="#b87912"/>
      <stop offset=".64" stop-color="#764900"/>
      <stop offset="1" stop-color="#3b2600"/>
    </linearGradient>
    <pattern id="grid" width="31" height="31" patternUnits="userSpaceOnUse">
      <path d="M 31 0 L 0 0 0 31" fill="none" stroke="#ffffff" stroke-width="1.2" opacity=".16"/>
    </pattern>
  </defs>
  ${body}
</svg>`;

function gridBackground(width, height, accent = '#7025ff') {
  return `
    <rect width="${width}" height="${height}" fill="#030611"/>
    <rect width="${width}" height="${height}" fill="url(#grid)"/>
    <radialGradient id="orb${width}${height}" cx="50%" cy="68%" r="60%">
      <stop offset="0" stop-color="${accent}" stop-opacity=".55"/>
      <stop offset=".46" stop-color="${accent}" stop-opacity=".16"/>
      <stop offset="1" stop-color="#000000" stop-opacity="0"/>
    </radialGradient>
    <rect width="${width}" height="${height}" fill="url(#orb${width}${height})"/>
    <rect width="${width}" height="${height}" fill="#000" opacity=".12"/>
  `;
}

function stars(cx, y) {
  return [-165, -82, 0, 82, 165].map((offset) => `
    <text x="${cx + offset}" y="${y}" text-anchor="middle" font-family="Arial Black, sans-serif" font-size="25" fill="#ffe94d" filter="url(#softGlow)">★</text>
  `).join('');
}

function blockText(text, x, y, size, fill, stroke, shadow = true) {
  const filter = shadow ? 'filter="url(#hardShadow)"' : '';
  const style = `font-family: Impact, Arial Black, sans-serif; font-size:${size}px; font-weight:900; letter-spacing:1px`;
  return `
    <text x="${x}" y="${y + 12}" text-anchor="middle" style="${style}" fill="#061226" stroke="#071020" stroke-width="18" ${filter}>${text}</text>
    <text x="${x}" y="${y + 6}" text-anchor="middle" style="${style}" fill="#ffffff" stroke="${stroke}" stroke-width="13">${text}</text>
    <text x="${x}" y="${y}" text-anchor="middle" style="${style}" fill="${fill}" stroke="#ffffff" stroke-width="4">${text}</text>
    <text x="${x}" y="${y - size * .34}" text-anchor="middle" style="${style}" fill="#ffffff" opacity=".25">${text}</text>
  `;
}

function pixelHighlights(x, y, width, blocks, color = '#ffffff') {
  let out = '';
  for (let i = 0; i < blocks; i++) {
    const bx = x + (i * width / blocks) + (i % 3) * 4;
    out += `<rect x="${bx}" y="${y + (i % 2) * 13}" width="${Math.max(14, width / blocks * .35)}" height="13" fill="${color}" opacity=".18"/>`;
  }
  return out;
}

function pill(x, y, w, h, text, fill = '#9944d8', fontSize = 27) {
  return `
    <rect x="${x}" y="${y}" width="${w}" height="${h}" rx="${h / 2}" fill="#15091f" opacity=".85"/>
    <rect x="${x + 3}" y="${y + 3}" width="${w - 6}" height="${h - 6}" rx="${(h - 6) / 2}" fill="${fill}" stroke="#2d1740" stroke-width="4"/>
    <text x="${x + w / 2}" y="${y + h / 2 + 9}" text-anchor="middle" font-family="Arial Black, sans-serif" font-size="${fontSize}" font-weight="900" fill="#fff">${text}</text>
  `;
}

const bannerOne = svg(980, 300, `
  <rect width="980" height="300" fill="#020915"/>
  <radialGradient id="deepBlue" cx="50%" cy="25%" r="75%">
    <stop offset="0" stop-color="#143e7d" stop-opacity=".55"/>
    <stop offset=".45" stop-color="#061d38" stop-opacity=".5"/>
    <stop offset="1" stop-color="#000000" stop-opacity="1"/>
  </radialGradient>
  <rect width="980" height="300" fill="url(#deepBlue)"/>
  <path d="M370 -60 L630 -60 L730 300 L270 300 Z" fill="#ffffff" opacity=".035"/>
  <path d="M0 236 H980 V300 H0 Z" fill="#051b36" opacity=".68"/>
  ${stars(490, 75)}
  <g filter="url(#softGlow)">${blockText('CLOVIC', 490, 155, 70, 'url(#blueStone)', '#0a5ed8')}</g>
  ${pixelHighlights(250, 112, 480, 13)}
  <rect x="354" y="168" width="272" height="34" rx="6" fill="#020813" opacity=".68"/>
  <text x="490" y="193" text-anchor="middle" font-family="Arial Black, sans-serif" font-size="27" font-weight="900" fill="#f4f8ff" stroke="#1356bc" stroke-width="3">BOUNTY HUNTER</text>
  <text x="490" y="228" text-anchor="middle" font-family="Inter, Arial, sans-serif" font-size="23" font-weight="800" fill="#ffffff">Track. Hunt. Claim.</text>
  <text x="490" y="257" text-anchor="middle" font-family="Inter, Arial, sans-serif" font-size="22" font-weight="900" fill="#20a7ff">Dynamic Tiers • Wanted Posters • Underworld Compass</text>
`);

const bannerTwo = svg(980, 490, `
  ${gridBackground(980, 490, '#8f2cff')}
  <rect x="7" y="7" width="966" height="476" fill="none" stroke="#ffffff" stroke-width="8"/>
  <g>
    <rect x="-10" y="24" width="185" height="82" rx="36" fill="#fe2f31" stroke="#65131a" stroke-width="4"/>
    <text x="82" y="76" text-anchor="middle" font-family="Arial Black, sans-serif" font-size="38" fill="#fff" stroke="#000" stroke-width="1">1.20+</text>
  </g>
  <g filter="url(#violetGlow)">
    ${blockText('BOUNTY', 490, 162, 95, 'url(#purpleStone)', '#1b1025')}
    ${pixelHighlights(266, 80, 450, 14, '#ffd2ff')}
    ${blockText('HUNTER', 490, 286, 88, 'url(#goldStone)', '#3a2200')}
  </g>
  ${pill(54, 365, 260, 72, 'VAULT ECONOMY', '#9944d8', 26)}
  ${pill(360, 360, 260, 82, 'DYNAMIC TIERS', '#9944d8', 26)}
  ${pill(680, 365, 260, 72, 'WANTED POSTERS', '#9944d8', 25)}
  <circle cx="889" cy="98" r="19" fill="#a64dff" filter="url(#violetGlow)"/>
  <rect x="923" y="72" width="42" height="42" rx="5" fill="#8a39ea" transform="rotate(45 944 93)" filter="url(#violetGlow)"/>
  <text x="873" y="102" font-family="Arial Black, sans-serif" font-size="35" fill="#ffd34d">⌁</text>
`);

const bannerThree = svg(1200, 360, `
  <rect width="1200" height="360" fill="#05060a"/>
  <radialGradient id="redBlue" cx="42%" cy="44%" r="80%">
    <stop offset="0" stop-color="#4b0e26" stop-opacity=".55"/>
    <stop offset=".35" stop-color="#082d57" stop-opacity=".44"/>
    <stop offset="1" stop-color="#000000" stop-opacity="1"/>
  </radialGradient>
  <rect width="1200" height="360" fill="url(#redBlue)"/>
  <rect x="36" y="37" width="1128" height="286" fill="none" stroke="#1a9bff" stroke-width="3" opacity=".55"/>
  <rect x="50" y="51" width="1100" height="258" fill="none" stroke="#ffffff" stroke-width="1" opacity=".18"/>
  <g transform="translate(120 50)">
    <path d="M70 18 L170 18 L210 70 L170 122 L70 122 L30 70 Z" fill="#1b2538" stroke="#ffffff" stroke-width="4"/>
    <path d="M81 45 H159 V95 H81 Z" fill="#ffd34d"/>
    <path d="M98 25 H142 V110 H98 Z" fill="#8f52ff"/>
    <text x="120" y="83" text-anchor="middle" font-family="Arial Black, sans-serif" font-size="32" fill="#fff">$</text>
  </g>
  <g filter="url(#softGlow)">
    ${blockText('CLOVIC', 560, 137, 60, 'url(#blueStone)', '#0d4eb6')}
    ${blockText('BOUNTYHUNTER', 760, 201, 54, 'url(#goldStone)', '#442700')}
  </g>
  <text x="720" y="238" text-anchor="middle" font-family="Arial Black, sans-serif" font-size="24" fill="#f3f7ff" stroke="#06080d" stroke-width="4">UNDERWORLD COMPASS • SURVIVAL REWARDS • REGION SAFETY</text>
  <g>
    <rect x="370" y="270" width="710" height="52" rx="26" fill="#08101f" stroke="#2b7dff" stroke-width="2"/>
    <text x="725" y="306" text-anchor="middle" font-family="Arial Black, sans-serif" font-size="27" fill="#ffffff">ENTERPRISE PAPER 1.20+ BOUNTY SYSTEM</text>
  </g>
`);

async function writeBanner(fileName, markup) {
  const outputPath = path.join(outDir, fileName);
  await sharp(Buffer.from(markup)).png().toFile(outputPath);
  console.log(outputPath);
}

Promise.all([
  writeBanner('clovic-bountyhunter-wide.png', bannerOne),
  writeBanner('clovic-bountyhunter-marketplace.png', bannerTwo),
  writeBanner('clovic-bountyhunter-feature.png', bannerThree),
]).catch((error) => {
  console.error(error);
  process.exit(1);
});
