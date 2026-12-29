import { Group, Mesh, SphereGeometry } from "three";
import Store from '../../lib/store/store';
import { Texture } from "three/src/textures/Texture";
declare class CreateEarth {
    materialMap: Record<string, (map?: Texture) => any>;
    private _config;
    private _store;
    constructor(store: Store);
    private normalizeMaterialKey;
    createSphereMesh(): Mesh<SphereGeometry, any>;
    createTextureSphereMesh(): Mesh<SphereGeometry, any>;
    create(): Group;
}
export default CreateEarth;
