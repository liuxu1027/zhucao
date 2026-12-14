import * as THREE from '../three/build/three.module.min.js';
import { OrbitControls } from '../three/jsm/controls/OrbitControls.js';
import { TransformControls } from '../three/jsm/controls/TransformControls.js';
import { RoomEnvironment } from '../three/jsm/environments/RoomEnvironment.js';
import { buildArchitecture } from './floorPlanBuilder.js';
import { buildProceduralFurniture, applyFabricToFurnitureObject, registerAndInstantiateGlb, FURNITURE_CATALOG } from './furnitureFactory.js';

const container = document.getElementById('canvas-container');
const labelsLayer = document.getElementById('labels-layer');

const renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: 'high-performance' });
renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
renderer.setSize(container.clientWidth, container.clientHeight);
renderer.shadowMap.enabled = true;
renderer.shadowMap.type = THREE.PCFSoftShadowMap;
renderer.toneMapping = THREE.ACESFilmicToneMapping;
renderer.toneMappingExposure = 1.05;
container.insertBefore(renderer.domElement, labelsLayer);

const scene = new THREE.Scene();
scene.background = new THREE.Color('#FAF8F5');

const pmremGenerator = new THREE.PMREMGenerator(renderer);
const envRT = pmremGenerator.fromScene(new RoomEnvironment(), 0.04);
scene.environment = envRT.texture;
scene.environmentIntensity = 0.55;

// Cameras
const perspCamera = new THREE.PerspectiveCamera(48, container.clientWidth / container.clientHeight, 0.1, 150);
perspCamera.position.set(7.5, 7.2, 8.5);

const orthoFrustum = 11;
const aspect = container.clientWidth / Math.max(1, container.clientHeight);
const orthoCamera = new THREE.OrthographicCamera(
  (-orthoFrustum * aspect) / 2,
  (orthoFrustum * aspect) / 2,
  orthoFrustum / 2,
  -orthoFrustum / 2,
  0.1,
  100
);
orthoCamera.position.set(0, 20, 0);
orthoCamera.up.set(0, 0, -1);
orthoCamera.lookAt(0, 0, 0);

let activeCamera = perspCamera;

// Controls
const orbitControls = new OrbitControls(perspCamera, renderer.domElement);
orbitControls.enableDamping = true;
orbitControls.dampingFactor = 0.08;
orbitControls.maxPolarAngle = Math.PI / 2 - 0.03;
orbitControls.minDistance = 2.0;
orbitControls.maxDistance = 32.0;

const transformControls = new TransformControls(perspCamera, renderer.domElement);
transformControls.setSize(0.85);
scene.add(transformControls.getHelper ? transformControls.getHelper() : transformControls);

// Lighting Rig
const hemiLight = new THREE.HemisphereLight('#FFFDF8', '#D8D0C5', 0.85);
scene.add(hemiLight);

const sunLight = new THREE.DirectionalLight('#FFF6E8', 1.65);
sunLight.position.set(8, 12, 6);
sunLight.castShadow = true;
sunLight.shadow.mapSize.set(2048, 2048);
sunLight.shadow.camera.near = 1;
sunLight.shadow.camera.far = 36;
sunLight.shadow.camera.left = -10;
sunLight.shadow.camera.right = 10;
sunLight.shadow.camera.top = 10;
sunLight.shadow.camera.bottom = -10;
sunLight.shadow.bias = -0.0005;
scene.add(sunLight);

const indoorDownlight1 = new THREE.PointLight('#FFD79A', 0, 12, 1.5);
indoorDownlight1.position.set(-1.5, 2.55, -0.5);
const indoorDownlight2 = new THREE.PointLight('#FFD79A', 0, 12, 1.5);
indoorDownlight2.position.set(2.0, 2.55, 1.2);
const indoorSpot = new THREE.SpotLight('#FFE3B3', 0, 14, Math.PI / 3, 0.5, 1.4);
indoorSpot.position.set(0, 2.65, 0);
scene.add(indoorDownlight1, indoorDownlight2, indoorSpot);

// Drafting Grid & Ground Plane
const gridHelper = new THREE.GridHelper(24, 48, '#C8C0B4', '#E5DFD5');
gridHelper.position.y = -0.002;
scene.add(gridHelper);

const groundRayPlane = new THREE.Mesh(
  new THREE.PlaneGeometry(40, 40),
  new THREE.MeshBasicMaterial({ visible: false })
);
groundRayPlane.rotation.x = -Math.PI / 2;
scene.add(groundRayPlane);

// Scene Roots
let archRoot = new THREE.Group();
const furnitureRoot = new THREE.Group();
const measureRoot = new THREE.Group();
const previewRoot = new THREE.Group();
scene.add(archRoot, furnitureRoot, measureRoot, previewRoot);

// State
let currentDoc = null;
let is2D = false;
let showCeiling = false;
let activeTool = 'select'; // 'select' | 'draw_wall' | 'add_door' | 'add_window' | 'measure'
let transformMode = 'translate'; // 'translate' | 'rotate' | 'scale'
let wallSnapEnabled = true;
let selectedId = null; // furniture id, wall id, or opening id
let selectedType = null; // 'furniture' | 'wall' | 'opening'
let wallMeshes = [];
let openingMeshes = [];
let floorMeshes = [];
const furnitureObjects = new Map();

// Interactive drawing / measuring temp states
let wallDrawStart = null;
let wallDrawEnd = null;
let measureStart = null;
let pointerDownPos = { x: 0, y: 0 };

const raycaster = new THREE.Raycaster();
const ndc = new THREE.Vector2();

function emitToAndroid(type, payload = {}) {
  try {
    if (window.AndroidBridge && typeof window.AndroidBridge.onEvent === 'function') {
      window.AndroidBridge.onEvent(JSON.stringify({ type, ...payload }));
    }
  } catch (e) {
    console.warn('AndroidBridge error:', e);
  }
}

function setTransformAxisForMode() {
  if (transformMode === 'translate') {
    transformControls.setMode('translate');
    transformControls.showX = true;
    transformControls.showY = false;
    transformControls.showZ = true;
  } else if (transformMode === 'rotate') {
    transformControls.setMode('rotate');
    transformControls.showX = false;
    transformControls.showY = true;
    transformControls.showZ = false;
  } else {
    transformControls.setMode('scale');
    transformControls.showX = true;
    transformControls.showY = true;
    transformControls.showZ = true;
  }
}

transformControls.addEventListener('dragging-changed', (event) => {
  orbitControls.enabled = !event.value;
  if (!event.value && selectedType === 'furniture' && selectedId) {
    const obj = furnitureObjects.get(selectedId);
    if (obj) {
      if (wallSnapEnabled && transformMode === 'translate') {
        snapObjectToNearestWall(obj);
      }
      obj.position.y = 0;
      emitToAndroid('furnitureTransformed', {
        id: selectedId,
        x: round3(obj.position.x),
        y: round3(obj.position.y),
        z: round3(obj.position.z),
        rotationY: round3(obj.rotation.y),
        scale: round3((obj.scale.x + obj.scale.z) / 2),
      });
    }
  }
});

transformControls.addEventListener('objectChange', () => {
  if (selectedType === 'furniture' && selectedId) {
    const obj = furnitureObjects.get(selectedId);
    if (!obj) return;
    if (transformMode === 'scale') {
      // Uniform scale clamp
      const avg = THREE.MathUtils.clamp((obj.scale.x + obj.scale.y + obj.scale.z) / 3, 0.4, 2.5);
      obj.scale.set(avg, avg, avg);
    } else if (transformMode === 'translate') {
      obj.position.y = 0;
      if (wallSnapEnabled) {
        snapObjectToNearestWall(obj);
      }
    }
  }
});

function snapObjectToNearestWall(obj) {
  if (!currentDoc || !currentDoc.walls || currentDoc.walls.length === 0) return;
  const box = new THREE.Box3().setFromObject(obj);
  const size = new THREE.Vector3();
  box.getSize(size);
  const halfDepth = Math.min(size.x, size.z) * 0.5;

  let bestDist = 0.45;
  let bestSnap = null;

  for (const wall of currentDoc.walls) {
    const ax = wall.x1, az = wall.z1;
    const bx = wall.x2, bz = wall.z2;
    const abx = bx - ax, abz = bz - az;
    const lenSq = abx * abx + abz * abz;
    if (lenSq < 0.01) continue;
    const t = THREE.MathUtils.clamp(((obj.position.x - ax) * abx + (obj.position.z - az) * abz) / lenSq, 0.05, 0.95);
    const px = ax + t * abx;
    const pz = az + t * abz;
    const dist = Math.hypot(obj.position.x - px, obj.position.z - pz);
    const wallOffset = (wall.thickness || 0.18) / 2 + halfDepth + 0.02;

    if (dist < bestDist + wallOffset) {
      bestDist = dist - wallOffset;
      const len = Math.sqrt(lenSq);
      let nx = -abz / len;
      let nz = abx / len;
      // Pick side where object currently sits
      const dot = (obj.position.x - px) * nx + (obj.position.z - pz) * nz;
      if (dot < 0) {
        nx = -nx;
        nz = -nz;
      }
      const wallAngle = Math.atan2(nx, nz);
      bestSnap = {
        x: px + nx * wallOffset,
        z: pz + nz * wallOffset,
        rotY: wallAngle,
      };
    }
  }

  if (bestSnap) {
    obj.position.x = bestSnap.x;
    obj.position.z = bestSnap.z;
    obj.rotation.y = bestSnap.rotY;
  }
}

function round3(n) {
  return Math.round(n * 1000) / 1000;
}

function rebuildArchitecture() {
  scene.remove(archRoot);
  const res = buildArchitecture(currentDoc, {
    is2D,
    showCeiling,
    selectedWallId: selectedType === 'wall' ? selectedId : null,
    selectedOpeningId: selectedType === 'opening' ? selectedId : null,
  });
  archRoot = res.archGroup;
  wallMeshes = res.wallMeshes;
  openingMeshes = res.openingMeshes;
  floorMeshes = res.floorMeshes;
  scene.add(archRoot);
}

async function syncFurniture() {
  const desiredIds = new Set((currentDoc.furniture || []).map((f) => f.id));
  for (const [id, obj] of furnitureObjects.entries()) {
    if (!desiredIds.has(id)) {
      if (transformControls.object === obj) transformControls.detach();
      furnitureRoot.remove(obj);
      furnitureObjects.delete(id);
    }
  }

  for (const item of currentDoc.furniture || []) {
    let obj = furnitureObjects.get(item.id);
    if (!obj) {
      if (item.customGlbBase64) {
        obj = await registerAndInstantiateGlb(item.modelId, item.customGlbBase64);
      } else {
        obj = buildProceduralFurniture(item.modelId, item.fabricId);
      }
      obj.userData = { entityType: 'furniture', furnitureId: item.id };
      obj.traverse((c) => {
        c.userData.furnitureId = item.id;
        c.userData.entityType = 'furniture';
      });
      furnitureRoot.add(obj);
      furnitureObjects.set(item.id, obj);
    } else if (!item.customGlbBase64 && item.fabricId) {
      applyFabricToFurnitureObject(obj, item.fabricId);
    }

    obj.position.set(item.x || 0, item.y || 0, item.z || 0);
    obj.rotation.set(0, item.rotationY || 0, 0);
    const s = item.scale || 1;
    obj.scale.set(s, s, s);

    if (selectedType === 'furniture' && selectedId === item.id) {
      transformControls.attach(obj);
      setTransformAxisForMode();
    }
  }
}

function rebuildMeasurements() {
  measureRoot.clear();
  for (const m of currentDoc.measurements || []) {
    const p1 = new THREE.Vector3(m.x1, m.y1 || 0.03, m.z1);
    const p2 = new THREE.Vector3(m.x2, m.y2 || 0.03, m.z2);
    const lineGeo = new THREE.BufferGeometry().setFromPoints([p1, p2]);
    const line = new THREE.Line(lineGeo, new THREE.LineBasicMaterial({ color: '#C66B3D', linewidth: 2 }));
    measureRoot.add(line);

    const sphereGeo = new THREE.SphereGeometry(0.055, 12, 12);
    const sphereMat = new THREE.MeshBasicMaterial({ color: '#C66B3D' });
    const s1 = new THREE.Mesh(sphereGeo, sphereMat);
    s1.position.copy(p1);
    const s2 = new THREE.Mesh(sphereGeo, sphereMat);
    s2.position.copy(p2);
    measureRoot.add(s1, s2);
  }
}

function applyLighting() {
  const lighting = currentDoc?.lighting || { preset: 'day', sunAzimuth: 42, indoorLightsOn: true, shadowsEnabled: true };
  const preset = lighting.preset || 'day';
  const rad = ((lighting.sunAzimuth ?? 42) * Math.PI) / 180;
  sunLight.position.set(Math.cos(rad) * 12, preset === 'dusk' ? 6.5 : 13, Math.sin(rad) * 12);
  sunLight.castShadow = lighting.shadowsEnabled !== false;
  renderer.shadowMap.enabled = lighting.shadowsEnabled !== false;

  if (preset === 'day') {
    scene.background.set('#FAF8F5');
    hemiLight.color.set('#FFFDF8');
    hemiLight.groundColor.set('#D8D0C5');
    hemiLight.intensity = 0.85;
    sunLight.color.set('#FFF6E8');
    sunLight.intensity = 1.65;
    scene.environmentIntensity = 0.55;
    renderer.toneMappingExposure = 1.05;
  } else if (preset === 'dusk') {
    scene.background.set('#EFE3D4');
    hemiLight.color.set('#FFD8B2');
    hemiLight.groundColor.set('#967D6B');
    hemiLight.intensity = 0.55;
    sunLight.color.set('#FFA964');
    sunLight.intensity = 1.35;
    scene.environmentIntensity = 0.4;
    renderer.toneMappingExposure = 0.98;
  } else {
    scene.background.set('#18202B');
    hemiLight.color.set('#6A7E9C');
    hemiLight.groundColor.set('#2A2F38');
    hemiLight.intensity = 0.32;
    sunLight.color.set('#7A95BD');
    sunLight.intensity = 0.25;
    scene.environmentIntensity = 0.22;
    renderer.toneMappingExposure = 1.1;
  }

  const indoorOn = lighting.indoorLightsOn !== false;
  const indoorBoost = preset === 'night' ? (indoorOn ? 2.8 : 0.1) : preset === 'dusk' ? (indoorOn ? 1.4 : 0) : (indoorOn ? 0.35 : 0);
  indoorDownlight1.intensity = indoorBoost;
  indoorDownlight2.intensity = indoorBoost;
  indoorSpot.intensity = indoorBoost * 1.1;

  furnitureRoot.traverse((child) => {
    if (child.userData?.isIndoorLamp) {
      child.intensity = preset === 'night' && indoorOn ? 2.4 : indoorOn ? 0.7 : 0;
    }
    if (child.userData?.isLampShade && child.material) {
      child.material.emissiveIntensity = indoorOn ? (preset === 'night' ? 0.95 : 0.35) : 0.05;
    }
  });
}

function switchCameraMode(to2D) {
  is2D = to2D;
  if (is2D) {
    activeCamera = orthoCamera;
    orbitControls.object = orthoCamera;
    orbitControls.enableRotate = false;
    orbitControls.screenSpacePanning = true;
    orthoCamera.position.set(orbitControls.target.x, 20, orbitControls.target.z);
    orthoCamera.lookAt(orbitControls.target.x, 0, orbitControls.target.z);
    transformControls.camera = orthoCamera;
  } else {
    activeCamera = perspCamera;
    orbitControls.object = perspCamera;
    orbitControls.enableRotate = true;
    orbitControls.screenSpacePanning = false;
    transformControls.camera = perspCamera;
  }
  orbitControls.update();
  rebuildArchitecture();
}

function updatePreviewGraphics() {
  previewRoot.clear();
  if (wallDrawStart && wallDrawEnd) {
    const p1 = new THREE.Vector3(wallDrawStart.x, (currentDoc?.wallHeight || 2.8) + 0.06, wallDrawStart.z);
    const p2 = new THREE.Vector3(wallDrawEnd.x, (currentDoc?.wallHeight || 2.8) + 0.06, wallDrawEnd.z);
    const geo = new THREE.BufferGeometry().setFromPoints([p1, p2]);
    previewRoot.add(new THREE.Line(geo, new THREE.LineBasicMaterial({ color: '#245782' })));
    const dotGeo = new THREE.SphereGeometry(0.11, 12, 12);
    const dotMat = new THREE.MeshBasicMaterial({ color: '#245782' });
    const d1 = new THREE.Mesh(dotGeo, dotMat); d1.position.copy(p1);
    const d2 = new THREE.Mesh(dotGeo, dotMat); d2.position.copy(p2);
    previewRoot.add(d1, d2);
  }
  if (measureStart) {
    const dot = new THREE.Mesh(new THREE.SphereGeometry(0.08, 12, 12), new THREE.MeshBasicMaterial({ color: '#C66B3D' }));
    dot.position.set(measureStart.x, measureStart.y || 0.04, measureStart.z);
    previewRoot.add(dot);
  }
}

function snap2DPoint(rawX, rawZ) {
  let x = Math.round(rawX * 4) / 4; // 0.25m grid snap
  let z = Math.round(rawZ * 4) / 4;
  // Snap to existing wall endpoints
  for (const w of currentDoc?.walls || []) {
    if (Math.hypot(rawX - w.x1, rawZ - w.z1) < 0.35) { x = w.x1; z = w.z1; break; }
    if (Math.hypot(rawX - w.x2, rawZ - w.z2) < 0.35) { x = w.x2; z = w.z2; break; }
  }
  // Orthogonal assist when drawing wall
  if (wallDrawStart) {
    const dx = Math.abs(x - wallDrawStart.x);
    const dz = Math.abs(z - wallDrawStart.z);
    if (dx < 0.25 && dz > 0.3) x = wallDrawStart.x;
    if (dz < 0.25 && dx > 0.3) z = wallDrawStart.z;
  }
  return { x, z };
}

function getPointerGroundHit(clientX, clientY) {
  const rect = renderer.domElement.getBoundingClientRect();
  ndc.x = ((clientX - rect.left) / rect.width) * 2 - 1;
  ndc.y = -((clientY - rect.top) / rect.height) * 2 + 1;
  raycaster.setFromCamera(ndc, activeCamera);
  const hits = raycaster.intersectObject(groundRayPlane, false);
  return hits.length > 0 ? hits[0].point : null;
}

renderer.domElement.addEventListener('pointerdown', (e) => {
  pointerDownPos = { x: e.clientX, y: e.clientY };
  if (activeTool === 'draw_wall' && is2D) {
    const pt = getPointerGroundHit(e.clientX, e.clientY);
    if (pt) {
      const snapped = snap2DPoint(pt.x, pt.z);
      if (!wallDrawStart) {
        wallDrawStart = snapped;
        wallDrawEnd = snapped;
        orbitControls.enabled = false;
        updatePreviewGraphics();
      }
    }
  }
});

renderer.domElement.addEventListener('pointermove', (e) => {
  if (activeTool === 'draw_wall' && wallDrawStart) {
    const pt = getPointerGroundHit(e.clientX, e.clientY);
    if (pt) {
      wallDrawEnd = snap2DPoint(pt.x, pt.z);
      updatePreviewGraphics();
    }
  }
});

renderer.domElement.addEventListener('pointerup', (e) => {
  const moved = Math.hypot(e.clientX - pointerDownPos.x, e.clientY - pointerDownPos.y);

  if (activeTool === 'draw_wall' && wallDrawStart) {
    orbitControls.enabled = true;
    const pt = getPointerGroundHit(e.clientX, e.clientY);
    if (pt) wallDrawEnd = snap2DPoint(pt.x, pt.z);
    const len = wallDrawEnd ? Math.hypot(wallDrawEnd.x - wallDrawStart.x, wallDrawEnd.z - wallDrawStart.z) : 0;
    if (len >= 0.4) {
      emitToAndroid('wallDrawn', { x1: wallDrawStart.x, z1: wallDrawStart.z, x2: wallDrawEnd.x, z2: wallDrawEnd.z });
      wallDrawStart = null;
      wallDrawEnd = null;
      updatePreviewGraphics();
      return;
    } else if (moved < 8) {
      // Tap-tap mode: keep wallDrawStart waiting for second tap
      return;
    }
    wallDrawStart = null;
    wallDrawEnd = null;
    updatePreviewGraphics();
    return;
  }

  if (moved > 10 || transformControls.dragging) return;

  const rect = renderer.domElement.getBoundingClientRect();
  ndc.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
  ndc.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;
  raycaster.setFromCamera(ndc, activeCamera);

  if (activeTool === 'measure') {
    const targets = [...furnitureRoot.children, ...wallMeshes, ...floorMeshes, groundRayPlane];
    const hits = raycaster.intersectObjects(targets, true);
    if (hits.length > 0) {
      const p = hits[0].point;
      const pt = { x: round3(p.x), y: is2D ? 0.05 : round3(p.y), z: round3(p.z) };
      if (!measureStart) {
        measureStart = pt;
        updatePreviewGraphics();
      } else {
        emitToAndroid('measurementAdded', {
          x1: measureStart.x, y1: measureStart.y, z1: measureStart.z,
          x2: pt.x, y2: pt.y, z2: pt.z,
        });
        measureStart = null;
        updatePreviewGraphics();
      }
    }
    return;
  }

  if (activeTool === 'add_door' || activeTool === 'add_window') {
    const hits = raycaster.intersectObjects(wallMeshes, false);
    if (hits.length > 0) {
      const hit = hits[0];
      const wall = hit.object.userData.wallData;
      if (wall) {
        const dx = wall.x2 - wall.x1;
        const dz = wall.z2 - wall.z1;
        const lenSq = dx * dx + dz * dz;
        const ratio = THREE.MathUtils.clamp(((hit.point.x - wall.x1) * dx + (hit.point.z - wall.z1) * dz) / Math.max(0.01, lenSq), 0.15, 0.85);
        emitToAndroid('openingRequested', {
          wallId: wall.id,
          type: activeTool === 'add_door' ? 'door' : 'window',
          offsetRatio: round3(ratio),
        });
      }
    }
    return;
  }

  // Default Select tool
  const furnHits = raycaster.intersectObjects(furnitureRoot.children, true);
  if (furnHits.length > 0) {
    const fId = furnHits[0].object.userData.furnitureId;
    if (fId) {
      selectEntity('furniture', fId);
      return;
    }
  }
  const opHits = raycaster.intersectObjects(openingMeshes, true);
  if (opHits.length > 0) {
    const oId = opHits[0].object.userData.openingId;
    if (oId) {
      selectEntity('opening', oId);
      return;
    }
  }
  const wallHits = raycaster.intersectObjects(wallMeshes, false);
  if (wallHits.length > 0) {
    const wId = wallHits[0].object.userData.wallId;
    if (wId) {
      selectEntity('wall', wId);
      return;
    }
  }
  const floorHits = raycaster.intersectObjects(floorMeshes, false);
  if (floorHits.length > 0) {
    selectEntity('floor', 'floor');
    return;
  }

  clearSelection();
});

function selectEntity(type, id) {
  selectedType = type;
  selectedId = id;
  if (type === 'furniture') {
    const obj = furnitureObjects.get(id);
    if (obj) {
      transformControls.attach(obj);
      setTransformAxisForMode();
    }
  } else {
    transformControls.detach();
  }
  rebuildArchitecture();
  emitToAndroid('selectionChanged', { entityType: type, id });
}

function clearSelection() {
  selectedType = null;
  selectedId = null;
  transformControls.detach();
  rebuildArchitecture();
  emitToAndroid('selectionChanged', { entityType: null, id: null });
}

// Crisp floating 2D/3D HTML labels for walls & measurements
function projectLabel(worldPos) {
  const v = worldPos.clone().project(activeCamera);
  if (v.z > 1 || v.z < -1) return null;
  const x = (v.x * 0.5 + 0.5) * container.clientWidth;
  const y = (-v.y * 0.5 + 0.5) * container.clientHeight;
  if (x < -40 || x > container.clientWidth + 40 || y < -40 || y > container.clientHeight + 40) return null;
  return { x, y };
}

function renderOverlayLabels() {
  if (!currentDoc) {
    labelsLayer.innerHTML = '';
    return;
  }
  const isNight = currentDoc.lighting?.preset === 'night';
  const html = [];

  if (is2D) {
    for (const w of currentDoc.walls || []) {
      const len = Math.hypot(w.x2 - w.x1, w.z2 - w.z1);
      if (len < 0.3) continue;
      const pos = projectLabel(new THREE.Vector3((w.x1 + w.x2) / 2, (currentDoc.wallHeight || 2.8) + 0.15, (w.z1 + w.z2) / 2));
      if (pos) {
        html.push(`<div class="dim-label ${isNight ? 'night' : ''}" style="left:${pos.x.toFixed(1)}px;top:${pos.y.toFixed(1)}px">${len.toFixed(2)} m</div>`);
      }
    }
  }

  if (wallDrawStart && wallDrawEnd) {
    const len = Math.hypot(wallDrawEnd.x - wallDrawStart.x, wallDrawEnd.z - wallDrawStart.z);
    const pos = projectLabel(new THREE.Vector3((wallDrawStart.x + wallDrawEnd.x) / 2, (currentDoc.wallHeight || 2.8) + 0.2, (wallDrawStart.z + wallDrawEnd.z) / 2));
    if (pos && len > 0.1) {
      html.push(`<div class="dim-label wall-preview" style="left:${pos.x.toFixed(1)}px;top:${pos.y.toFixed(1)}px">${len.toFixed(2)} m</div>`);
    }
  }

  for (const m of currentDoc.measurements || []) {
    const dist = Math.hypot(m.x2 - m.x1, (m.y2 || 0) - (m.y1 || 0), m.z2 - m.z1);
    const pos = projectLabel(new THREE.Vector3((m.x1 + m.x2) / 2, ((m.y1 || 0.05) + (m.y2 || 0.05)) / 2 + 0.16, (m.z1 + m.z2) / 2));
    if (pos) {
      html.push(`<div class="dim-label measure" style="left:${pos.x.toFixed(1)}px;top:${pos.y.toFixed(1)}px">${dist.toFixed(2)} m</div>`);
    }
  }

  labelsLayer.innerHTML = html.join('');
}

window.addEventListener('resize', () => {
  const w = container.clientWidth;
  const h = Math.max(1, container.clientHeight);
  const asp = w / h;
  perspCamera.aspect = asp;
  perspCamera.updateProjectionMatrix();
  orthoCamera.left = (-orthoFrustum * asp) / 2;
  orthoCamera.right = (orthoFrustum * asp) / 2;
  orthoCamera.top = orthoFrustum / 2;
  orthoCamera.bottom = -orthoFrustum / 2;
  orthoCamera.updateProjectionMatrix();
  renderer.setSize(w, h);
});

// Public API invoked by Kotlin
window.StudioEngine = {
  async loadDocument(doc) {
    currentDoc = doc;
    rebuildArchitecture();
    await syncFurniture();
    rebuildMeasurements();
    applyLighting();
  },
  setCameraMode(mode) {
    switchCameraMode(mode === '2d');
  },
  setTool(tool) {
    activeTool = tool;
    wallDrawStart = null;
    wallDrawEnd = null;
    measureStart = null;
    orbitControls.enabled = true;
    updatePreviewGraphics();
    if (tool !== 'select') {
      transformControls.detach();
    } else if (selectedType === 'furniture' && selectedId) {
      const obj = furnitureObjects.get(selectedId);
      if (obj) transformControls.attach(obj);
    }
  },
  setTransformMode(mode) {
    transformMode = mode;
    setTransformAxisForMode();
  },
  setWallSnap(enabled) {
    wallSnapEnabled = !!enabled;
  },
  setShowCeiling(enabled) {
    showCeiling = !!enabled;
    if (currentDoc) rebuildArchitecture();
  },
  selectFurniture(id) {
    selectEntity('furniture', id);
  },
  clearSelection() {
    clearSelection();
  },
  resetCamera() {
    orbitControls.target.set(0, 0.5, 0);
    if (is2D) {
      orthoCamera.position.set(0, 20, 0);
      orthoCamera.zoom = 1;
      orthoCamera.updateProjectionMatrix();
    } else {
      perspCamera.position.set(7.5, 7.2, 8.5);
    }
    orbitControls.update();
  },
};

function animate() {
  requestAnimationFrame(animate);
  orbitControls.update();
  renderer.render(scene, activeCamera);
  renderOverlayLabels();
}

animate();
emitToAndroid('engineReady', {});
