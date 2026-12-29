import { Camera, Object3D, Raycaster, Renderer, Vector2 } from "three";
import { DragConfig } from "@/lib/interface";

export default class EarthController {
  yawContainer: Object3D;
  pitchContainer: Object3D;
  camera: Camera;
  domElement: HTMLCanvasElement;
  isDragging: boolean;
  previousMousePosition: {
    x: number;
    y: number;
  };
  raycaster: Raycaster;
  options: DragConfig = {
    rotationSpeed: 1,
    inertiaFactor: 0.95,
    panSpeed: 1,
    disableX: false,
    disableY: false,
  };
  rotationVelocity: {
    x: number;
    y: number;
  };
  mouse: Vector2;
  polarAnglePadding = 0.08;
  minPolarAngle = -Math.PI / 2 + this.polarAnglePadding;
  maxPolarAngle = Math.PI / 2 - this.polarAnglePadding;
  pitch = 0;
  yaw = 0;
  enableZoom = true;
  targetCameraDistance = 0;
  minCameraDistance = 0;
  maxCameraDistance = 0;
  zoomDamping = 0.15;
  onMouseDownHandler: (event: MouseEvent) => void;
  onMouseMoveHandler: (event: MouseEvent) => void;
  onMouseUpHandler: (event: MouseEvent) => void;
  onMouseLeaveHandler: () => void;
  onWheelHandler: (event: WheelEvent) => void;
  constructor(
    yawContainer: Object3D,
    pitchContainer: Object3D,
    camera: Camera,
    renderer: Renderer,
    options: Partial<DragConfig>,
  ) {
    this.yawContainer = yawContainer;
    this.pitchContainer = pitchContainer;
    this.camera = camera;
    this.domElement = renderer.domElement as HTMLCanvasElement;
    this.isDragging = false;
    this.previousMousePosition = { x: 0, y: 0 };
    Object.assign(this.options, options);
    this.options.inertiaFactor > 1
      ? (this.options.inertiaFactor = 1)
      : this.options.inertiaFactor;
    this.raycaster = new Raycaster();
    this.rotationVelocity = { x: 0, y: 0 };
    this.mouse = new Vector2();
    this.syncRotationState();
    this.onMouseDownHandler = this.onMouseDown.bind(this);
    this.onMouseMoveHandler = this.onMouseMove.bind(this);
    this.onMouseUpHandler = this.onMouseUp.bind(this);
    this.onMouseLeaveHandler = this.onMouseLeave.bind(this);
    this.onWheelHandler = this.onWheel.bind(this);
    this.domElement.style.cursor = "grab";
    this.domElement.addEventListener(
      "mousedown",
      this.onMouseDownHandler,
      false,
    );
    document.addEventListener(
      "mousemove",
      this.onMouseMoveHandler,
      false,
    );
    document.addEventListener(
      "mouseup",
      this.onMouseUpHandler,
      false,
    );
    this.domElement.addEventListener(
      "mouseleave",
      this.onMouseLeaveHandler,
      false,
    );
    this.domElement.addEventListener(
      "wheel",
      this.onWheelHandler,
      { passive: false },
    );
  }

  onMouseDown(event: MouseEvent) {
    if (event.button !== 0) return;
    this.syncRotationState();
    this.isDragging = true;
    this.previousMousePosition.x = event.clientX;
    this.previousMousePosition.y = event.clientY;
    this.domElement.style.cursor = "grabbing";
  }

  onMouseMove(event: MouseEvent) {
    if (this.isDragging) {
      const deltaX = event.clientX - this.previousMousePosition.x;
      const deltaY = event.clientY - this.previousMousePosition.y;
      if (event.ctrlKey || event.metaKey) {
        const scale = this.yawContainer.scale?.x || 1;
        const panScale = this.options.panSpeed / scale;
        this.yawContainer.position.x += deltaX * panScale;
        this.yawContainer.position.y -= deltaY * panScale;
      } else {
        if (!this.options.disableY) {
          this.rotationVelocity.x = deltaY * this.options.rotationSpeed * 0.01;
        }
        if (!this.options.disableX) {
          this.rotationVelocity.y = deltaX * this.options.rotationSpeed * -0.01;
        }
        this.applyRotation(this.rotationVelocity.x, this.rotationVelocity.y);
      }

      this.previousMousePosition.x = event.clientX;
      this.previousMousePosition.y = event.clientY;
    }
  }

  onMouseUp(event: MouseEvent) {
    this.isDragging = false;
    this.domElement.style.cursor = "grab";
  }

  onMouseLeave() {
    if (!this.isDragging) {
      this.domElement.style.cursor = "grab";
    }
  }

  syncRotationState() {
    this.pitch = this.yawContainer.rotation.x;
    this.yaw = this.pitchContainer.rotation.y;
    this.yawContainer.rotation.set(this.pitch, 0, 0, "XYZ");
    this.pitchContainer.rotation.set(0, this.yaw, 0, "XYZ");
    const currentDistance = this.camera.position.length() || 1;
    this.targetCameraDistance = currentDistance;
    this.minCameraDistance = currentDistance * 0.55;
    this.maxCameraDistance = currentDistance * 1.8;
  }

  onWheel(event: WheelEvent) {
    if (!this.enableZoom) return;
    event.preventDefault();
    const speed = event.ctrlKey ? 0.002 : 0.0004;
    const delta = event.deltaY * this.targetCameraDistance * speed;
    const nextDistance = this.targetCameraDistance + delta;
    this.targetCameraDistance = Math.max(
      this.minCameraDistance,
      Math.min(this.maxCameraDistance, nextDistance),
    );
  }

  applyRotation(deltaX: number, deltaY: number) {
    if (!this.options.disableX) {
      this.yaw -= deltaY;
    }
    if (!this.options.disableY) {
      const nextPitch = this.pitch + deltaX;
      const clampedPitch = Math.max(
        this.minPolarAngle,
        Math.min(this.maxPolarAngle, nextPitch),
      );
      this.pitch = clampedPitch;
      if (clampedPitch !== nextPitch) {
        this.rotationVelocity.x = 0;
      }
    }
    this.yawContainer.rotation.set(this.pitch, 0, 0, "XYZ");
    this.pitchContainer.rotation.set(0, this.yaw, 0, "XYZ");
  }

  rotateByYaw(delta: number) {
    this.rotateByEarthAxis(delta);
  }

  rotateByEarthAxis(delta: number) {
    if (this.options.disableX) return;
    this.yaw += delta;
    this.pitchContainer.rotation.set(0, this.yaw, 0, "XYZ");
  }

  // todo
  isDraggingEarth(event: MouseEvent) {
    this.mouse.x = (event.clientX / window.innerWidth) * 2 - 1;
    this.mouse.y = -(event.clientY / window.innerHeight) * 2 + 1;

    // 更新射线与摄像机和鼠标位置
    // raycaster.setFromCamera(this.mouse, camera);

    // 检查射线与地球的交点
    const intersects = this.raycaster.intersectObject(this.yawContainer, true);
    return intersects.length > 0;
  }
  update() {
    if (!this.isDragging) {
      this.applyRotation(this.rotationVelocity.x, this.rotationVelocity.y);
      this.rotationVelocity.x *= this.options.inertiaFactor;
      this.rotationVelocity.y *= this.options.inertiaFactor;
      if (Math.abs(this.rotationVelocity.x) < 0.00001) {
        this.rotationVelocity.x = 0;
      }
      if (Math.abs(this.rotationVelocity.y) < 0.00001) {
        this.rotationVelocity.y = 0;
      }
    }
    if (this.enableZoom) {
      const currentDistance = this.camera.position.length() || 1;
      const nextDistance = currentDistance +
        (this.targetCameraDistance - currentDistance) * this.zoomDamping;
      const direction = this.camera.position.clone().normalize();
      if (direction.lengthSq() === 0) {
        direction.set(0, 0, 1);
      }
      this.camera.position.copy(direction.multiplyScalar(nextDistance));
    }
  }

  dispose() {
    this.domElement.removeEventListener("mousedown", this.onMouseDownHandler, false);
    this.domElement.removeEventListener("mouseleave", this.onMouseLeaveHandler, false);
    this.domElement.removeEventListener("wheel", this.onWheelHandler);
    document.removeEventListener("mousemove", this.onMouseMoveHandler, false);
    document.removeEventListener("mouseup", this.onMouseUpHandler, false);
  }
}
