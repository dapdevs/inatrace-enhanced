import { Component, Input, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { FormControl, FormGroup, Validators } from '@angular/forms';
import { first } from 'rxjs/operators';
import { ApiCertificationType, CertificationTypeService } from '../../shared-services/certification-type.service';

@Component({
  selector: 'app-certification-type-detail-modal',
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: false,
  templateUrl: './certification-type-detail-modal.component.html',
  styleUrls: ['./certification-type-detail-modal.component.scss']
})
export class CertificationTypeDetailModalComponent implements OnInit {

  @Input() title: string = null;
  @Input() update = false;
  @Input() certificationType: ApiCertificationType = null;
  @Input() public saveCallback: () => void;

  form: FormGroup;
  submitted = false;
  errorMessage: string = null;

  constructor(public activeModal: NgbActiveModal,
              private service: CertificationTypeService) {
  }

  ngOnInit(): void {

    const t = this.certificationType || {};

    this.form = new FormGroup({
      id: new FormControl(t.id ?? null),
      // El código queda bloqueado al editar: es lo que guardan las certificaciones ya
      // registradas, y cambiarlo las dejaría apuntando a un sello inexistente.
      code: new FormControl({ value: t.code ?? null, disabled: this.update }, Validators.required),
      label: new FormControl(t.label ?? null, Validators.required),
      description: new FormControl(t.description ?? null),
      logoUrl: new FormControl(t.logoUrl ?? null),
      enabled: new FormControl(t.enabled ?? true),
      sortOrder: new FormControl(t.sortOrder ?? 0)
    });
  }

  save(): void {

    this.submitted = true;
    this.errorMessage = null;

    if (this.form.invalid) {
      return;
    }

    this.service.save(this.form.getRawValue()).pipe(first()).subscribe({
      next: () => {
        if (this.saveCallback) { this.saveCallback(); }
        this.activeModal.close();
      },
      error: r => {
        this.errorMessage = r?.error?.errorMessage
          ?? $localize`:@@certType.error.generic:The certification type could not be saved.`;
      }
    });
  }
}
