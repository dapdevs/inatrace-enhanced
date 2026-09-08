import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map, shareReplay } from 'rxjs/operators';
import { environment } from 'src/environments/environment';

export interface ApiCertificationType {
  id?: number;
  code?: string;
  label?: string;
  description?: string;
  logoUrl?: string;
  enabled?: boolean;
  sortOrder?: number;
}

/**
 * Catálogo de sellos y certificaciones.
 *
 * <p>Sustituye a la lista fija de cuatro valores que vivía escrita en el componente. La
 * respuesta se comparte entre suscriptores porque el catálogo cambia poco y varias fichas
 * pueden pedirlo a la vez.</p>
 */
@Injectable({ providedIn: 'root' })
export class CertificationTypeService {

  private readonly basePath = environment.basePath ?? '';

  private activos$: Observable<Array<ApiCertificationType>>;

  constructor(private http: HttpClient) {
  }

  getActiveCertificationTypes(): Observable<Array<ApiCertificationType>> {

    if (!this.activos$) {
      this.activos$ = this.http
        .get<{ data?: Array<ApiCertificationType> }>(`${this.basePath}/api/chain/certification-type/active`)
        .pipe(
          map(response => response?.data ?? []),
          catchError(() => of([])),
          shareReplay(1)
        );
    }

    return this.activos$;
  }

  /**
   * El catálogo con la forma que espera el desplegable: código como clave y nombre visible
   * como valor.
   */
  getAsChoices(): Observable<{ [code: string]: string }> {
    return this.getActiveCertificationTypes().pipe(
      map(tipos => {
        const choices: { [code: string]: string } = {};
        tipos.forEach(t => {
          if (t.code) {
            choices[t.code] = t.label || t.code;
          }
        });
        return choices;
      })
    );
  }
}
