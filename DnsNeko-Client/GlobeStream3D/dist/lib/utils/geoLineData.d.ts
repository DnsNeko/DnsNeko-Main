import { Feature, FeatureCollection, Geometry, Position } from "geojson";
export type GeoLineSource = Position[][] | string | FeatureCollection<Geometry> | Feature<Geometry> | Geometry;
export declare function normalizeGeoLineData(source: GeoLineSource): Position[][];
