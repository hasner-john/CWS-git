import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';

export interface UiScreenSummary { id: string; label: string; metadataUrl: string; }
export interface UiField { name: string; label: string; type: string; readOnly: boolean; required: boolean; }
export interface UiColumn { field: string; label: string; }
export interface UiScreen extends UiScreenSummary {
  schemaVersion: number;
  heading: string;
  dataUrl: string;
  fields: UiField[];
  columns: UiColumn[];
  formFields: UiField[];
  lineFields: UiField[];
  createUrl: string;
  validateAction: string;
}
export interface UiPage { items: Array<Record<string, unknown>>; page: number; size: number; total: number; }

@Injectable({ providedIn: 'root' })
export class UiApiService {
  private readonly http = inject(HttpClient);
  private readonly base = '/arbiochem/api/v1/ui';

  screens(): Observable<UiScreenSummary[]> {
    return this.http.get<UiScreenSummary[]>(`${this.base}/screens`, { withCredentials: true });
  }

  metadata(id: string): Observable<UiScreen> {
    return this.http.get<UiScreen>(`${this.base}/screens/${encodeURIComponent(id)}`, { withCredentials: true });
  }

  records(id: string, page: number, size: number, query: string, dateFrom: string, dateTo: string): Observable<UiPage> {
    let params = new HttpParams().set('page', page).set('size', size);
    if (query.trim()) params = params.set('q', query.trim());
    if (dateFrom) params = params.set('dateFrom', dateFrom);
    if (dateTo) params = params.set('dateTo', dateTo);
    return this.http.get<UiPage>(`${this.base}/screens/${encodeURIComponent(id)}/records`, {
      params,
      withCredentials: true,
    });
  }

  create(id: string, data: Record<string, string>, lines: Array<Record<string, string>>): Observable<{ id: string; message: string }> {
    return this.http.post<{ id: string; message: string }>(`${this.base}/screens/${encodeURIComponent(id)}/records`,
      { data, lines }, { withCredentials: true, headers: { 'X-APJ-Client': 'angular-ui-v1' } });
  }

  action(id: string, recordId: string, action: string): Observable<{ id: string; message: string }> {
    return this.http.post<{ id: string; message: string }>(
      `${this.base}/screens/${encodeURIComponent(id)}/records/${encodeURIComponent(recordId)}/actions/${encodeURIComponent(action)}`,
      {}, { withCredentials: true, headers: { 'X-APJ-Client': 'angular-ui-v1' } });
  }
}
