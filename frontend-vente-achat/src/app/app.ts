import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { UiApiService, UiField, UiPage, UiScreen, UiScreenSummary } from './ui-api.service';

@Component({
  selector: 'app-root',
  imports: [],
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App implements OnInit {
  private readonly api = inject(UiApiService);
  private readonly changeDetector = inject(ChangeDetectorRef);
  screens: UiScreenSummary[] = [];
  screen: UiScreen | null = null;
  page: UiPage | null = null;
  selected: Record<string, unknown> | null = null;
  showCreate = false;
  formData: Record<string, string> = {};
  lines: Array<Record<string, string>> = [];
  success = '';
  error = '';
  loading = true;
  sessionActive = false;
  filter = '';
  dateFrom = '';
  dateTo = '';
  sortField = 'daty';
  sortDirection: 'asc' | 'desc' = 'desc';
  pageIndex = 0;
  readonly pageSize = 25;
  get pageCount(): number { return Math.max(1, Math.ceil((this.page?.total ?? 0) / this.pageSize)); }
  get visibleRows(): Array<Record<string, unknown>> {
    const rows = [...(this.page?.items ?? [])];
    return rows.sort((a, b) => {
      const left = a[this.sortField];
      const right = b[this.sortField];
      const comparison = typeof left === 'number' && typeof right === 'number'
        ? left - right
        : String(left ?? '').localeCompare(String(right ?? ''), 'fr', { numeric: true, sensitivity: 'base' });
      return this.sortDirection === 'asc' ? comparison : -comparison;
    });
  }

  ngOnInit(): void {
    this.api.screens().subscribe({
      next: (items) => {
        this.sessionActive = true;
        this.screens = items;
        if (items.length) this.open(items[0]);
        else { this.loading = false; this.error = 'Aucun écran Vente/Achat n’est exposé par le serveur.'; }
        this.changeDetector.markForCheck();
      },
      error: (error) => { this.loading = false; this.showError(error); },
    });
  }

  open(item: UiScreenSummary): void {
    this.error = '';
    this.selected = null;
    this.showCreate = false;
    this.success = '';
    this.pageIndex = 0;
    this.loading = true;
    this.api.metadata(item.id).subscribe({
      next: (screen) => { this.screen = screen; this.loadPage(); this.changeDetector.markForCheck(); },
      error: (error) => { this.loading = false; this.showError(error); },
    });
  }

  loadPage(): void {
    if (!this.screen) return;
    this.loading = true;
    this.api.records(this.screen.id, this.pageIndex, this.pageSize, this.filter, this.dateFrom, this.dateTo).subscribe({
      next: (page) => { this.page = page; this.loading = false; this.error = ''; this.changeDetector.markForCheck(); },
      error: (error) => { this.loading = false; this.showError(error); },
    });
  }

  search(): void { this.pageIndex = 0; this.loadPage(); }
  sortBy(field: string): void {
    if (this.sortField === field) this.sortDirection = this.sortDirection === 'asc' ? 'desc' : 'asc';
    else { this.sortField = field; this.sortDirection = 'asc'; }
  }
  sortMark(field: string): string { return this.sortField === field ? (this.sortDirection === 'asc' ? ' ↑' : ' ↓') : ' ↕'; }
  clearFilters(): void { this.filter = ''; this.dateFrom = ''; this.dateTo = ''; this.search(); }
  changePage(delta: number): void {
    if (!this.page) return;
    const last = Math.max(0, Math.ceil(this.page.total / this.pageSize) - 1);
    this.pageIndex = Math.min(last, Math.max(0, this.pageIndex + delta));
    this.loadPage();
  }
  select(row: Record<string, unknown>): void { this.selected = row; }
  beginCreate(): void {
    const today = new Date();
    const localDate = new Date(today.getTime() - today.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
    this.formData = { daty: localDate, estPrevu: '0', modelivraison: '2' };
    this.lines = [this.newLine()];
    this.showCreate = true;
    this.selected = null;
    this.success = '';
  }
  newLine(): Record<string, string> { return { qte: '1', quantite: '1', pu: '0', tva: '0', remise: '0', ristourne: '0' }; }
  setFormValue(name: string, value: string): void { this.formData[name] = value; }
  setLineValue(index: number, name: string, value: string): void { this.lines[index][name] = value; }
  addLine(): void { this.lines = [...this.lines, this.newLine()]; }
  removeLine(index: number): void { if (this.lines.length > 1) this.lines = this.lines.filter((_, i) => i !== index); }
  submitCreate(): void {
    if (!this.screen) return;
    this.loading = true;
    this.api.create(this.screen.id, this.formData, this.lines).subscribe({
      next: (result) => { this.loading = false; this.showCreate = false; this.success = `${result.message} Référence : ${result.id}`; this.filter = result.id; this.pageIndex = 0; this.loadPage(); this.changeDetector.markForCheck(); },
      error: (error) => { this.loading = false; this.showError(error); },
    });
  }
  validateSelected(): void {
    if (!this.screen || !this.selected || !confirm('Valider ce document selon les règles et droits de l’ERP ?')) return;
    this.loading = true;
    this.api.action(this.screen.id, String(this.selected['id']), this.screen.validateAction).subscribe({
      next: (result) => { this.loading = false; this.success = result.message; this.selected = null; this.loadPage(); this.changeDetector.markForCheck(); },
      error: (error) => { this.loading = false; this.showError(error); },
    });
  }
  value(row: Record<string, unknown>, field: UiField): unknown { return row[field.name]; }
  display(value: unknown): string {
    if (value === null || value === undefined || value === '') return '—';
    if (typeof value === 'number') return new Intl.NumberFormat('fr-FR').format(value);
    return String(value);
  }
  private showError(error: { status?: number; error?: { message?: string } }): void {
    if (error.status === 401) this.sessionActive = false;
    this.error = error.status === 401
      ? 'Session ERP absente. Connectez-vous d’abord à l’application, puis rechargez cette page.'
      : error.error?.message ?? 'Le service de données est indisponible. Vérifiez que WildFly est démarré et connecté à Oracle.';
    this.changeDetector.markForCheck();
  }
}
