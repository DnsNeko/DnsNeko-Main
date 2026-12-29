import { BufferGeometry, Group, Line, LineBasicMaterial, LineLoop, Vector3 } from "three";
import { StoreConfig } from "@/lib/interface";
import Store from "@/lib/store/store";
import { lon2xyz } from "@/lib/utils/math";

export default class Graticule {
  private readonly _config: StoreConfig;

  constructor(store: Store) {
    this._config = store.getConfig();
  }

  private createLongitude(lon: number) {
    const points: Vector3[] = [];
    for (let lat = -90; lat <= 90; lat += 3) {
      const { x, y, z } = lon2xyz(this._config.R, lon, lat, 1.003);
      points.push(new Vector3(x, y, z));
    }
    const geometry = new BufferGeometry().setFromPoints(points);
    const material = new LineBasicMaterial({
      color: this._config.graticuleStyle.color,
      transparent: true,
      opacity: this._config.graticuleStyle.opacity ?? 0.35,
    });
    const line = new Line(geometry, material);
    line.name = `graticule-lon-${lon}`;
    line.userData.figureType = "graticule";
    return line;
  }

  private createLatitude(lat: number) {
    const points: Vector3[] = [];
    for (let lon = -180; lon <= 180; lon += 3) {
      const { x, y, z } = lon2xyz(this._config.R, lon, lat, 1.003);
      points.push(new Vector3(x, y, z));
    }
    const geometry = new BufferGeometry().setFromPoints(points);
    const material = new LineBasicMaterial({
      color: this._config.graticuleStyle.color,
      transparent: true,
      opacity: this._config.graticuleStyle.opacity ?? 0.35,
    });
    const line = new LineLoop(geometry, material);
    line.name = `graticule-lat-${lat}`;
    line.userData.figureType = "graticule";
    return line;
  }

  create() {
    const group = new Group();
    group.name = "graticule";
    group.userData.figureType = "graticule";

    if (this._config.graticuleStyle.show === false) {
      return group;
    }

    const lonStep = this._config.graticuleStyle.lonStep ?? 15;
    const latStep = this._config.graticuleStyle.latStep ?? 15;

    for (let lon = -180; lon < 180; lon += lonStep) {
      group.add(this.createLongitude(lon));
    }

    for (let lat = -75; lat <= 75; lat += latStep) {
      group.add(this.createLatitude(lat));
    }

    return group;
  }
}
