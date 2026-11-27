import { Component, EventEmitter, Input, OnInit, Output, ViewChild, ChangeDetectionStrategy } from '@angular/core';
import {UntypedFormArray, UntypedFormControl, UntypedFormGroup} from '@angular/forms';
import {ApiProductType} from '../../../../api/model/apiProductType';
import {CompanyProductTypesService} from '../../../shared-services/company-product-types.service';
import {ApiPlotCoordinate} from '../../../../api/model/apiPlotCoordinate';
import {PlotCoordinatesManagerService} from '../../../shared-services/plot-coordinates-manager.service';
import {ApiPlot} from '../../../../api/model/apiPlot';
import {ListEditorManager} from '../../../shared/list-editor/list-editor-manager';
import {defaultEmptyObject} from '../../../../shared/utils';
import {Subject} from 'rxjs/internal/Subject';
import {ApiPlotValidationScheme} from './validation';
import {NgbModalImproved} from '../../../core/ngb-modal-improved/ngb-modal-improved.service';
import {
  OpenPlotDetailsExternallyModalComponent
} from '../../company-farmers/open-plot-details-externally-modal/open-plot-details-externally-modal.component';
import { GisService } from '../../../shared-services/gis.service';
import { GisImportModalComponent } from '../gis-import-modal/gis-import-modal.component';
import { first } from 'rxjs/operators';

@Component({
    selector: 'app-plots-form',
    templateUrl: './plots-form.component.html',
    styleUrls: ['./plots-form.component.scss'],
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: false
})
export class PlotsFormComponent implements OnInit {

  plotCoordinates: ApiPlotCoordinate[] = [];

  plots: ApiPlot[] = [];
  productTypes: ApiProductType[] = [];
  plotCoordinatesManager: PlotCoordinatesManagerService = new PlotCoordinatesManagerService();

  pin: ApiPlotCoordinate;
  plotsListManager: any;

  drawPlotSubject = new Subject<boolean>();

  initialLat: number;
  initialLng: number;

  @Input()
  productTypesCodebook: CompanyProductTypesService;

  @Input()
  form: UntypedFormGroup; // contains the plots control

  @Input()
  submitted = false;

  @Input()
  updateMode: boolean;

  /** Empresa del productor; la importación desde el GIS se hace a nombre de ella. */
  @Input()
  companyId: number;

  @Output()
  uploadGeoData = new EventEmitter<void>();

  @Output()
  exportGeoData = new EventEmitter<void>();

  @Output()
  savePlot = new EventEmitter<void>();

  @Output()
  deletePlot = new EventEmitter<void>();

  static ApiPlotCreateEmptyObject(): ApiPlot {
    const obj = ApiPlot.formMetadata();
    return defaultEmptyObject(obj) as ApiPlot;
  }

  static ApiPlotEmptyObjectFormFactory(): () => UntypedFormControl {
    return () => {
      return new UntypedFormControl(PlotsFormComponent.ApiPlotCreateEmptyObject(), ApiPlotValidationScheme.validators);
    };
  }
  
  /** Solo se ofrece importar del GIS si la instancia tiene uno conectado. */
  gisEnabled = false;

  constructor(private modalService: NgbModalImproved,
              private gisService: GisService) {
  }

  ngOnInit(): void {

    this.gisService.getStatus().pipe(first()).subscribe(status => {
      this.gisEnabled = !!status?.enabled;
    });

    this.plots = this.form.get('plots')?.value ?? [];

    // Navegación segura: un productor sin ubicación registrada hacía que esto lanzara
    // TypeError y abortara el resto de ngOnInit, dejando el editor de parcelas a medio
    // inicializar. Ver hallazgo H13.
    const location = this.form.get('location')?.value;

    this.pin = {
      latitude: location?.latitude,
      longitude: location?.longitude,
    };

    this.initialLat = this.form.get('location')?.get('address')?.get('country')?.value?.latitude;
    this.initialLng = this.form.get('location')?.get('address')?.get('country')?.value?.longitude;

    this.initializeListManager();
    this.initializeMarker();
  }

  initializeMarker() {

    if (!this.form.get('latitude') || !this.form.get('longitude')) {
      return;
    }
    const lat = this.form.get('latitude').value;
    const lng = this.form.get('longitude').value;
    if (lng == null || lat == null) {
      return;
    }

    this.pin = {
      latitude: lat,
      longitude: lng
    };
  }

  initializeListManager() {
    this.plotsListManager = new ListEditorManager<ApiPlot>(
      this.form.get('plots') as UntypedFormArray,
      PlotsFormComponent.ApiPlotEmptyObjectFormFactory(),
      ApiPlotValidationScheme
    );
  }

  updateLonLat(coordinates: ApiPlotCoordinate[]) {
    if (coordinates) {
      this.form.get('location.latitude').setValue(coordinates[0].latitude);
      this.form.get('location.longitude').setValue(coordinates[0].longitude);
    } else {
      this.form.get('location.latitude').setValue(null);
      this.form.get('location.longitude').setValue(null);
    }
    this.form.get('location.latitude').markAsDirty();
    this.form.get('location.longitude').markAsDirty();
  }

  drawPlot() {
    this.drawPlotSubject.next(true);
  }

  updateFormGeoId(apiPlot: ApiPlot) {
    const currentPlotsValue = this.form.get('plots').value as ApiPlot[];
    currentPlotsValue.forEach(plot => {
      if (plot.id === apiPlot.id) {
        plot.geoId = apiPlot.geoId;
      }
    });
    // update
    this.form.get('plots').setValue(currentPlotsValue);
  }

  /**
   * Trae parcelas del GIS institucional y las añade al formulario como candidatas.
   *
   * <p>No se guarda nada acá: quedan en el formulario para revisarse y se persisten con el
   * resto del productor. Al guardarse obtienen su GeoID como cualquier otra parcela.</p>
   */
  importFromGis() {

    const plotsArray = this.form.get('plots') as UntypedFormArray;
    const yaImportadas = (plotsArray.value as Array<ApiPlot>)
      .map(plot => plot.externalId)
      .filter(externalId => !!externalId);

    const modalRef = this.modalService.open(GisImportModalComponent, {
      centered: true,
      size: 'lg'
    }, {
      producerCode: this.form.get('farmerCompanyInternalId')?.value ?? null,
      companyId: this.companyId,
      alreadyImported: yaImportadas
    });

    modalRef.result.then((seleccionadas: Array<ApiPlot>) => {

      if (!seleccionadas || seleccionadas.length === 0) {
        return;
      }

      seleccionadas.forEach(parcelaExterna => {
        const parcela = PlotsFormComponent.ApiPlotCreateEmptyObject();
        parcela.plotName = parcelaExterna.plotName;
        parcela.externalId = parcelaExterna.externalId;
        parcela.coordinates = parcelaExterna.coordinates;
        plotsArray.push(new UntypedFormControl(parcela, ApiPlotValidationScheme.validators));
      });

      plotsArray.markAsDirty();
      this.plots = plotsArray.value;
    }, () => {
      // El modal se cerró sin importar nada.
    });
  }

  openGeoIdWhisp($geoId: string) {
    const modalRef = this.modalService.open(OpenPlotDetailsExternallyModalComponent, {
      centered: true,
      backdrop: 'static',
      keyboard: false,
      size: 'xxl',
      scrollable: true
    });
    Object.assign(modalRef.componentInstance, {
      geoId: $geoId
    });
    modalRef.result.then();
  }
}
