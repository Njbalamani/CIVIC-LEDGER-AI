import { useEffect, useRef } from "react";
import * as THREE from "three";
import { OrbitControls } from "three/examples/jsm/controls/OrbitControls.js";
import type { DepartmentSpend } from "../types";
import { currency } from "../lib/format";

const BAR_COLORS = [0x34d399, 0x22d3ee, 0x60a5fa, 0xa78bfa, 0xf59e0b, 0xf472b6, 0x94a3b8];

export function Department3D({ data }: { data: DepartmentSpend[] }) {
  const mountRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    const mount = mountRef.current;
    if (!mount || data.length === 0) return;

    const width = mount.clientWidth || 600;
    const height = mount.clientHeight || 320;

    const scene = new THREE.Scene();
    scene.background = new THREE.Color(0x0b1220);

    const camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 1000);
    camera.position.set(9, 8, 12);

    const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: false });
    renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    renderer.setSize(width, height);
    renderer.shadowMap.enabled = true;
    mount.appendChild(renderer.domElement);

    const controls = new OrbitControls(camera, renderer.domElement);
    controls.enableDamping = true;
    controls.dampingFactor = 0.08;
    controls.minDistance = 6;
    controls.maxDistance = 30;
    controls.maxPolarAngle = Math.PI / 2.1;
    controls.autoRotate = true;
    controls.autoRotateSpeed = 0.6;
    controls.target.set(0, 1.6, 0);

    scene.add(new THREE.AmbientLight(0xffffff, 0.55));
    const key = new THREE.DirectionalLight(0xffffff, 1.2);
    key.position.set(6, 12, 8);
    key.castShadow = true;
    scene.add(key);
    const rim = new THREE.DirectionalLight(0x38bdf8, 0.5);
    rim.position.set(-8, 6, -6);
    scene.add(rim);

    const grid = new THREE.GridHelper(20, 20, 0x1e293b, 0x111827);
    grid.position.y = -0.02;
    scene.add(grid);

    const maxBudget = Math.max(...data.map((row) => Math.max(row.budget, row.spent)), 1);
    const spacing = 2.1;
    const total = data.length;
    const startX = -((total - 1) * spacing) / 2;

    data.forEach((row, index) => {
      const budgetHeight = Math.max(0.3, (row.budget / maxBudget) * 5.5);
      const spentHeight = Math.max(0.15, (row.spent / maxBudget) * 5.5);
      const x = startX + index * spacing;

      const budgetGeo = new THREE.BoxGeometry(1.2, 1, 1.2);
      budgetGeo.translate(0, 0.5, 0);
      const budgetMat = new THREE.MeshStandardMaterial({
        color: BAR_COLORS[index % BAR_COLORS.length],
        metalness: 0.15,
        roughness: 0.35,
        transparent: true,
        opacity: 0.35,
      });
      const budgetBar = new THREE.Mesh(budgetGeo, budgetMat);
      budgetBar.scale.y = budgetHeight;
      budgetBar.position.set(x, 0, 0);
      scene.add(budgetBar);

      const spentGeo = new THREE.BoxGeometry(0.72, 1, 0.72);
      spentGeo.translate(0, 0.5, 0);
      const spentMat = new THREE.MeshStandardMaterial({
        color: BAR_COLORS[index % BAR_COLORS.length],
        metalness: 0.3,
        roughness: 0.25,
        emissive: new THREE.Color(BAR_COLORS[index % BAR_COLORS.length]).multiplyScalar(0.12),
      });
      const spentBar = new THREE.Mesh(spentGeo, spentMat);
      spentBar.scale.y = spentHeight;
      spentBar.position.set(x, 0, 0);
      spentBar.castShadow = true;
      scene.add(spentBar);
    });

    const floorGeo = new THREE.PlaneGeometry(22, 10);
    const floorMat = new THREE.MeshStandardMaterial({
      color: 0x0f172a,
      transparent: true,
      opacity: 0.55,
      roughness: 1,
    });
    const floor = new THREE.Mesh(floorGeo, floorMat);
    floor.rotation.x = -Math.PI / 2;
    floor.position.y = -0.03;
    floor.receiveShadow = true;
    scene.add(floor);

    let frameId = 0;
    const animate = () => {
      frameId = requestAnimationFrame(animate);
      controls.update();
      renderer.render(scene, camera);
    };
    animate();

    const onResize = () => {
      const nextWidth = mount.clientWidth || width;
      const nextHeight = mount.clientHeight || height;
      camera.aspect = nextWidth / nextHeight;
      camera.updateProjectionMatrix();
      renderer.setSize(nextWidth, nextHeight);
    };
    const observer = new ResizeObserver(onResize);
    observer.observe(mount);

    return () => {
      observer.disconnect();
      cancelAnimationFrame(frameId);
      controls.dispose();
      scene.traverse((object) => {
        if (object instanceof THREE.Mesh) {
          object.geometry.dispose();
          const material = object.material;
          if (Array.isArray(material)) material.forEach((m) => m.dispose());
          else material.dispose();
        }
      });
      renderer.dispose();
      if (renderer.domElement.parentElement === mount) {
        mount.removeChild(renderer.domElement);
      }
    };
  }, [data]);

  const ariaLabel = data
    .map((row) => `${row.departmentName}: budget ${currency(row.budget)}, spent ${currency(row.spent)}`)
    .join("; ");

  return (
    <div className="viz3d-wrap">
      <div
        ref={mountRef}
        className="viz3d-canvas"
        role="img"
        aria-label={`3D departmental budget versus spend. ${ariaLabel}`}
      />
      <div className="viz3d-legend">
        <span><i className="legend-swatch legend-budget" /> Budget</span>
        <span><i className="legend-swatch legend-spent" /> Spent</span>
        <span className="viz3d-hint">Drag to rotate · scroll to zoom</span>
      </div>
    </div>
  );
}
