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

  /** Todos, incluidos los retirados: es lo que necesita la pantalla de administración. */
  getAllCertificationTypes(): Observable<Array<ApiCertificationType>> {
    return this.http
      .get<{ data?: Array<ApiCertificationType> }>(`${this.basePath}/api/chain/certification-type/list`)
      .pipe(map(response => response?.data ?? []), catchError(() => of([])));
  }

  save(tipo: ApiCertificationType): Observable<any> {
    // Se olvida lo memorizado: el desplegable debe reflejar el cambio de inmediato.
    this.activos$ = null;
    return this.http.put(`${this.basePath}/api/chain/certification-type`, tipo);
  }

  delete(id: number): Observable<any> {
    this.activos$ = null;
    return this.http.delete(`${this.basePath}/api/chain/certification-type/${id}`);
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
