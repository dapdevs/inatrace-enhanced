import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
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

  /**
   * Full catalog for the administration screen, enabled and disabled alike.
   */
  getMapLayerList(params: { limit?: number; offset?: number; sortBy?: string; sort?: string } = {}):
      Observable<{ items: Array<ApiMapLayer>; count: number }> {

    let httpParams = new HttpParams()
      .set('limit', String(params.limit ?? 50))
      .set('offset', String(params.offset ?? 0));

    if (params.sortBy) {
      httpParams = httpParams.set('sortBy', params.sortBy);
    }
    if (params.sort) {
      httpParams = httpParams.set('sort', params.sort);
    }

    return this.http
      .get<{ data?: { items?: Array<ApiMapLayer>; count?: number } }>(
        `${this.basePath}/api/chain/map-layer/list`, { params: httpParams })
      .pipe(map(response => ({
        items: response?.data?.items ?? [],
        count: response?.data?.count ?? 0
      })));
  }

  /**
   * Creates when the layer has no id, updates when it has one.
   */
  saveMapLayer(layer: ApiMapLayer): Observable<any> {
    return this.http.put(`${this.basePath}/api/chain/map-layer`, layer);
  }

  deleteMapLayer(id: number): Observable<any> {
    return this.http.delete(`${this.basePath}/api/chain/map-layer/${id}`);
  }
}
