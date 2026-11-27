import { Component, Input, OnInit, ChangeDetectionStrategy } from '@angular/core';
import { UntypedFormControl, UntypedFormGroup } from '@angular/forms';
import { GenericEditableItemComponent } from 'src/app/shared/generic-editable-item/generic-editable-item.component';
import { CertificationTypeService } from '../../shared-services/certification-type.service';
import { EnumSifrant } from '../../shared-services/enum-sifrant';
import { take } from 'rxjs/operators';
import { GlobalEventManagerService } from 'src/app/core/global-event-manager.service';
import { defaultEmptyObject, generateFormFromMetadata } from 'src/shared/utils';
import { ApiCertification } from 'src/api/model/apiCertification';
import { faStamp } from '@fortawesome/free-solid-svg-icons';
import { Router } from '@angular/router';
import { FileSaverService } from 'ngx-filesaver';
import { CommonControllerService } from 'src/api/api/commonController.service';
import { ApiDocument } from 'src/api/model/apiDocument';
import { ApiCertificationValidationScheme } from 'src/app/m-product/product-label/validation';

@Component({
    selector: 'app-certification-and-standard-item',
    templateUrl: './certification-and-standard-item.component.html',
    styleUrls: ['./certification-and-standard-item.component.scss'],
    changeDetection: ChangeDetectionStrategy.Eager,
    standalone: false
})
export class CertificationAndStandardItemComponent extends GenericEditableItemComponent<ApiCertification> implements OnInit {

  constructor(
    protected globalEventsManager: GlobalEventManagerService,
    protected router: Router,
    private fileSaverService: FileSaverService,
    private commonController: CommonControllerService,
    private certificationTypeService: CertificationTypeService
  ) {
    super(globalEventsManager);

    this.certificationTypeService.getAsChoices().pipe(take(1)).subscribe(choices => {
      this.certificationTypesCodebook = EnumSifrant.fromObject(choices);
    });
  }

  /**
   * Sellos disponibles, leídos del catálogo. Antes eran cuatro valores escritos acá mismo,
   * de modo que añadir una denominación de origen exigía tocar código y desplegar.
   * Arranca vacío y se llena al recibir el catálogo.
   */
  certificationTypesCodebook: EnumSifrant = EnumSifrant.fromObject({});

  @Input()
  readOnly = false;

  @Input()
  disableEdit = false;

  @Input()
  disableDelete = false;

  @Input()
  viewOnly = false;

  @Input()
  formTitle = null;

  faStamp = faStamp;

  static createEmptyObject(): ApiCertification {
    const market = ApiCertification.formMetadata();
    return defaultEmptyObject(market) as ApiCertification;
  }

  static emptyObjectFormFactory(): () => UntypedFormControl {
    return () => {
      return new UntypedFormControl(CertificationAndStandardItemComponent.createEmptyObject(), ApiCertificationValidationScheme.validators);
    };
  }

  ngOnInit() {
    if (this.viewOnly) {
      this.form.get('type').disable();
      this.form.get('validity').disable();
    }
  }

  public generateForm(value: any): UntypedFormGroup {
    return generateFormFromMetadata(ApiCertification.formMetadata(), value, ApiCertificationValidationScheme);
  }

  onDownload() {
    const apiDoc = this.form.get('certificate').value as ApiDocument;
    if (apiDoc && apiDoc.storageKey) {
      const sub = this.commonController.getDocument(apiDoc.storageKey).subscribe(res => {
        this.fileSaverService.save(res, apiDoc.name);
        sub.unsubscribe();
      });
    }
  }

}
