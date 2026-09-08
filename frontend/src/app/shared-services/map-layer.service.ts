import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from 'src/environments/environment';

export type MapLayerType = 'WMS' | 'ARCGIS_REST' | 'GEOJSON' | 'XYZ';

/**
 * One entry of the configurable map layer catalog.
 */
export interface ApiMapLayer {
  id?: number;
  code?: string;
  label?: string;
  type?: MapLayerType;
  url?: string;
  layerName?: string;
  description?: string;
  attribution?: string;
  opacity?: number;
  visibleByDefault?: boolean;
  enabled?: boolean;
  sortOrder?: number;
}

/**
 * Reads the map layer catalog.
 *
 * <p>Written by hand instead of regenerating the whole API client, so that adding one
 * endpoint does not churn every generated file. When the client is regenerated for other
 * reasons, this can be swapped for the generated MapLayerControllerService.</p>
 */
@Injectable({ providedIn: 'root' })
export class MapLayerService {

  private readonly basePath = environment.basePath ?? '';

  constructor(private http: HttpClient) {
  }

  /**
   * Enabled layers, in display order.
   *
   * <p>A failure here must not take the map down: the catalog is an addition to the map,
   * not a requirement of it. On error the map simply renders without external layers.</p>
   */
  getActiveMapLayers(): Observable<Array<ApiMapLayer>> {
    return this.http
      .get<{ status?: string; data?: Array<ApiMapLayer> }>(`${this.basePath}/api/chain/map-layer/active`)
      .pipe(
        map(response => response?.data ?? []),
        catchError(() => of([]))
      );
  }
}
