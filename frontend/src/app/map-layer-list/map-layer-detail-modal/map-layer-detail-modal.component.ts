import { Component, Input, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { FormControl, FormGroup, Validators } from '@angular/forms';
import { first } from 'rxjs/operators';
import { ApiMapLayer, MapLayerService } from '../../shared-services/map-layer.service';

@Component({
  selector: 'app-map-layer-detail-modal',
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: false,
  templateUrl: './map-layer-detail-modal.component.html',
  styleUrls: ['./map-layer-detail-modal.component.scss']
})
export class MapLayerDetailModalComponent implements OnInit {

  @Input()
  title: string = null;

  @Input()
  update = false;

  @Input()
  mapLayer: ApiMapLayer = null;

  @Input()
  public saveCallback: () => void;

  form: FormGroup;
  submitted = false;
  errorMessage: string = null;

  /** Resultado de la prueba de conexión: null mientras no se ha probado. */
  testResult: { ok: boolean; message: string } = null;
  testing = false;

  /**
   * Ejemplo de plantilla XYZ. Vive en el componente y no en la plantilla porque las
   * llaves dentro de un texto traducible las interpreta Angular como expresión ICU.
   */
  readonly xyzExample = 'https://host/{z}/{x}/{y}.png';

  readonly types = [
    { value: 'XYZ', label: $localize`:@@mapLayer.type.xyz:XYZ tiles` },
    { value: 'WMS', label: $localize`:@@mapLayer.type.wms:WMS` },
    { value: 'ARCGIS_REST', label: $localize`:@@mapLayer.type.arcgis:ArcGIS REST` },
    { value: 'GEOJSON', label: $localize`:@@mapLayer.type.geojson:GeoJSON` }
  ];

  constructor(public activeModal: NgbActiveModal,
              private mapLayerService: MapLayerService) {
  }

  ngOnInit(): void {

    const layer = this.mapLayer || {};

    this.form = new FormGroup({
      id: new FormControl(layer.id ?? null),
      code: new FormControl({ value: layer.code ?? null, disabled: this.update }, Validators.required),
      label: new FormControl(layer.label ?? null, Validators.required),
      type: new FormControl(layer.type ?? 'XYZ', Validators.required),
      url: new FormControl(layer.url ?? null, Validators.required),
      layerName: new FormControl(layer.layerName ?? null),
      description: new FormControl(layer.description ?? null),
      attribution: new FormControl(layer.attribution ?? null),
      opacity: new FormControl(layer.opacity ?? 1),
      visibleByDefault: new FormControl(layer.visibleByDefault ?? false),
      enabled: new FormControl(layer.enabled ?? true),
      sortOrder: new FormControl(layer.sortOrder ?? 0)
    });

    // Al cambiar de protocolo cambia lo que hace falta llenar, y el resultado de una
    // prueba anterior deja de significar nada.
    this.form.get('type').valueChanges.subscribe(() => {
      this.testResult = null;
    });
  }

  get selectedType(): string {
    return this.form?.get('type')?.value;
  }

  /** El nombre de capa solo tiene sentido —y es obligatorio— en WMS. */
  get needsLayerName(): boolean {
    return this.selectedType === 'WMS';
  }

  /**
   * Arma una petición de muestra y comprueba que el servicio responda antes de guardar.
   *
   * <p>Sin esto, una URL mal escrita se descubre como un mapa en blanco y no como un
   * error, que es justo lo que no queremos si la institución administra sus capas sola.</p>
   */
  testConnection(): void {

    const value = this.form.getRawValue();

    if (!value.url) {
      this.testResult = { ok: false, message: $localize`:@@mapLayer.test.noUrl:Enter a URL first.` };
      return;
    }

    this.testing = true;
    this.testResult = null;

    const probeUrl = this.buildProbeUrl(value);

    // Se usa fetch en modo no-cors: no permite leer la respuesta, pero distingue
    // un servidor que contesta de uno inalcanzable, que es lo que interesa acá.
    fetch(probeUrl, { mode: 'no-cors' })
      .then(() => {
        this.testResult = { ok: true, message: $localize`:@@mapLayer.test.ok:The service responded.` };
      })
      .catch(() => {
        this.testResult = {
          ok: false,
          message: $localize`:@@mapLayer.test.fail:Could not reach the service. Check the URL.`
        };
      })
      .then(() => {
        this.testing = false;
      });
  }

  private buildProbeUrl(value: ApiMapLayer): string {

    const url = (value.url || '').trim();

    switch (value.type) {

      case 'XYZ':
        return url.replace('{z}', '1').replace('{x}', '1').replace('{y}', '1');

      case 'ARCGIS_REST':
        return `${url.replace(/\/+$/, '')}?f=json`;

      case 'WMS': {
        const separator = url.indexOf('?') === -1 ? '?' : '&';
        return `${url}${separator}SERVICE=WMS&REQUEST=GetCapabilities&VERSION=1.3.0`;
      }

      default:
        return url;
    }
  }

  save(): void {

    this.submitted = true;
    this.errorMessage = null;

    if (this.form.invalid) {
      return;
    }

    const value = this.form.getRawValue() as ApiMapLayer;

    if (this.needsLayerName && !value.layerName) {
      this.errorMessage = $localize`:@@mapLayer.error.layerName:A WMS layer needs the layer name inside the service.`;
      return;
    }

    if (value.type === 'XYZ' && (value.url || '').indexOf('{z}') === -1) {
      this.errorMessage = $localize`:@@mapLayer.error.xyz:An XYZ layer needs a tile template with {z}, {x} and {y}.`;
      return;
    }

    this.mapLayerService.saveMapLayer(value).pipe(first()).subscribe({
      next: () => {
        if (this.saveCallback) {
          this.saveCallback();
        }
        this.activeModal.close();
      },
      error: response => {
        this.errorMessage = response?.error?.errorMessage
          ?? $localize`:@@mapLayer.error.generic:The layer could not be saved.`;
      }
    });
  }
}
