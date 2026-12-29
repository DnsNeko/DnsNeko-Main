import { Group } from "three";
import Store from '../../lib/store/store';
export default class Graticule {
    private readonly _config;
    constructor(store: Store);
    private createLongitude;
    private createLatitude;
    create(): Group;
}
