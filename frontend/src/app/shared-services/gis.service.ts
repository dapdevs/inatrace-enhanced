import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, map } from 'rxjs/operators';
import { environment } from 'src/environments/environment';
import { ApiPlot } from '../../api/model/apiPlot';

export interface ApiGisStatus {
  enabled?: boolean;
  source?: string;
}

/**
 * Consulta el sistema geoespacial de la institución, cuando hay uno conectado.
 *
 * <p>Escrito a mano en vez de regenerar todo el cliente de la API, por la misma razón que
 * el servicio del catálogo de capas: añadir dos rutas no debería tocar todos los archivos
 * generados.</p>
 */
@Injectable({ providedIn: 'root' })
export class GisService {

  private readonly basePath = environment.basePath ?? '';

  constructor(private http: HttpClient) {
  }

  /**
   * Si no hay integración activa, la interfaz no debe ofrecer importar del GIS: más vale
   * no mostrar el botón que mostrar uno que siempre falla.
   */
  getStatus(): Observable<ApiGisStatus> {
    return this.http
      .get<{ data?: ApiGisStatus }>(`${this.basePath}/api/chain/gis/status`)
      .pipe(
        map(response => response?.data ?? { enabled: false, source: 'none' }),
        catchError(() => of({ enabled: false, source: 'none' }))
      );
  }

  /**
   * Parcelas del productor en el sistema externo, ya con la forma de una parcela de
   * INATrace. Son candidatas: no se guarda nada hasta que la persona lo decida.
   */
  findPlotsByProducer(producerCode: string, companyId: number): Observable<Array<ApiPlot>> {
    // El backend exige la empresa desde la que se importa: solo deja consultar productores propios
    // o códigos que todavía no son de ningún productor registrado.
    const params = new HttpParams().set('producerCode', producerCode).set('companyId', String(companyId));
    return this.http
      .get<{ data?: Array<ApiPlot> }>(`${this.basePath}/api/chain/gis/plots`, { params })
      .pipe(map(response => response?.data ?? []));
  }
}
