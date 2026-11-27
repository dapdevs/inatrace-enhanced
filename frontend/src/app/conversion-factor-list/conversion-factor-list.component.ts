import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { first, take } from 'rxjs/operators';
import { GlobalEventManagerService } from '../core/global-event-manager.service';
import { NgbModalImproved } from '../core/ngb-modal-improved/ngb-modal-improved.service';
import { AuthService } from '../core/auth.service';
import { ApiConversionFactor, ConversionFactorService } from '../shared-services/conversion-factor.service';
import { ConversionFactorDetailModalComponent } from './conversion-factor-detail-modal/conversion-factor-detail-modal.component';

/**
 * Administración de los factores de conversión.
 *
 * <p>Cuánto sale de lo que entra es una cifra de la institución, distinta en cada una. Esta
 * pantalla es lo que permite que la carguen ellas y no un desarrollador.</p>
 */
@Component({
  selector: 'app-conversion-factor-list',
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: false,
  templateUrl: './conversion-factor-list.component.html',
  styleUrls: ['./conversion-factor-list.component.scss']
})
export class ConversionFactorListComponent implements OnInit {

  factors: Array<ApiConversionFactor> = [];
  isRegionalAdmin = false;

  constructor(private service: ConversionFactorService,
              private globalEventsManager: GlobalEventManagerService,
              private modalService: NgbModalImproved,
              private authService: AuthService) {
  }

  ngOnInit(): void {
    this.authService.userProfile$.pipe(take(1)).subscribe(p => {
      this.isRegionalAdmin = p?.role === 'REGIONAL_ADMIN';
    });
    this.reload();
  }

  reload(): void {
    this.globalEventsManager.showLoading(true);
    this.service.getFactors().pipe(first()).subscribe({
      next: f => { this.factors = f; this.globalEventsManager.showLoading(false); },
      error: () => this.globalEventsManager.showLoading(false)
    });
  }

  newFactor(): void {
    this.modalService.open(ConversionFactorDetailModalComponent, { centered: true, size: 'lg' }, {
      title: $localize`:@@convFactorList.modal.new:New conversion factor`,
      conversionFactor: null,
      saveCallback: () => this.reload()
    });
  }

  editFactor(factor: ApiConversionFactor): void {
    this.modalService.open(ConversionFactorDetailModalComponent, { centered: true, size: 'lg' }, {
      title: $localize`:@@convFactorList.modal.edit:Edit conversion factor`,
      conversionFactor: factor,
      saveCallback: () => this.reload()
    });
  }

  deleteFactor(factor: ApiConversionFactor): void {

    if (this.isRegionalAdmin || !factor.id) {
      return;
    }

    const question = $localize`:@@convFactorList.delete.confirm:Delete this conversion factor?`;

    if (!confirm(`${question}\n\n${factor.inputSemiProductName} → ${factor.outputSemiProductName}`)) {
      return;
    }

    this.service.delete(factor.id).pipe(first()).subscribe(() => this.reload());
  }

  /** De cada cien que entran, cuántos salen. Es más legible que el factor crudo. */
  perHundred(factor: ApiConversionFactor): number {
    return factor.factor != null ? Math.round(factor.factor * 100 * 10000) / 10000 : null;
  }
}
