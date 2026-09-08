import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from 'src/environments/environment';

export interface ApiConversionFactor {
  id?: number;
  inputSemiProductId?: number;
  inputSemiProductName?: string;
  outputSemiProductId?: number;
  outputSemiProductName?: string;
  factor?: number;
  companyId?: number;
  notes?: string;
  enabled?: boolean;
}

export interface ApiConversionEstimate {
  inputQuantity?: number;
  factor?: number;
  expectedOutputQuantity?: number;
  actualOutputQuantity?: number;
  actualYield?: number;
  performance?: number;
  companySpecific?: boolean;
}

/**
 * Factores de conversión entre productos intermedios.
 *
 * <p>Cuánto sale de lo que entra es una cifra de la institución, así que se administra como
 * catálogo. Este servicio es lo que permite hacerlo desde la interfaz y no por API.</p>
 */
@Injectable({ providedIn: 'root' })
export class ConversionFactorService {

  private readonly basePath = environment.basePath ?? '';

  constructor(private http: HttpClient) {
  }

  getFactors(companyId?: number): Observable<Array<ApiConversionFactor>> {

    let params = new HttpParams();
    if (companyId) {
      params = params.set('companyId', String(companyId));
    }

    return this.http
      .get<{ data?: Array<ApiConversionFactor> }>(`${this.basePath}/api/chain/conversion/factors`, { params })
      .pipe(map(r => r?.data ?? []), catchError(() => of([])));
  }

  save(factor: ApiConversionFactor): Observable<any> {
    return this.http.put(`${this.basePath}/api/chain/conversion/factors`, factor);
  }

  delete(id: number): Observable<any> {
    return this.http.delete(`${this.basePath}/api/chain/conversion/factors/${id}`);
  }
}
