import { Component, Input, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { FormControl } from '@angular/forms';
import { first } from 'rxjs/operators';
import { ApiPlot } from '../../../../api/model/apiPlot';
import { GisService } from '../../../shared-services/gis.service';

/**
 * Busca parcelas del productor en el GIS institucional y deja elegir cuáles incorporar.
 *
 * <p>No guarda nada: devuelve las seleccionadas para que se añadan al formulario del
 * productor y se guarden por el camino habitual. Así la persona revisa lo que llega antes
 * de que quede registrado, y las parcelas incorporadas obtienen su GeoID como cualquier
 * otra al guardarse.</p>
 */
@Component({
  selector: 'app-gis-import-modal',
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: false,
  templateUrl: './gis-import-modal.component.html',
  styleUrls: ['./gis-import-modal.component.scss']
})
export class GisImportModalComponent implements OnInit {

  @Input()
  producerCode: string = null;

  /** Empresa desde la que se importa. */
  @Input()
  companyId: number = null;

  /** Códigos externos ya incorporados, para no ofrecer duplicados. */
  @Input()
  alreadyImported: Array<string> = [];

  searchControl = new FormControl(null);

  results: Array<ApiPlot> = [];
  selected: { [externalId: string]: boolean } = {};

  searching = false;
  searched = false;
  errorMessage: string = null;

  constructor(public activeModal: NgbActiveModal,
              private gisService: GisService) {
  }

  ngOnInit(): void {
    if (this.producerCode) {
      this.searchControl.setValue(this.producerCode);
      this.search();
    }
  }

  search(): void {

    const code = (this.searchControl.value || '').trim();

    if (!code) {
      this.errorMessage = $localize`:@@gisImport.error.noCode:Enter the producer code used in the geospatial system.`;
      return;
    }

    this.searching = true;
    this.errorMessage = null;
    this.results = [];
    this.selected = {};

    this.gisService.findPlotsByProducer(code, this.companyId).pipe(first()).subscribe({
      next: plots => {
        this.results = plots;
        this.searching = false;
        this.searched = true;
      },
      error: () => {
        this.errorMessage = $localize`:@@gisImport.error.failed:The geospatial system could not be queried.`;
        this.searching = false;
        this.searched = true;
      }
    });
  }

  isAlreadyImported(plot: ApiPlot): boolean {
    return !!plot.externalId && this.alreadyImported.indexOf(plot.externalId) !== -1;
  }

  toggle(plot: ApiPlot): void {
    if (this.isAlreadyImported(plot)) {
      return;
    }
    this.selected[plot.externalId] = !this.selected[plot.externalId];
  }

  get selectedCount(): number {
    return Object.keys(this.selected).filter(k => this.selected[k]).length;
  }

  /** Cuántos vértices trae la parcela, que es lo que dice si la geometría llegó completa. */
  vertexCount(plot: ApiPlot): number {
    return plot.coordinates ? plot.coordinates.length : 0;
  }

  confirm(): void {
    this.activeModal.close(this.results.filter(p => this.selected[p.externalId]));
  }
}
