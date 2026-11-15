import * as THREE from 'three';
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js';
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js';
import type { SceneConfig, ScreenConfig, SceneNode } from '../visualization.types';

export interface DatasetMapEntry {
  rows: Record<string, unknown>[];
  columns: string[];
}

export interface SceneManagerOptions {
  /** 是否可交互（展示/预览=true；设计器只读=false）。false 时不挂 OrbitControls 且不捕获指针事件 */
  interactive?: boolean;
  /** 点击场景节点（数据点位）回调 */
  onNodeClick?: (nodeId: string) => void;
}

interface RuntimeNode {
  node: SceneNode;
  marker: THREE.Mesh;
  labelEl: HTMLDivElement;
  baseColor: THREE.Color;
}

const DEFAULT_NODE_COLOR = 0x40a9ff;
const DEFAULT_CAMERA_POSITION: [number, number, number] = [0, 60, 120];
const DEFAULT_CAMERA_TARGET: [number, number, number] = [0, 0, 0];

/**
 * 三维场景管理器：封装 three.js 的场景 / 相机 / 灯光 / 模型加载 / 节点标记 + 投影标签 /
 * 轨道控制 / 点击拾取 / 数据驱动着色 / 自适应缩放 / 销毁。
 *
 * 设计约束（见项目铁律）：
 *  - 不动 three 版本（0.186.1，与 CAD 查看器共用）；
 *  - 渲染层与 ScreenRender 的 2D 组件层互不耦合：本管理器只负责 WebGL 画布与 DOM 标签层，
 *    由调用方把画布放进 stage 底层（zIndex 0），2D 组件覆盖其上；
 *  - WebGL 在缺少 WebGL 上下文的环境（如 headless 构建/测试）创建失败时静默降级，
 *    不影响上层 2D 大屏渲染。
 */
export class SceneManager {
  private container: HTMLElement;
  private labelLayer: HTMLElement;
  private opts: SceneManagerOptions;

  private renderer: THREE.WebGLRenderer | null = null;
  private scene: THREE.Scene;
  private camera: THREE.PerspectiveCamera;
  private controls: OrbitControls | null = null;
  private clock = new THREE.Clock();
  private frameId = 0;

  private modelGroup = new THREE.Group();
  private nodeGroup = new THREE.Group();
  private fallbackGroup = new THREE.Group();
  private lights: THREE.Light[] = [];
  private gltfLoader = new GLTFLoader();

  private runtimeNodes: RuntimeNode[] = [];
  private raycaster = new THREE.Raycaster();
  private pointer = new THREE.Vector2();

  private config: SceneConfig = {};
  private datasetMap: Record<string, DatasetMapEntry> = {};
  private resizeObserver: ResizeObserver | null = null;
  private disposed = false;
  private modelLoading = false;
  private loadedModelUrl: string | null = null;

  constructor(container: HTMLElement, labelLayer: HTMLElement, opts: SceneManagerOptions = {}) {
    this.container = container;
    this.labelLayer = labelLayer;
    this.opts = opts;

    this.scene = new THREE.Scene();
    this.scene.add(this.modelGroup);
    this.scene.add(this.nodeGroup);
    this.scene.add(this.fallbackGroup);

    this.camera = new THREE.PerspectiveCamera(45, 1, 0.1, 5000);
    this.camera.position.set(...DEFAULT_CAMERA_POSITION);
    this.camera.lookAt(...DEFAULT_CAMERA_TARGET);

    try {
      this.renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
      this.renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
      this.renderer.outputColorSpace = THREE.SRGBColorSpace;
      const dom = this.renderer.domElement;
      dom.style.width = '100%';
      dom.style.height = '100%';
      dom.style.display = 'block';
      // 只读层不拦截指针，避免与设计器的组件拖拽冲突；交互层交给 OrbitControls
      dom.style.pointerEvents = opts.interactive ? 'auto' : 'none';
      container.appendChild(dom);
    } catch (e) {
      // WebGL 不可用：降级为无 3D 背景，2D 大屏照常渲染
      console.warn('[SceneManager] WebGL 初始化失败，三维层降级为不可用：', e);
      this.renderer = null;
    }

    if (this.renderer && opts.interactive) {
      this.controls = new OrbitControls(this.camera, this.renderer.domElement);
      this.controls.enableDamping = true;
      this.controls.dampingFactor = 0.08;
      this.controls.minDistance = 10;
      this.controls.maxDistance = 2000;
      this.renderer.domElement.addEventListener('click', this.handleClick);
    }

    this.applyConfig({});
    this.renderFallback();

    this.resizeObserver = new ResizeObserver(() => this.handleResize());
    this.resizeObserver.observe(container);
    this.handleResize();

    this.animate();
  }

  /** 应用/刷新场景配置（相机 / 灯光 / 模型 / 节点） */
  applyConfig(config: SceneConfig) {
    this.config = config ?? {};
    this.applyCamera();
    this.applyLights();
    this.syncNodes();
    this.loadModelFromConfig();
    this.applyNodeData();
    this.handleResize();
  }

  /** 同步数据集，驱动节点着色与标签 */
  setDatasetMap(map: Record<string, DatasetMapEntry>) {
    this.datasetMap = map ?? {};
    this.applyNodeData();
  }

  setInteractive(interactive: boolean) {
    if (!this.renderer) return;
    this.opts.interactive = interactive;
    this.renderer.domElement.style.pointerEvents = interactive ? 'auto' : 'none';
    if (interactive && !this.controls) {
      this.controls = new OrbitControls(this.camera, this.renderer.domElement);
      this.controls.enableDamping = true;
      this.controls.dampingFactor = 0.08;
      this.controls.minDistance = 10;
      this.controls.maxDistance = 2000;
      this.renderer.domElement.addEventListener('click', this.handleClick);
    } else if (!interactive && this.controls) {
      this.renderer.domElement.removeEventListener('click', this.handleClick);
      this.controls.dispose();
      this.controls = null;
    }
  }

  private applyCamera() {
    const cam = this.config.camera;
    if (cam?.position) this.camera.position.set(...cam.position);
    if (cam?.fov) this.camera.fov = cam.fov;
    if (cam?.target) {
      if (this.controls) this.controls.target.set(...cam.target);
      else this.camera.lookAt(...cam.target);
    }
    this.camera.updateProjectionMatrix();
    if (this.controls) this.controls.update();
  }

  private applyLights() {
    this.lights.forEach((l) => this.scene.remove(l));
    this.lights = [];
    const lights = this.config.lights && this.config.lights.length ? this.config.lights : [];
    if (!lights.length) {
      const ambient = new THREE.AmbientLight(0xffffff, 0.8);
      const dir = new THREE.DirectionalLight(0xffffff, 0.7);
      dir.position.set(50, 100, 50);
      this.lights.push(ambient, dir);
    } else {
      for (const l of lights) {
        let light: THREE.Light;
        const color = new THREE.Color(l.color ?? '#ffffff');
        const intensity = l.intensity ?? 1;
        switch (l.type) {
          case 'directional':
            light = new THREE.DirectionalLight(color, intensity);
            if (l.position) light.position.set(...l.position);
            break;
          case 'point':
            light = new THREE.PointLight(color, intensity);
            if (l.position) light.position.set(...l.position);
            break;
          case 'hemisphere':
            light = new THREE.HemisphereLight(color, 0x222233, intensity);
            break;
          case 'ambient':
          default:
            light = new THREE.AmbientLight(color, intensity);
            break;
        }
        this.lights.push(light);
      }
    }
    this.lights.forEach((l) => this.scene.add(l));
  }

  /** 加载配置中的模型（fileId 暂由调用方转成 url 传入；此处只消费 url）。失败保留兜底场景 */
  private loadModelFromConfig() {
    const model = this.config.model;
    const url = model?.url;
    if (!url) {
      // 无模型：清掉已加载模型，使用兜底场景
      this.clearModel();
      this.fallbackGroup.visible = true;
      return;
    }
    if (url === this.loadedModelUrl) return; // 同一模型无需重载
    this.fallbackGroup.visible = false;
    if (this.modelLoading) return;
    this.modelLoading = true;
    this.gltfLoader.load(
      url,
      (gltf) => {
        this.modelLoading = false;
        if (this.disposed) return;
        this.clearModel();
        const root = gltf.scene;
        this.fitModel(root);
        this.modelGroup.add(root);
        this.loadedModelUrl = url;
      },
      undefined,
      (err) => {
        this.modelLoading = false;
        console.warn('[SceneManager] 模型加载失败，保留兜底场景：', err);
        this.fallbackGroup.visible = true;
      },
    );
  }

  private clearModel() {
    while (this.modelGroup.children.length) {
      const child = this.modelGroup.children[0];
      this.modelGroup.remove(child);
      child.traverse((obj) => {
        const mesh = obj as THREE.Mesh;
        if (mesh.geometry) mesh.geometry.dispose();
        const mat = mesh.material as THREE.Material | THREE.Material[] | undefined;
        if (Array.isArray(mat)) mat.forEach((m) => m.dispose());
        else if (mat) mat.dispose();
      });
    }
    this.loadedModelUrl = null;
  }

  /** 将模型居中并按最大边缩放到约 80 单位，便于默认相机取景 */
  private fitModel(root: THREE.Object3D) {
    const box = new THREE.Box3().setFromObject(root);
    const size = box.getSize(new THREE.Vector3());
    const center = box.getCenter(new THREE.Vector3());
    const maxDim = Math.max(size.x, size.y, size.z) || 1;
    const scale = 80 / maxDim;
    root.scale.setScalar(scale);
    root.position.sub(center.multiplyScalar(scale));
  }

  /** 兜底场景：无模型时给一个极淡的网格地面，提示三维空间存在（alpha 透明，不挡 2D 背景） */
  private renderFallback() {
    this.clearFallback();
    const grid = new THREE.GridHelper(200, 20, 0x2a3a55, 0x1a2740);
    const gridMat = grid.material as THREE.Material;
    gridMat.transparent = true;
    gridMat.opacity = 0.35;
    this.fallbackGroup.add(grid);
  }

  private clearFallback() {
    while (this.fallbackGroup.children.length) {
      const child = this.fallbackGroup.children[0];
      this.fallbackGroup.remove(child);
      const mesh = child as THREE.Mesh;
      if (mesh.geometry) mesh.geometry.dispose();
      const mat = mesh.material as THREE.Material | THREE.Material[] | undefined;
      if (Array.isArray(mat)) mat.forEach((m) => m.dispose());
      else if (mat) mat.dispose();
    }
  }

  /** 同步节点标记：配置增删时重建标记与标签 */
  private syncNodes() {
    // 移除旧节点
    for (const rn of this.runtimeNodes) {
      this.nodeGroup.remove(rn.marker);
      rn.marker.geometry.dispose();
      (rn.marker.material as THREE.Material).dispose();
      rn.labelEl.remove();
    }
    this.runtimeNodes = [];
    this.labelLayer.innerHTML = '';

    const nodes = this.config.nodes ?? [];
    for (const node of nodes) {
      const anchor = node.anchor ?? [0, 0, 0];
      const baseColor = new THREE.Color(DEFAULT_NODE_COLOR);
      const marker = new THREE.Mesh(
        new THREE.SphereGeometry(2.4, 20, 20),
        new THREE.MeshStandardMaterial({ color: baseColor, emissive: baseColor.clone().multiplyScalar(0.25), roughness: 0.4 }),
      );
      marker.position.set(...anchor);
      marker.userData.nodeId = node.id;
      this.nodeGroup.add(marker);

      const labelEl = document.createElement('div');
      labelEl.className = 'bs-3d-label';
      labelEl.textContent = node.label ?? node.id;
      labelEl.style.position = 'absolute';
      labelEl.style.transform = 'translate(-50%, -120%)';
      labelEl.style.pointerEvents = 'none';
      labelEl.style.whiteSpace = 'nowrap';
      labelEl.style.fontSize = '12px';
      labelEl.style.padding = '1px 6px';
      labelEl.style.borderRadius = '3px';
      labelEl.style.background = 'rgba(8, 16, 32, 0.72)';
      labelEl.style.color = '#d6e9ff';
      labelEl.style.border = '1px solid rgba(64, 169, 255, 0.5)';
      this.labelLayer.appendChild(labelEl);

      this.runtimeNodes.push({ node, marker, labelEl, baseColor });
    }
  }

  /** 数据驱动：根据绑定的数据集为节点着色（状态着色规则） */
  private applyNodeData() {
    for (const rn of this.runtimeNodes) {
      const bind = rn.node.bind;
      const mat = rn.marker.material as THREE.MeshStandardMaterial;
      if (!bind?.datasetKey) {
        mat.color.copy(rn.baseColor);
        mat.emissive.copy(rn.baseColor.clone().multiplyScalar(0.25));
        continue;
      }
      const entry = this.datasetMap[bind.datasetKey];
      const rows = entry?.rows ?? [];
      // 用 rowKey 列匹配节点 id（或 mesh 名）找到对应行
      const matchKey = bind.rowKey ?? 'id';
      const matched = rows.find((row) => String(row[matchKey] ?? '') === (rn.node.mesh ?? rn.node.id));
      let color = rn.baseColor;
      if (matched && bind.rules?.length) {
        for (const rule of bind.rules) {
          // when 形如 "status=1" 或 "status>=3"
          if (this.matchRule(matched, rule.when)) {
            color = new THREE.Color(rule.color || '#40a9ff');
            break;
          }
        }
      }
      mat.color.copy(color);
      mat.emissive.copy(color.clone().multiplyScalar(0.25));
    }
  }

  private matchRule(row: Record<string, unknown>, when?: string): boolean {
    if (!when) return false;
    const m = /^\s*([\w.]+)\s*(=|!=|>=|<=|>|<|:)\s*(.+?)\s*$/.exec(when);
    if (!m) return false;
    const key = m[1];
    const op = m[2];
    const rawVal = m[3];
    const left = row[key];
    if (left === undefined || left === null) return false;
    if (op === ':' || op === '=') return String(left) === rawVal;
    if (op === '!=') return String(left) !== rawVal;
    const ln = Number(left);
    const rn = Number(rawVal);
    if (Number.isNaN(ln) || Number.isNaN(rn)) return false;
    if (op === '>') return ln > rn;
    if (op === '<') return ln < rn;
    if (op === '>=') return ln >= rn;
    if (op === '<=') return ln <= rn;
    return false;
  }

  private handleClick = (event: MouseEvent) => {
    if (!this.renderer || !this.opts.interactive) return;
    const rect = this.renderer.domElement.getBoundingClientRect();
    this.pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1;
    this.pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1;
    this.raycaster.setFromCamera(this.pointer, this.camera);
    const hits = this.raycaster.intersectObjects(this.nodeGroup.children, false);
    if (hits.length) {
      const nodeId = hits[0].object.userData.nodeId as string | undefined;
      if (nodeId && this.opts.onNodeClick) this.opts.onNodeClick(nodeId);
    }
  };

  private handleResize() {
    if (!this.renderer) return;
    const w = this.container.clientWidth || 1;
    const h = this.container.clientHeight || 1;
    this.renderer.setSize(w, h, false);
    this.camera.aspect = w / h;
    this.camera.updateProjectionMatrix();
  }

  private animate = () => {
    if (this.disposed) return;
    this.frameId = requestAnimationFrame(this.animate);
    const dt = this.clock.getDelta();
    if (this.controls) this.controls.update();
    else if (this.config.camera?.autoRotate) {
      // 非交互态的轻量自动环绕（设计器预览 / 展示页静态呈现）
      const cam = this.config.camera;
      const dist = cam.position?.[2] ?? 120;
      const height = cam.position?.[1] ?? 60;
      const speed = cam.autoRotateSpeed ?? 0.3;
      const t = this.clock.elapsedTime * speed;
      this.camera.position.set(Math.cos(t) * dist, height, Math.sin(t) * dist);
      const target = cam.target ?? DEFAULT_CAMERA_TARGET;
      this.camera.lookAt(target[0], target[1], target[2]);
    }
    this.updateLabels();
    if (this.renderer) this.renderer.render(this.scene, this.camera);
  };

  /** 将节点世界坐标投影到容器像素坐标，定位 DOM 标签 */
  private updateLabels() {
    if (!this.renderer) return;
    const w = this.container.clientWidth || 1;
    const h = this.container.clientHeight || 1;
    const v = new THREE.Vector3();
    for (const rn of this.runtimeNodes) {
      rn.marker.getWorldPosition(v);
      v.project(this.camera);
      const behind = v.z > 1;
      if (behind) {
        rn.labelEl.style.display = 'none';
        continue;
      }
      const x = (v.x * 0.5 + 0.5) * w;
      const y = (-v.y * 0.5 + 0.5) * h;
      rn.labelEl.style.display = 'block';
      rn.labelEl.style.left = `${x}px`;
      rn.labelEl.style.top = `${y}px`;
    }
  }

  dispose() {
    if (this.disposed) return;
    this.disposed = true;
    cancelAnimationFrame(this.frameId);
    this.resizeObserver?.disconnect();
    this.resizeObserver = null;
    if (this.controls) {
      this.renderer?.domElement.removeEventListener('click', this.handleClick);
      this.controls.dispose();
      this.controls = null;
    }
    this.clearModel();
    this.clearFallback();
    for (const rn of this.runtimeNodes) {
      this.nodeGroup.remove(rn.marker);
      rn.marker.geometry.dispose();
      (rn.marker.material as THREE.Material).dispose();
      rn.labelEl.remove();
    }
    this.runtimeNodes = [];
    this.lights.forEach((l) => this.scene.remove(l));
    this.lights = [];
    if (this.renderer) {
      this.renderer.dispose();
      this.renderer.domElement.remove();
      this.renderer = null;
    }
  }
}

/**
 * 由配置计算大屏类型：2d→0 / hybrid→2 / 3d→1（缺省 0），与后端 deriveScreenType 对齐。
 * 前端用于：新建/保存时同步 screenType；读取 screen.screenType 反推初始 mode。
 */
export const screenTypeFromConfig = (config: ScreenConfig | null | undefined): number => {
  const mode = config?.mode;
  if (mode === '3d') return 1;
  if (mode === 'hybrid') return 2;
  return 0;
};

/** 由 screenType 反推初始 mode（设计器首次加载用） */
export const modeFromScreenType = (screenType?: number | string | null): ScreenConfig['mode'] => {
  const t = Number(screenType);
  if (t === 1) return '3d';
  if (t === 2) return 'hybrid';
  return '2d';
};
