// Gera os ícones e a abertura do app a partir de um desenho só (usa o sharp).
const sharp = require('sharp'), fs = require('fs'), path = require('path');
const RES = path.join(__dirname, 'android/app/src/main/res');
const folha = (tam, escala) => { // folha com as teclas, centrada num quadrado de 100
  const t = `translate(50 50) scale(${escala}) translate(-49.500 -50)`;
  return `<g transform="${t}"><path d="M30 17h29l15 14v46a6 6 0 0 1-6 6H30a6 6 0 0 1-6-6V23a6 6 0 0 1 6-6z" fill="#fff"/><path d="M59 17v14h15z" fill="#9fdcd2"/><g fill="#0b7a6d"><rect x="33" y="38" width="9" height="12" rx="2.500"/><rect x="45" y="38" width="9" height="12" rx="2.500"/><rect x="33" y="57" width="9" height="12" rx="2.500"/><rect x="45" y="57" width="9" height="12" rx="2.500"/><rect x="57" y="57" width="9" height="12" rx="2.500"/></g></g>`;
};
const svg = (miolo, fundo = '', w = 100, h = 100) => Buffer.from(`<svg xmlns="http://www.w3.org/2000/svg" width="${w * 10}" height="${h * 10}" viewBox="0 0 ${w} ${h}">${fundo}${miolo}</svg>`);
const DENS = { mdpi: 1, hdpi: 1.5, xhdpi: 2, xxhdpi: 3, xxxhdpi: 4 };
(async () => {
  for (const [d, f] of Object.entries(DENS)) {
    const m = path.join(RES, `mipmap-${d}`);
    await sharp(svg(folha(100, 0.62))).resize(108 * f, 108 * f).png().toFile(`${m}/ic_launcher_foreground.png`);
    await sharp(svg(folha(100, 0.95), '<rect x="4" y="4" width="92" height="92" rx="22" fill="#0b7a6d"/>')).resize(48 * f, 48 * f).png().toFile(`${m}/ic_launcher.png`);
    await sharp(svg(folha(100, 0.8), '<circle cx="50" cy="50" r="46" fill="#0b7a6d"/>')).resize(48 * f, 48 * f).png().toFile(`${m}/ic_launcher_round.png`);
  }
  for (const dir of fs.readdirSync(RES).filter((x) => x.startsWith('drawable'))) {
    const p = path.join(RES, dir, 'splash.png');
    if (!fs.existsSync(p)) continue;
    const { width: w, height: h } = await sharp(p).metadata(), l = Math.round(Math.min(w, h) * 0.34);
    const ic = await sharp(svg(folha(100, 0.95), '<rect width="100" height="100" rx="24" fill="#0b7a6d"/>')).resize(l, l).png().toBuffer();
    const out = await sharp({ create: { width: w, height: h, channels: 4, background: '#090d16' } }).composite([{ input: ic, gravity: 'center' }]).png().toBuffer();
    fs.writeFileSync(p, out);
  }
  await sharp(svg(folha(100, 0.95), '<rect width="100" height="100" fill="#0b7a6d"/>')).resize(512, 512).png().toFile(process.argv[2] || 'icone-512.png');
})();
