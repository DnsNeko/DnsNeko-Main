import { Camera, Object3D, Raycaster, Renderer, Vector2 } from "three";
import { DragConfig } from '../../lib/interface';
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
    options: DragConfig;
    rotationVelocity: {
        x: number;
        y: number;
    };
    mouse: Vector2;
    polarAnglePadding: number;
    minPolarAngle: number;
    maxPolarAngle: number;
    pitch: number;
    yaw: number;
    enableZoom: boolean;
    targetCameraDistance: number;
    minCameraDistance: number;
    maxCameraDistance: number;
    zoomDamping: number;
    onMouseDownHandler: (event: MouseEvent) => void;
    onMouseMoveHandler: (event: MouseEvent) => void;
    onMouseUpHandler: (event: MouseEvent) => void;
    onMouseLeaveHandler: () => void;
    onWheelHandler: (event: WheelEvent) => void;
    constructor(yawContainer: Object3D, pitchContainer: Object3D, camera: Camera, renderer: Renderer, options: Partial<DragConfig>);
    onMouseDown(event: MouseEvent): void;
    onMouseMove(event: MouseEvent): void;
    onMouseUp(event: MouseEvent): void;
    onMouseLeave(): void;
    syncRotationState(): void;
    onWheel(event: WheelEvent): void;
    applyRotation(deltaX: number, deltaY: number): void;
    rotateByYaw(delta: number): void;
    rotateByEarthAxis(delta: number): void;
    isDraggingEarth(event: MouseEvent): boolean;
    update(): void;
    dispose(): void;
}
