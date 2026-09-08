import { Validators } from '@angular/forms';
import { SimpleValidationScheme } from 'src/interfaces/Validation';
import { StockOrderType } from 'src/shared/types';
import { ApiStockOrder } from '../../../../../api/model/apiStockOrder';

export function ApiStockOrderValidationScheme(orderType: StockOrderType) {
  return {
    validators: [],
    fields: {
      semiProduct: {
        validators: orderType === 'PURCHASE_ORDER' ? [Validators.required] : []
      },
      producerUserCustomer: {
        validators: orderType === 'PURCHASE_ORDER'
          ? [Validators.required]
          : []
      },
      representativeOfProducerUserCustomer: {
        validators: []
      },
      // Control plano en vez de FormArray: el origen se fija de una vez con la lista
      // completa de parcelas elegidas, no elemento por elemento.
      plots: {
        validators: [],
        forceFormControl: true
      },
      totalQuantity: {
        validators: []
      },
      totalGrossQuantity: {
        validators: orderType !== 'PROCESSING_ORDER'
          ? [Validators.required]
          : []
      },
      productionDate: {
        validators: [Validators.required]
      },
      pricePerUnit: {
        validators: orderType === 'PURCHASE_ORDER'
          ? [Validators.required]
          : []
      },
      currency: {
        validators: orderType === 'PURCHASE_ORDER'
          ? [Validators.required]
          : []
      },
      preferredWayOfPayment: {
        validators: [Validators.required]
      },
      womenShare: {
        validators: orderType === 'PURCHASE_ORDER' ? [Validators.required] : []
      },
      creatorId: {
        validators: orderType === 'PURCHASE_ORDER' ? [Validators.required] : []
      }
    }
  } as SimpleValidationScheme<ApiStockOrder>;
}
