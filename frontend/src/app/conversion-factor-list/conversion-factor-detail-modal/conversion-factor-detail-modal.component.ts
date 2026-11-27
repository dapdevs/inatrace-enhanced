import { Component, Input, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { NgbActiveModal } from '@ng-bootstrap/ng-bootstrap';
import { FormControl, FormGroup, Validators } from '@angular/forms';
import { first } from 'rxjs/operators';
import { ApiConversionFactor, ConversionFactorService } from '../../shared-services/conversion-factor.service';
import { ActiveSemiProductsService } from '../../shared-services/active-semi-products.service';

@Component({
  selector: 'app-conversion-factor-detail-modal',
  changeDetection: ChangeDetectionStrategy.Eager,
  standalone: false,
  templateUrl: './conversion-factor-detail-modal.component.html',
  styleUrls: ['./conversion-factor-detail-modal.component.scss']
})
export class ConversionFactorDetailModalComponent implements OnInit {

  @Input() title: string = null;
  @Input() conversionFactor: ApiConversionFactor = null;
  @Input() public saveCallback: () => void;

  form: FormGroup;
  submitted = false;
  errorMessage: string = null;

  inputSemiProduct = new FormControl(null, Validators.required);
  outputSemiProduct = new FormControl(null, Validators.required);

  constructor(public activeModal: NgbActiveModal,
              private service: ConversionFactorService,
              public semiProductsCodebook: ActiveSemiProductsService) {
  }

  ngOnInit(): void {

    const f = this.conversionFactor || {};

    this.form = new FormGroup({
      id: new FormControl(f.id ?? null),
      inputSemiProductId: new FormControl(f.inputSemiProductId ?? null, Validators.required),
      outputSemiProductId: new FormControl(f.outputSemiProductId ?? null, Validators.required),
      factor: new FormControl(f.factor ?? null, Validators.required),
      notes: new FormControl(f.notes ?? null),
      enabled: new FormControl(f.enabled ?? true)
    });

    if (f.inputSemiProductId) {
      this.inputSemiProduct.setValue({ id: f.inputSemiProductId, name: f.inputSemiProductName });
    }
    if (f.outputSemiProductId) {
      this.outputSemiProduct.setValue({ id: f.outputSemiProductId, name: f.outputSemiProductName });
    }
  }

  setInput(event: any): void {
    this.form.get('inputSemiProductId').setValue(event ? event.id : null);
  }

  setOutput(event: any): void {
    this.form.get('outputSemiProductId').setValue(event ? event.id : null);
  }

  /**
   * Vista previa de lo que significa el factor, sobre cien unidades.
   *
   * <p>Un número como 0,20 dice poco por sí solo; «de 100 salen 20» dice si está bien puesto,
   * y sobre todo delata un factor escrito con la coma mal puesta.</p>
   */
  get preview(): number {
    const factor = Number(this.form?.get('factor')?.value);
    return isNaN(factor) ? null : Math.round(factor * 100 * 10000) / 10000;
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
          ?? $localize`:@@convFactor.error.generic:The conversion factor could not be saved.`;
      }
    });
  }
}
