import * as THREE from '../three/build/three.module.min.js';
import { getPbrMaterial } from './pbrTextures.js';

const frameWoodMat = new THREE.MeshStandardMaterial({ color: '#EAE5DC', roughness: 0.45, metalness: 0.05 });
const darkFrameMat = new THREE.MeshStandardMaterial({ color: '#2F363E', roughness: 0.4, metalness: 0.45 });
const glassMat = new THREE.MeshPhysicalMaterial({
  color: '#CBE2F0',
  transparent: true,
  opacity: 0.34,
  roughness: 0.08,
  metalness: 0.1,
  side: THREE.DoubleSide,
});
const doorPanelMat = new THREE.MeshStandardMaterial({ color: '#C8A57B', roughness: 0.48, metalness: 0.04 });
const brassKnobMat = new THREE.MeshStandardMaterial({ color: '#C8A45C', roughness: 0.25, metalness: 0.85 });

export function buildArchitecture(doc, options) {
  const { is2D, showCeiling, selectedWallId, selectedOpeningId } = options;
  const archGroup = new THREE.Group();
  const wallMeshes = [];
  const openingMeshes = [];
  const floorMeshes = [];

  const wallHeight = doc.wallHeight || 2.8;
  const wallMatDefault = getPbrMaterial(doc.wallMaterialId || 'paint_warm_ivory', 'wall');
  const floorMat = getPbrMaterial(doc.floorMaterialId || 'floor_oak_herringbone', 'floor');
  const ceilingMat = new THREE.MeshStandardMaterial({ color: '#F6F4EF', roughness: 0.9, side: THREE.DoubleSide });

  const cornerPoints = new Map();

  // 1. Extrude each wall using THREE.Shape + holes for doors/windows + ExtrudeGeometry
  for (const wall of doc.walls || []) {
    const dx = wall.x2 - wall.x1;
    const dz = wall.z2 - wall.z1;
    const length = Math.hypot(dx, dz);
    if (length < 0.05) continue;

    const thickness = wall.thickness || 0.18;
    const angle = Math.atan2(dz, dx);

    const shape = new THREE.Shape();
    shape.moveTo(0, 0);
    shape.lineTo(length, 0);
    shape.lineTo(length, wallHeight);
    shape.lineTo(0, wallHeight);
    shape.closePath();

    const wallOpenings = (doc.openings || []).filter((o) => o.wallId === wall.id);
    for (const op of wallOpenings) {
      const ow = Math.min(op.width || 0.9, length - 0.12);
      const oh = Math.min(op.height || 2.1, wallHeight - 0.1);
      const sill = Math.max(0, op.sillHeight || 0);
      const cx = THREE.MathUtils.clamp((op.offsetRatio ?? 0.5) * length, ow / 2 + 0.05, length - ow / 2 - 0.05);
      const x0 = cx - ow / 2;
      const x1 = cx + ow / 2;
      const y0 = sill;
      const y1 = Math.min(sill + oh, wallHeight - 0.05);

      if (x1 > x0 && y1 > y0) {
        const hole = new THREE.Path();
        hole.moveTo(x0, y0);
        hole.lineTo(x1, y0);
        hole.lineTo(x1, y1);
        hole.lineTo(x0, y1);
        hole.closePath();
        shape.holes.push(hole);
      }
    }

    const extrudeGeo = new THREE.ExtrudeGeometry(shape, {
      depth: thickness,
      bevelEnabled: false,
      steps: 1,
    });
    // Center extrusion along Z so wall centerline lies on (x1,z1)->(x2,z2)
    extrudeGeo.translate(0, 0, -thickness / 2);

    const mat = wall.materialId ? getPbrMaterial(wall.materialId, 'wall') : wallMatDefault;
    const wallMesh = new THREE.Mesh(extrudeGeo, mat);
    wallMesh.position.set(wall.x1, 0, wall.z1);
    wallMesh.rotation.y = -angle;
    wallMesh.castShadow = !is2D;
    wallMesh.receiveShadow = true;
    wallMesh.userData = { entityType: 'wall', wallId: wall.id, wallData: wall };

    if (selectedWallId === wall.id) {
      const edges = new THREE.EdgesGeometry(extrudeGeo);
      const line = new THREE.LineSegments(edges, new THREE.LineBasicMaterial({ color: '#245782' }));
      wallMesh.add(line);
    }

    archGroup.add(wallMesh);
    wallMeshes.push(wallMesh);

    // 2D wall top cap highlight for crisp architectural plan view
    if (is2D) {
      const capGeo = new THREE.BoxGeometry(length, 0.02, thickness);
      const capMat = new THREE.MeshBasicMaterial({ color: selectedWallId === wall.id ? '#245782' : '#2C333B' });
      const cap = new THREE.Mesh(capGeo, capMat);
      cap.position.set((wall.x1 + wall.x2) / 2, wallHeight + 0.01, (wall.z1 + wall.z2) / 2);
      cap.rotation.y = -angle;
      archGroup.add(cap);
    }

    // Track corner caps so joints have no gaps
    const k1 = `${wall.x1.toFixed(2)}_${wall.z1.toFixed(2)}`;
    const k2 = `${wall.x2.toFixed(2)}_${wall.z2.toFixed(2)}`;
    cornerPoints.set(k1, { x: wall.x1, z: wall.z1, r: thickness / 2, mat });
    cornerPoints.set(k2, { x: wall.x2, z: wall.z2, r: thickness / 2, mat });

    // Build detailed 3D/2D doors & windows inside openings
    for (const op of wallOpenings) {
      const ow = Math.min(op.width || 0.9, length - 0.12);
      const oh = Math.min(op.height || 2.1, wallHeight - 0.1);
      const sill = Math.max(0, op.sillHeight || 0);
      const cx = THREE.MathUtils.clamp((op.offsetRatio ?? 0.5) * length, ow / 2 + 0.05, length - ow / 2 - 0.05);

      const opGroup = new THREE.Group();
      // Place in local wall coordinates then transform
      const worldX = wall.x1 + Math.cos(angle) * cx;
      const worldZ = wall.z1 + Math.sin(angle) * cx;
      opGroup.position.set(worldX, 0, worldZ);
      opGroup.rotation.y = -angle;
      opGroup.userData = { entityType: 'opening', openingId: op.id, wallId: wall.id };

      const frameDepth = thickness + 0.02;
      const fMat = selectedOpeningId === op.id
        ? new THREE.MeshStandardMaterial({ color: '#245782', roughness: 0.4 })
        : (op.type === 'window' || op.type === 'floor_window' ? darkFrameMat : frameWoodMat);

      // Left, right, top jambs
      const leftJamb = new THREE.Mesh(new THREE.BoxGeometry(0.05, oh, frameDepth), fMat);
      leftJamb.position.set(-ow / 2 + 0.025, sill + oh / 2, 0);
      const rightJamb = new THREE.Mesh(new THREE.BoxGeometry(0.05, oh, frameDepth), fMat);
      rightJamb.position.set(ow / 2 - 0.025, sill + oh / 2, 0);
      const topJamb = new THREE.Mesh(new THREE.BoxGeometry(ow, 0.05, frameDepth), fMat);
      topJamb.position.set(0, sill + oh - 0.025, 0);
      opGroup.add(leftJamb, rightJamb, topJamb);

      if (op.type === 'window' || op.type === 'floor_window') {
        const botJamb = new THREE.Mesh(new THREE.BoxGeometry(ow, 0.05, frameDepth), fMat);
        botJamb.position.set(0, sill + 0.025, 0);
        const mullion = new THREE.Mesh(new THREE.BoxGeometry(0.035, oh - 0.08, frameDepth * 0.7), fMat);
        mullion.position.set(0, sill + oh / 2, 0);
        const glass = new THREE.Mesh(new THREE.PlaneGeometry(ow - 0.08, oh - 0.08), glassMat);
        glass.position.set(0, sill + oh / 2, 0);
        opGroup.add(botJamb, mullion, glass);

        if (is2D) {
          const w2d = new THREE.Mesh(new THREE.BoxGeometry(ow, 0.03, thickness + 0.04), new THREE.MeshBasicMaterial({ color: '#8BBBD9' }));
          w2d.position.set(0, wallHeight + 0.02, 0);
          opGroup.add(w2d);
        }
      } else {
        // Door leaf open slightly in 3D, or 90 deg swing arc in 2D!
        const leafW = ow - 0.08;
        const leafH = oh - 0.06;
        const doorLeaf = new THREE.Mesh(new THREE.BoxGeometry(leafW, leafH, 0.04), doorPanelMat);
        doorLeaf.castShadow = !is2D;
        const knob = new THREE.Mesh(new THREE.SphereGeometry(0.028, 10, 10), brassKnobMat);
        knob.position.set(leafW / 2 - 0.08, 0, 0.035);
        doorLeaf.add(knob);

        const pivot = new THREE.Group();
        pivot.position.set(-ow / 2 + 0.04, sill + leafH / 2, 0);
        doorLeaf.position.set(leafW / 2, 0, 0);
        pivot.add(doorLeaf);
        pivot.rotation.y = is2D ? Math.PI / 2 : 0.48;
        opGroup.add(pivot);

        if (is2D) {
          // Draw crisp architectural door swing arc
          const arcPts = [];
          for (let i = 0; i <= 18; i++) {
            const a = (i / 18) * (Math.PI / 2);
            arcPts.push(new THREE.Vector3(
              -ow / 2 + 0.04 + Math.cos(a) * leafW,
              wallHeight + 0.03,
              -Math.sin(a) * leafW
            ));
          }
          const arcGeo = new THREE.BufferGeometry().setFromPoints(arcPts);
          const arcLine = new THREE.Line(arcGeo, new THREE.LineBasicMaterial({ color: '#245782' }));
          opGroup.add(arcLine);
        }
      }

      opGroup.traverse((c) => {
        if (c.isMesh) {
          c.userData = { entityType: 'opening', openingId: op.id, wallId: wall.id };
          openingMeshes.push(c);
        }
      });
      archGroup.add(opGroup);
    }
  }

  // Corner pillar seals
  for (const cp of cornerPoints.values()) {
    const cyl = new THREE.Mesh(new THREE.CylinderGeometry(cp.r, cp.r, wallHeight, 12), cp.mat);
    cyl.position.set(cp.x, wallHeight / 2, cp.z);
    cyl.castShadow = !is2D;
    cyl.receiveShadow = true;
    archGroup.add(cyl);
    if (is2D) {
      const cap = new THREE.Mesh(new THREE.CylinderGeometry(cp.r, cp.r, 0.02, 12), new THREE.MeshBasicMaterial({ color: '#2C333B' }));
      cap.position.set(cp.x, wallHeight + 0.01, cp.z);
      archGroup.add(cap);
    }
  }

  // 2. Floor & Ceiling Extrusion using THREE.Shape + ExtrudeGeometry
  const floorPolygon = computeFloorPolygon(doc);
  if (floorPolygon && floorPolygon.length >= 3) {
    const fShape = new THREE.Shape();
    fShape.moveTo(floorPolygon[0].x, -floorPolygon[0].z);
    for (let i = 1; i < floorPolygon.length; i++) {
      fShape.lineTo(floorPolygon[i].x, -floorPolygon[i].z);
    }
    fShape.closePath();

    const floorGeo = new THREE.ExtrudeGeometry(fShape, { depth: 0.06, bevelEnabled: false });
    floorGeo.rotateX(-Math.PI / 2);
    const floorMesh = new THREE.Mesh(floorGeo, floorMat);
    floorMesh.position.y = -0.06;
    floorMesh.receiveShadow = true;
    floorMesh.userData = { entityType: 'floor' };
    archGroup.add(floorMesh);
    floorMeshes.push(floorMesh);

    if (showCeiling && !is2D) {
      const ceilGeo = new THREE.ExtrudeGeometry(fShape, { depth: 0.05, bevelEnabled: false });
      ceilGeo.rotateX(-Math.PI / 2);
      const ceilMesh = new THREE.Mesh(ceilGeo, ceilingMat);
      ceilMesh.position.y = wallHeight;
      ceilMesh.receiveShadow = true;
      archGroup.add(ceilMesh);
    }
  }

  return { archGroup, wallMeshes, openingMeshes, floorMeshes };
}

export function computeFloorPolygon(doc) {
  const walls = doc.walls || [];
  if (walls.length === 0) return [];

  // Prefer explicit room polygon if defined on document, else derive outer loop / bounding polygon from walls
  if (doc.floorPolygon && doc.floorPolygon.length >= 3) {
    return doc.floorPolygon;
  }

  // Try ordered connected perimeter chain
  const pts = [];
  for (const w of walls) {
    pts.push({ x: w.x1, z: w.z1 });
    pts.push({ x: w.x2, z: w.z2 });
  }
  let minX = Infinity, maxX = -Infinity, minZ = Infinity, maxZ = -Infinity;
  for (const p of pts) {
    if (p.x < minX) minX = p.x;
    if (p.x > maxX) maxX = p.x;
    if (p.z < minZ) minZ = p.z;
    if (p.z > maxZ) maxZ = p.z;
  }
  if (maxX - minX < 0.5 || maxZ - minZ < 0.5) return [];

  return [
    { x: minX, z: minZ },
    { x: maxX, z: minZ },
    { x: maxX, z: maxZ },
    { x: minX, z: maxZ },
  ];
}
