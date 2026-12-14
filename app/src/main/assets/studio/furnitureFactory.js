import * as THREE from '../three/build/three.module.min.js';
import { GLTFLoader } from '../three/jsm/loaders/GLTFLoader.js';
import { DRACOLoader } from '../three/jsm/loaders/DRACOLoader.js';
import { getPbrMaterial } from './pbrTextures.js';

const gltfLoader = new GLTFLoader();
const dracoLoader = new DRACOLoader();
dracoLoader.setDecoderPath('../three/draco/');
gltfLoader.setDRACOLoader(dracoLoader);

const customModelCache = new Map();

export const FURNITURE_CATALOG = {
  sofa_3seat: { name: '现代三人沙发', width: 2.2, depth: 0.92, height: 0.78, defaultFabric: 'fabric_linen_cream', price: 3800 },
  sofa_l_shape: { name: 'L型转角沙发', width: 2.7, depth: 1.6, height: 0.78, defaultFabric: 'fabric_tech_gray', price: 5600 },
  coffee_table: { name: '原木圆角茶几', width: 1.2, depth: 0.65, height: 0.42, defaultFabric: 'fabric_linen_cream', price: 1280 },
  tv_console: { name: '实木电视柜组合', width: 1.9, depth: 0.44, height: 1.25, defaultFabric: 'fabric_tech_gray', price: 4200 },
  bed_double: { name: '软包双人床(1.8m)', width: 1.9, depth: 2.15, height: 1.05, defaultFabric: 'fabric_boucle_ivory', price: 4900 },
  wardrobe: { name: '通顶双门衣柜', width: 1.6, depth: 0.6, height: 2.35, defaultFabric: 'fabric_linen_cream', price: 5200 },
  dining_set: { name: '北欧四人餐桌椅', width: 1.5, depth: 1.2, height: 0.75, defaultFabric: 'fabric_linen_cream', price: 3400 },
  kitchen_island: { name: '开放式岛台橱柜', width: 1.8, depth: 0.85, height: 0.9, defaultFabric: 'fabric_linen_cream', price: 6400 },
  desk_work: { name: '建筑师书桌椅', width: 1.4, depth: 0.78, height: 0.76, defaultFabric: 'fabric_leather_caramel', price: 2150 },
  floor_lamp: { name: '黄铜钓鱼落地灯', width: 0.55, depth: 0.55, height: 1.85, defaultFabric: 'fabric_linen_cream', price: 980 },
  rug_woven: { name: '手工编织地毯', width: 2.6, depth: 1.8, height: 0.02, defaultFabric: 'fabric_linen_cream', price: 860 },
  plant_monstera: { name: '陶瓷盆琴叶榕', width: 0.52, depth: 0.52, height: 1.4, defaultFabric: 'fabric_linen_cream', price: 360 },
};

const woodOakMat = new THREE.MeshStandardMaterial({ color: '#B88B58', roughness: 0.52, metalness: 0.05 });
const woodWalnutMat = new THREE.MeshStandardMaterial({ color: '#5A3D28', roughness: 0.45, metalness: 0.06 });
const brassMat = new THREE.MeshStandardMaterial({ color: '#C9A25B', roughness: 0.25, metalness: 0.85 });
const matteBlackMat = new THREE.MeshStandardMaterial({ color: '#23272D', roughness: 0.45, metalness: 0.6 });
const marbleMat = new THREE.MeshStandardMaterial({ color: '#F0EEE9', roughness: 0.22, metalness: 0.05 });
const ceramicMat = new THREE.MeshStandardMaterial({ color: '#E8E3DA', roughness: 0.6, metalness: 0.02 });
const leafMat = new THREE.MeshStandardMaterial({ color: '#4B724E', roughness: 0.65, metalness: 0.02, side: THREE.DoubleSide });
const screenMat = new THREE.MeshStandardMaterial({ color: '#14181F', roughness: 0.15, metalness: 0.4 });

function addBox(group, w, h, d, x, y, z, mat, isFabric = false) {
  const geo = new THREE.BoxGeometry(w, h, d);
  const mesh = new THREE.Mesh(geo, mat);
  mesh.position.set(x, y, z);
  mesh.castShadow = true;
  mesh.receiveShadow = true;
  if (isFabric) mesh.userData.isFabricTarget = true;
  group.add(mesh);
  return mesh;
}

export function buildProceduralFurniture(modelId, fabricId) {
  const group = new THREE.Group();
  const fabricMat = getPbrMaterial(fabricId || FURNITURE_CATALOG[modelId]?.defaultFabric || 'fabric_linen_cream', 'fabric');

  switch (modelId) {
    case 'sofa_3seat': {
      // Base frame + 4 legs
      addBox(group, 2.1, 0.08, 0.86, 0, 0.14, 0, woodOakMat);
      [[-0.95, -0.36], [0.95, -0.36], [-0.95, 0.36], [0.95, 0.36]].forEach(([lx, lz]) => {
        addBox(group, 0.05, 0.1, 0.05, lx, 0.05, lz, woodOakMat);
      });
      // Seat cushions
      [-0.63, 0, 0.63].forEach((cx) => {
        addBox(group, 0.61, 0.2, 0.78, cx, 0.28, 0.04, fabricMat, true);
      });
      // Backrest & armrests (back faces -Z so wall-snap aligns back cleanly!)
      addBox(group, 2.16, 0.52, 0.16, 0, 0.52, -0.36, fabricMat, true);
      addBox(group, 0.16, 0.42, 0.88, -1.0, 0.41, 0, fabricMat, true);
      addBox(group, 0.16, 0.42, 0.88, 1.0, 0.41, 0, fabricMat, true);
      // Throw pillows
      const p1 = addBox(group, 0.36, 0.32, 0.12, -0.72, 0.52, -0.2, getPbrMaterial('fabric_terracotta' in {} ? 'fabric_terracotta' : 'fabric_leather_caramel', 'fabric'));
      p1.rotation.x = -0.2;
      break;
    }

    case 'sofa_l_shape': {
      addBox(group, 2.66, 0.08, 0.86, 0, 0.14, -0.35, woodOakMat);
      addBox(group, 0.92, 0.08, 1.56, 0.87, 0.14, 0, woodOakMat);
      // Main seats + chaise lounge
      addBox(group, 1.68, 0.2, 0.78, -0.44, 0.28, -0.31, fabricMat, true);
      addBox(group, 0.88, 0.2, 1.48, 0.87, 0.28, 0.02, fabricMat, true);
      // Back & arms
      addBox(group, 2.68, 0.52, 0.16, 0, 0.52, -0.71, fabricMat, true);
      addBox(group, 0.16, 0.42, 0.88, -1.26, 0.41, -0.35, fabricMat, true);
      addBox(group, 0.16, 0.42, 1.56, 1.26, 0.41, 0, fabricMat, true);
      break;
    }

    case 'coffee_table': {
      const top = new THREE.Mesh(new THREE.CylinderGeometry(0.45, 0.45, 0.04, 24), woodOakMat);
      top.scale.set(1.3, 1, 0.75);
      top.position.set(0, 0.4, 0);
      top.castShadow = true;
      top.receiveShadow = true;
      group.add(top);
      [[-0.36, -0.2], [0.36, -0.2], [-0.36, 0.2], [0.36, 0.2]].forEach(([lx, lz]) => {
        const leg = new THREE.Mesh(new THREE.CylinderGeometry(0.022, 0.016, 0.38, 10), matteBlackMat);
        leg.position.set(lx, 0.19, lz);
        leg.castShadow = true;
        group.add(leg);
      });
      // Decor book & ceramic bowl
      addBox(group, 0.22, 0.03, 0.16, -0.15, 0.435, 0.02, ceramicMat);
      break;
    }

    case 'tv_console': {
      addBox(group, 1.9, 0.34, 0.42, 0, 0.26, 0, woodWalnutMat);
      addBox(group, 1.88, 0.03, 0.44, 0, 0.44, 0, marbleMat);
      [[-0.82, -0.15], [0.82, -0.15], [-0.82, 0.15], [0.82, 0.15]].forEach(([lx, lz]) => {
        addBox(group, 0.04, 0.09, 0.04, lx, 0.045, lz, brassMat);
      });
      // TV panel
      addBox(group, 1.24, 0.72, 0.035, 0, 0.9, -0.06, screenMat);
      addBox(group, 0.36, 0.02, 0.18, 0, 0.465, -0.04, matteBlackMat);
      addBox(group, 0.06, 0.1, 0.04, 0, 0.51, -0.06, matteBlackMat);
      break;
    }

    case 'bed_double': {
      // Base frame
      addBox(group, 1.86, 0.22, 2.08, 0, 0.16, 0.02, woodOakMat);
      // Upholstered headboard at -Z
      addBox(group, 1.92, 1.05, 0.14, 0, 0.525, -0.98, fabricMat, true);
      // Mattress
      addBox(group, 1.78, 0.22, 1.98, 0, 0.38, 0.02, new THREE.MeshStandardMaterial({ color: '#F7F5F0', roughness: 0.9 }));
      // Duvet
      addBox(group, 1.8, 0.1, 1.38, 0, 0.47, 0.33, fabricMat, true);
      // Pillows
      addBox(group, 0.65, 0.14, 0.42, -0.44, 0.55, -0.68, ceramicMat);
      addBox(group, 0.65, 0.14, 0.42, 0.44, 0.55, -0.68, ceramicMat);
      break;
    }

    case 'wardrobe': {
      addBox(group, 1.6, 2.35, 0.58, 0, 1.175, 0, woodOakMat);
      addBox(group, 0.78, 2.26, 0.03, -0.4, 1.175, 0.295, ceramicMat);
      addBox(group, 0.78, 2.26, 0.03, 0.4, 1.175, 0.295, ceramicMat);
      // Brass handles
      addBox(group, 0.025, 0.42, 0.03, -0.05, 1.18, 0.32, brassMat);
      addBox(group, 0.025, 0.42, 0.03, 0.05, 1.18, 0.32, brassMat);
      break;
    }

    case 'dining_set': {
      // Table
      addBox(group, 1.5, 0.045, 0.88, 0, 0.74, 0, woodOakMat);
      [[-0.64, -0.34], [0.64, -0.34], [-0.64, 0.34], [0.64, 0.34]].forEach(([lx, lz]) => {
        addBox(group, 0.05, 0.72, 0.05, lx, 0.36, lz, woodOakMat);
      });
      // 4 Chairs
      [[-0.36, -0.58, 0], [0.36, -0.58, 0], [-0.36, 0.58, Math.PI], [0.36, 0.58, Math.PI]].forEach(([cx, cz, rot]) => {
        const chair = new THREE.Group();
        addBox(chair, 0.44, 0.05, 0.42, 0, 0.44, 0, fabricMat, true);
        addBox(chair, 0.44, 0.38, 0.04, 0, 0.65, -0.19, woodOakMat);
        [[-0.18, -0.17], [0.18, -0.17], [-0.18, 0.17], [0.18, 0.17]].forEach(([clx, clz]) => {
          addBox(chair, 0.035, 0.43, 0.035, clx, 0.215, clz, woodOakMat);
        });
        chair.position.set(cx, 0, cz);
        chair.rotation.y = rot;
        group.add(chair);
      });
      break;
    }

    case 'kitchen_island': {
      addBox(group, 1.76, 0.86, 0.8, 0, 0.43, 0, woodWalnutMat);
      addBox(group, 1.84, 0.05, 0.88, 0, 0.885, 0, marbleMat);
      // Sink cutout visual + faucet
      addBox(group, 0.52, 0.02, 0.38, -0.35, 0.912, 0, matteBlackMat);
      addBox(group, 0.03, 0.22, 0.03, -0.35, 1.02, -0.22, brassMat);
      addBox(group, 0.03, 0.03, 0.14, -0.35, 1.12, -0.16, brassMat);
      break;
    }

    case 'desk_work': {
      addBox(group, 1.4, 0.04, 0.68, 0, 0.73, -0.05, woodOakMat);
      addBox(group, 0.04, 0.71, 0.62, -0.62, 0.355, -0.05, matteBlackMat);
      addBox(group, 0.04, 0.71, 0.62, 0.62, 0.355, -0.05, matteBlackMat);
      // Monitor
      addBox(group, 0.62, 0.36, 0.025, 0, 0.98, -0.24, screenMat);
      addBox(group, 0.06, 0.14, 0.04, 0, 0.82, -0.24, matteBlackMat);
      // Chair
      addBox(group, 0.46, 0.07, 0.46, 0, 0.45, 0.38, fabricMat, true);
      addBox(group, 0.44, 0.4, 0.06, 0, 0.67, 0.58, fabricMat, true);
      addBox(group, 0.05, 0.42, 0.05, 0, 0.21, 0.38, matteBlackMat);
      break;
    }

    case 'floor_lamp': {
      const base = new THREE.Mesh(new THREE.CylinderGeometry(0.18, 0.2, 0.04, 20), marbleMat);
      base.position.set(0, 0.02, -0.12);
      base.castShadow = true;
      group.add(base);
      const pole = new THREE.Mesh(new THREE.CylinderGeometry(0.014, 0.018, 1.75, 10), brassMat);
      pole.position.set(0, 0.9, -0.12);
      pole.castShadow = true;
      group.add(pole);
      const arm = new THREE.Mesh(new THREE.CylinderGeometry(0.01, 0.01, 0.46, 10), brassMat);
      arm.rotation.x = Math.PI / 3;
      arm.position.set(0, 1.78, 0.06);
      group.add(arm);

      const shadeMat = new THREE.MeshStandardMaterial({
        color: '#F7EFE2',
        emissive: '#FFBE6B',
        emissiveIntensity: 0.15,
        roughness: 0.7,
        side: THREE.DoubleSide,
      });
      const shade = new THREE.Mesh(new THREE.ConeGeometry(0.2, 0.22, 20, 1, true), shadeMat);
      shade.position.set(0, 1.66, 0.22);
      shade.castShadow = true;
      shade.userData.isLampShade = true;
      group.add(shade);

      const lampLight = new THREE.PointLight('#FFC978', 0, 6.5, 1.6);
      lampLight.position.set(0, 1.56, 0.22);
      lampLight.userData.isIndoorLamp = true;
      group.add(lampLight);
      break;
    }

    case 'rug_woven': {
      addBox(group, 2.6, 0.016, 1.8, 0, 0.008, 0, fabricMat, true);
      break;
    }

    case 'plant_monstera': {
      const pot = new THREE.Mesh(new THREE.CylinderGeometry(0.17, 0.13, 0.34, 18), ceramicMat);
      pot.position.set(0, 0.17, 0);
      pot.castShadow = true;
      pot.receiveShadow = true;
      group.add(pot);
      const soil = new THREE.Mesh(new THREE.CylinderGeometry(0.155, 0.155, 0.02, 16), woodWalnutMat);
      soil.position.set(0, 0.33, 0);
      group.add(soil);
      for (let i = 0; i < 7; i++) {
        const angle = (i / 7) * Math.PI * 2;
        const h = 0.65 + (i % 3) * 0.22;
        const stem = new THREE.Mesh(new THREE.CylinderGeometry(0.01, 0.014, h, 6), leafMat);
        stem.position.set(Math.cos(angle) * 0.06, 0.32 + h * 0.45, Math.sin(angle) * 0.06);
        stem.rotation.z = Math.cos(angle) * -0.22;
        stem.rotation.x = Math.sin(angle) * 0.22;
        group.add(stem);

        const leaf = new THREE.Mesh(new THREE.SphereGeometry(0.16, 10, 8), leafMat);
        leaf.scale.set(1.1, 0.12, 1.35);
        leaf.position.set(Math.cos(angle) * 0.18, 0.36 + h * 0.85, Math.sin(angle) * 0.18);
        leaf.rotation.y = -angle;
        leaf.rotation.x = 0.35;
        leaf.castShadow = true;
        group.add(leaf);
      }
      break;
    }

    default: {
      addBox(group, 0.8, 0.8, 0.8, 0, 0.4, 0, fabricMat, true);
    }
  }

  return group;
}

export function applyFabricToFurnitureObject(obj, fabricId) {
  const mat = getPbrMaterial(fabricId, 'fabric');
  obj.traverse((child) => {
    if (child.isMesh && child.userData.isFabricTarget) {
      child.material = mat;
    }
  });
}

function base64ToArrayBuffer(base64) {
  const binaryString = window.atob(base64);
  const len = binaryString.length;
  const bytes = new Uint8Array(len);
  for (let i = 0; i < len; i++) {
    bytes[i] = binaryString.charCodeAt(i);
  }
  return bytes.buffer;
}

export async function registerAndInstantiateGlb(modelKey, base64Data) {
  let templateScene;
  if (customModelCache.has(modelKey)) {
    templateScene = customModelCache.get(modelKey);
  } else {
    const buffer = base64ToArrayBuffer(base64Data);
    const gltf = await new Promise((resolve, reject) => {
      gltfLoader.parse(buffer, '', resolve, reject);
    });
    const root = gltf.scene;
    // Normalize scale so imported furniture fits ~1.2m max dimension if wildly large/small
    const box = new THREE.Box3().setFromObject(root);
    const size = new THREE.Vector3();
    box.getSize(size);
    const maxDim = Math.max(size.x, size.y, size.z, 0.001);
    if (maxDim > 4.0 || maxDim < 0.2) {
      const factor = 1.2 / maxDim;
      root.scale.multiplyScalar(factor);
    }
    root.updateMatrixWorld(true);
    const normBox = new THREE.Box3().setFromObject(root);
    const center = new THREE.Vector3();
    normBox.getCenter(center);
    root.position.set(-center.x, -normBox.min.y, -center.z);

    const wrapper = new THREE.Group();
    wrapper.add(root);
    wrapper.traverse((c) => {
      if (c.isMesh) {
        c.castShadow = true;
        c.receiveShadow = true;
      }
    });
    customModelCache.set(modelKey, wrapper);
    templateScene = wrapper;
  }

  const clone = templateScene.clone(true);
  return clone;
}
