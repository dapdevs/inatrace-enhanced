import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { first, take } from 'rxjs/operators';
import { GlobalEventManagerService } from '../core/global-event-manager.service';
import { NgbModalImproved } from '../core/ngb-modal-improved/ngb-modal-improved.service';
import { AuthService } from '../core/auth.service';
import { ApiMapLayer, MapLayerService } from '../shared-services/map-layer.service';
import { MapLayerDetailModalComponent } from './map-layer-detail-modal/map-layer-detail-modal.component';

/**
 * Administración del catálogo de capas geoespaciales.
 *
 * <p>Existe para que la institución incorpore fuentes nuevas —deforestación, cobertura
 * forestal, áreas protegidas— sin que haga falta un desarrollador ni un despliegue.</p>
 */
@Component({
  selector: 'app-map-layer-list',
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: false,
  templateUrl: './map-layer-list.component.html',
  styleUrls: ['./map-layer-list.component.scss']
})
export class MapLayerListComponent implements OnInit {

  layers: Array<ApiMapLayer> = [];
  count = 0;

  /** El borrado queda reservado al administrador del sistema. */
  isRegionalAdmin = false;

  constructor(private mapLayerService: MapLayerService,
              private globalEventsManager: GlobalEventManagerService,
              private modalService: NgbModalImproved,
              private authService: AuthService) {
  }

  ngOnInit(): void {

    this.authService.userProfile$.pipe(take(1)).subscribe(profile => {
      this.isRegionalAdmin = profile?.role === 'REGIONAL_ADMIN';
    });

    this.reload();
  }

  reload(): void {
    this.globalEventsManager.showLoading(true);
    this.mapLayerService.getMapLayerList({ limit: 100, sortBy: 'sortOrder', sort: 'ASC' })
      .pipe(first())
      .subscribe({
        next: result => {
          this.layers = result.items;
          this.count = result.count;
          this.globalEventsManager.showLoading(false);
        },
        error: () => {
          this.globalEventsManager.showLoading(false);
        }
      });
  }

  newLayer(): void {
    this.modalService.open(MapLayerDetailModalComponent, { centered: true, size: 'lg' }, {
      title: $localize`:@@mapLayerList.modal.new:New map layer`,
      update: false,
      mapLayer: null,
      saveCallback: () => this.reload()
    });
  }

  editLayer(layer: ApiMapLayer): void {
    this.modalService.open(MapLayerDetailModalComponent, { centered: true, size: 'lg' }, {
      title: $localize`:@@mapLayerList.modal.edit:Edit map layer`,
      update: true,
      mapLayer: layer,
      saveCallback: () => this.reload()
    });
  }

  deleteLayer(layer: ApiMapLayer): void {

    if (this.isRegionalAdmin || !layer.id) {
      return;
    }

    const question = $localize`:@@mapLayerList.delete.confirm:Delete this layer from the catalog?`;

    if (!confirm(`${question}\n\n${layer.label}`)) {
      return;
    }

    this.mapLayerService.deleteMapLayer(layer.id).pipe(first()).subscribe(() => this.reload());
  }

  typeLabel(type: string): string {
    switch (type) {
      case 'XYZ': return $localize`:@@mapLayer.type.xyz:XYZ tiles`;
      case 'WMS': return $localize`:@@mapLayer.type.wms:WMS`;
      case 'ARCGIS_REST': return $localize`:@@mapLayer.type.arcgis:ArcGIS REST`;
      case 'GEOJSON': return $localize`:@@mapLayer.type.geojson:GeoJSON`;
      default: return type;
    }
  }
}
