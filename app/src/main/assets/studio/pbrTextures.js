import * as THREE from '../three/build/three.module.min.js';

const materialCache = new Map();

export const MATERIAL_CATALOG = {
  // Wall Paints
  paint_warm_ivory: { name: '暖白乳胶漆', category: 'wall', color: '#F4F1EA', roughness: 0.88, metalness: 0.0, pricePerUnit: 38 },
  paint_oat_beige: { name: '燕麦米白', category: 'wall', color: '#E5DDD0', roughness: 0.86, metalness: 0.0, pricePerUnit: 42 },
  paint_sage_gray: { name: '莫兰迪灰绿', category: 'wall', color: '#B7C4B8', roughness: 0.85, metalness: 0.0, pricePerUnit: 46 },
  paint_mist_blue: { name: '静谧雾蓝', category: 'wall', color: '#B6C7D4', roughness: 0.85, metalness: 0.0, pricePerUnit: 46 },
  paint_terracotta: { name: '暖陶艺术漆', category: 'wall', color: '#C98A6E', roughness: 0.9, metalness: 0.02, pricePerUnit: 68 },
  paint_slate_gray: { name: '浅岩灰漆', category: 'wall', color: '#8F969E', roughness: 0.84, metalness: 0.02, pricePerUnit: 48 },

  // Floors
  floor_oak_herringbone: { name: '橡木鱼骨拼', category: 'floor', type: 'herringbone', base: '#C79B6B', accent: '#B28352', roughness: 0.52, pricePerUnit: 268 },
  floor_ash_plank: { name: '北欧白蜡木', category: 'floor', type: 'wood_plank', base: '#DFCAA8', accent: '#CEB48E', roughness: 0.56, pricePerUnit: 228 },
  floor_walnut_plank: { name: '黑胡桃实木', category: 'floor', type: 'wood_plank', base: '#6F4E37', accent: '#583C28', roughness: 0.48, pricePerUnit: 320 },
  floor_terrazzo: { name: '哑光水磨石', category: 'floor', type: 'terrazzo', base: '#EAE5DC', accent: '#B8B0A4', roughness: 0.38, pricePerUnit: 185 },
  floor_marble_tile: { name: '爵士白大理石', category: 'floor', type: 'marble', base: '#F2F1EE', accent: '#C6C8CC', roughness: 0.22, pricePerUnit: 295 },
  floor_cement_tile: { name: '素色水泥砖', category: 'floor', type: 'cement', base: '#C8C4BC', accent: '#B2AEA6', roughness: 0.72, pricePerUnit: 145 },

  // Fabrics
  fabric_linen_cream: { name: '米白棉麻', category: 'fabric', color: '#E8E1D5', roughness: 0.92, pricePerUnit: 0 },
  fabric_tech_gray: { name: '浅灰科技布', category: 'fabric', color: '#9BA2A8', roughness: 0.84, pricePerUnit: 0 },
  fabric_velvet_emerald: { name: '墨绿丝绒', category: 'fabric', color: '#395A4F', roughness: 0.78, pricePerUnit: 200 },
  fabric_leather_caramel: { name: '焦糖真皮', category: 'fabric', color: '#A55E37', roughness: 0.42, pricePerUnit: 600 },
  fabric_boucle_ivory: { name: '奶白羊羔绒', category: 'fabric', color: '#F3EEE6', roughness: 0.95, pricePerUnit: 150 },
};

function createCanvas(size = 512) {
  const c = document.createElement('canvas');
  c.width = size;
  c.height = size;
  return c;
}

function makeTexture(canvas, repeatX = 1, repeatY = 1, isColor = true) {
  const tex = new THREE.CanvasTexture(canvas);
  tex.wrapS = THREE.RepeatWrapping;
  tex.wrapT = THREE.RepeatWrapping;
  tex.repeat.set(repeatX, repeatY);
  if (isColor) {
    tex.colorSpace = THREE.SRGBColorSpace;
  }
  tex.anisotropy = 4;
  return tex;
}

function generateWallTextures(hex) {
  const size = 256;
  const albedo = createCanvas(size);
  const ctx = albedo.getContext('2d');
  ctx.fillStyle = hex;
  ctx.fillRect(0, 0, size, size);

  const bump = createCanvas(size);
  const bctx = bump.getContext('2d');
  bctx.fillStyle = '#808080';
  bctx.fillRect(0, 0, size, size);

  for (let i = 0; i < 3200; i++) {
    const x = Math.random() * size;
    const y = Math.random() * size;
    const r = 1 + Math.random() * 2;
    ctx.fillStyle = Math.random() > 0.5 ? 'rgba(255,255,255,0.03)' : 'rgba(0,0,0,0.03)';
    ctx.fillRect(x, y, r, r);
    const v = 115 + Math.floor(Math.random() * 26);
    bctx.fillStyle = `rgb(${v},${v},${v})`;
    bctx.fillRect(x, y, 2, 2);
  }
  return {
    map: makeTexture(albedo, 1, 1, true),
    bumpMap: makeTexture(bump, 2, 2, false),
  };
}

function generateWoodPlankTextures(baseHex, accentHex, herringbone = false) {
  const size = 512;
  const albedo = createCanvas(size);
  const ctx = albedo.getContext('2d');
  const bump = createCanvas(size);
  const bctx = bump.getContext('2d');

  ctx.fillStyle = baseHex;
  ctx.fillRect(0, 0, size, size);
  bctx.fillStyle = '#909090';
  bctx.fillRect(0, 0, size, size);

  if (herringbone) {
    const step = 64;
    for (let y = -size; y < size * 2; y += step) {
      for (let x = -size; x < size * 2; x += step) {
        const alt = ((Math.floor(x / step) + Math.floor(y / step)) % 2 === 0);
        ctx.save();
        bctx.save();
        ctx.translate(x, y);
        bctx.translate(x, y);
        ctx.rotate(alt ? Math.PI / 4 : -Math.PI / 4);
        bctx.rotate(alt ? Math.PI / 4 : -Math.PI / 4);

        const shade = (Math.random() - 0.5) * 18;
        ctx.fillStyle = alt ? baseHex : accentHex;
        ctx.fillRect(0, 0, step * 1.4, step * 0.45);
        ctx.fillStyle = shade > 0 ? 'rgba(255,255,255,0.06)' : 'rgba(0,0,0,0.06)';
        ctx.fillRect(0, 0, step * 1.4, step * 0.45);

        // wood grain lines
        ctx.strokeStyle = 'rgba(60,35,15,0.12)';
        ctx.lineWidth = 1;
        for (let g = 4; g < step * 0.45; g += 5) {
          ctx.beginPath();
          ctx.moveTo(0, g);
          ctx.lineTo(step * 1.4, g + (Math.random() - 0.5) * 2);
          ctx.stroke();
        }
        // seam
        ctx.strokeStyle = 'rgba(40,25,12,0.35)';
        ctx.strokeRect(0, 0, step * 1.4, step * 0.45);
        bctx.strokeStyle = '#303030';
        bctx.lineWidth = 2;
        bctx.strokeRect(0, 0, step * 1.4, step * 0.45);

        ctx.restore();
        bctx.restore();
      }
    }
  } else {
    const rows = 8;
    const rowH = size / rows;
    for (let r = 0; r < rows; r++) {
      const y = r * rowH;
      const offset = (r % 2) * 160;
      for (let c = -1; c < 3; c++) {
        const x = c * 256 + offset;
        ctx.fillStyle = (r + c) % 2 === 0 ? baseHex : accentHex;
        ctx.fillRect(x, y, 256, rowH);
        ctx.fillStyle = Math.random() > 0.5 ? 'rgba(255,255,255,0.04)' : 'rgba(0,0,0,0.05)';
        ctx.fillRect(x, y, 256, rowH);

        ctx.strokeStyle = 'rgba(40,20,8,0.14)';
        ctx.lineWidth = 1;
        for (let g = 5; g < rowH; g += 6) {
          ctx.beginPath();
          ctx.moveTo(x, y + g);
          ctx.bezierCurveTo(x + 80, y + g + 2, x + 170, y + g - 2, x + 256, y + g);
          ctx.stroke();
        }
        ctx.strokeStyle = 'rgba(30,18,8,0.4)';
        ctx.strokeRect(x, y, 256, rowH);
        bctx.strokeStyle = '#303030';
        bctx.lineWidth = 2;
        bctx.strokeRect(x, y, 256, rowH);
      }
    }
  }

  return {
    map: makeTexture(albedo, 0.45, 0.45, true),
    bumpMap: makeTexture(bump, 0.45, 0.45, false),
  };
}

function generateStoneOrTileTextures(spec) {
  const size = 512;
  const albedo = createCanvas(size);
  const ctx = albedo.getContext('2d');
  const bump = createCanvas(size);
  const bctx = bump.getContext('2d');

  ctx.fillStyle = spec.base;
  ctx.fillRect(0, 0, size, size);
  bctx.fillStyle = '#969696';
  bctx.fillRect(0, 0, size, size);

  if (spec.type === 'terrazzo') {
    const chips = ['#A39B8F', '#C7B8A1', '#7A838A', '#D9CFC1', '#5D656D', '#C67B59'];
    for (let i = 0; i < 420; i++) {
      ctx.fillStyle = chips[i % chips.length];
      ctx.beginPath();
      const cx = Math.random() * size;
      const cy = Math.random() * size;
      const rad = 2 + Math.random() * 8;
      ctx.moveTo(cx, cy);
      for (let k = 1; k <= 5; k++) {
        const a = (k / 5) * Math.PI * 2;
        ctx.lineTo(cx + Math.cos(a) * rad * (0.6 + Math.random() * 0.5), cy + Math.sin(a) * rad * (0.6 + Math.random() * 0.5));
      }
      ctx.closePath();
      ctx.fill();
    }
  } else if (spec.type === 'marble') {
    for (let v = 0; v < 14; v++) {
      ctx.strokeStyle = v % 3 === 0 ? 'rgba(130,136,145,0.22)' : 'rgba(180,182,186,0.28)';
      ctx.lineWidth = 1 + Math.random() * 2.5;
      ctx.beginPath();
      let x = Math.random() * size;
      let y = 0;
      ctx.moveTo(x, y);
      while (y < size) {
        y += 28;
        x += (Math.random() - 0.45) * 40;
        ctx.lineTo(x, y);
      }
      ctx.stroke();
    }
  } else {
    // cement subtle mottling
    for (let i = 0; i < 1800; i++) {
      ctx.fillStyle = Math.random() > 0.5 ? 'rgba(255,255,255,0.04)' : 'rgba(0,0,0,0.04)';
      const r = 4 + Math.random() * 14;
      ctx.beginPath();
      ctx.arc(Math.random() * size, Math.random() * size, r, 0, Math.PI * 2);
      ctx.fill();
    }
  }

  // Tile grout grid (2x2 tiles per 512px)
  const step = 256;
  ctx.strokeStyle = 'rgba(120,115,108,0.42)';
  ctx.lineWidth = 3;
  bctx.strokeStyle = '#383838';
  bctx.lineWidth = 4;
  for (let i = 0; i <= size; i += step) {
    ctx.beginPath(); ctx.moveTo(i, 0); ctx.lineTo(i, size); ctx.stroke();
    ctx.beginPath(); ctx.moveTo(0, i); ctx.lineTo(size, i); ctx.stroke();
    bctx.beginPath(); bctx.moveTo(i, 0); bctx.lineTo(i, size); bctx.stroke();
    bctx.beginPath(); bctx.moveTo(0, i); bctx.lineTo(size, i); bctx.stroke();
  }

  return {
    map: makeTexture(albedo, 0.5, 0.5, true),
    bumpMap: makeTexture(bump, 0.5, 0.5, false),
  };
}

function generateFabricTextures(hex) {
  const size = 256;
  const albedo = createCanvas(size);
  const ctx = albedo.getContext('2d');
  const bump = createCanvas(size);
  const bctx = bump.getContext('2d');

  ctx.fillStyle = hex;
  ctx.fillRect(0, 0, size, size);
  bctx.fillStyle = '#808080';
  bctx.fillRect(0, 0, size, size);

  for (let y = 0; y < size; y += 4) {
    ctx.fillStyle = (y % 8 === 0) ? 'rgba(255,255,255,0.04)' : 'rgba(0,0,0,0.04)';
    ctx.fillRect(0, y, size, 2);
    bctx.fillStyle = (y % 8 === 0) ? '#A0A0A0' : '#686868';
    bctx.fillRect(0, y, size, 2);
  }
  for (let x = 0; x < size; x += 4) {
    ctx.fillStyle = (x % 8 === 0) ? 'rgba(255,255,255,0.03)' : 'rgba(0,0,0,0.03)';
    ctx.fillRect(x, 0, 2, size);
  }

  return {
    map: makeTexture(albedo, 4, 4, true),
    bumpMap: makeTexture(bump, 4, 4, false),
  };
}

export function getPbrMaterial(materialId, fallbackCategory = 'wall') {
  if (materialCache.has(materialId)) {
    return materialCache.get(materialId);
  }
  const spec = MATERIAL_CATALOG[materialId] || (
    fallbackCategory === 'floor' ? MATERIAL_CATALOG.floor_oak_herringbone :
    fallbackCategory === 'fabric' ? MATERIAL_CATALOG.fabric_linen_cream :
    MATERIAL_CATALOG.paint_warm_ivory
  );

  let mat;
  if (spec.category === 'wall') {
    const tex = generateWallTextures(spec.color);
    mat = new THREE.MeshStandardMaterial({
      map: tex.map,
      bumpMap: tex.bumpMap,
      bumpScale: 0.008,
      roughness: spec.roughness,
      metalness: spec.metalness,
    });
  } else if (spec.category === 'floor') {
    const tex = (spec.type === 'herringbone' || spec.type === 'wood_plank')
      ? generateWoodPlankTextures(spec.base, spec.accent, spec.type === 'herringbone')
      : generateStoneOrTileTextures(spec);
    mat = new THREE.MeshStandardMaterial({
      map: tex.map,
      bumpMap: tex.bumpMap,
      bumpScale: 0.015,
      roughness: spec.roughness,
      metalness: 0.04,
    });
  } else {
    const tex = generateFabricTextures(spec.color);
    mat = new THREE.MeshStandardMaterial({
      map: tex.map,
      bumpMap: tex.bumpMap,
      bumpScale: 0.012,
      roughness: spec.roughness,
      metalness: 0.02,
    });
  }

  materialCache.set(materialId, mat);
  return mat;
}
