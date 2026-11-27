import { Component, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { first, take } from 'rxjs/operators';
import { GlobalEventManagerService } from '../core/global-event-manager.service';
import { NgbModalImproved } from '../core/ngb-modal-improved/ngb-modal-improved.service';
import { AuthService } from '../core/auth.service';
import { ApiCertificationType, CertificationTypeService } from '../shared-services/certification-type.service';
import { CertificationTypeDetailModalComponent } from './certification-type-detail-modal/certification-type-detail-modal.component';

/**
 * Administración del catálogo de sellos y certificaciones.
 *
 * <p>Existe para que la institución cargue sus propios sellos y denominaciones de origen sin
 * depender de un desarrollador: antes eran cuatro valores escritos en el código.</p>
 */
@Component({
  selector: 'app-certification-type-list',
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: false,
  templateUrl: './certification-type-list.component.html',
  styleUrls: ['./certification-type-list.component.scss']
})
export class CertificationTypeListComponent implements OnInit {

  types: Array<ApiCertificationType> = [];
  isRegionalAdmin = false;
  message: string = null;

  constructor(private service: CertificationTypeService,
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
    this.service.getAllCertificationTypes().pipe(first()).subscribe({
      next: t => { this.types = t; this.globalEventsManager.showLoading(false); },
      error: () => this.globalEventsManager.showLoading(false)
    });
  }

  newType(): void {
    this.modalService.open(CertificationTypeDetailModalComponent, { centered: true, size: 'lg' }, {
      title: $localize`:@@certTypeList.modal.new:New certification type`,
      update: false,
      certificationType: null,
      saveCallback: () => this.reload()
    });
  }

  editType(type: ApiCertificationType): void {
    this.modalService.open(CertificationTypeDetailModalComponent, { centered: true, size: 'lg' }, {
      title: $localize`:@@certTypeList.modal.edit:Edit certification type`,
      update: true,
      certificationType: type,
      saveCallback: () => this.reload()
    });
  }

  deleteType(type: ApiCertificationType): void {

    if (this.isRegionalAdmin || !type.id) {
      return;
    }

    if (!confirm($localize`:@@certTypeList.delete.confirm:Delete this certification type?` + `\n\n${type.label}`)) {
      return;
    }

    this.message = null;

    this.service.delete(type.id).pipe(first()).subscribe({
      next: () => this.reload(),
      // El servidor rechaza borrar un tipo en uso y explica por qué: se muestra tal cual,
      // porque el motivo es lo útil.
      error: r => this.message = r?.error?.errorMessage
        ?? $localize`:@@certTypeList.delete.error:It could not be deleted.`
    });
  }
}
