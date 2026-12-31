import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import {
  ChangeDetectorRef,
  Component,
  DestroyRef,
  ElementRef,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { switchMap } from 'rxjs';
import { Session } from '../session';
import { Appearance } from '../theme';

interface Line {
  row: number;
  fields: string[];
  error: string | null;
  duplicate: boolean;
}
interface Preview {
  fingerprint: string;
  rows: Line[];
}
const errors: Record<string, string> = {
  COLUMNS: 'Se necesitan 8 columnas.',
  DATE: 'Usa una fecha válida en formato AAAA-MM-DD.',
  FUTURE_DATE: 'La fecha es futura.',
  KIND: 'Usa ingreso, gasto o transferencia.',
  CLASSIFICATION:
    'Indica solo destino para transferencias o solo categoría para ingresos y gastos.',
  INVALID_AMOUNT: 'Usa un importe positivo con hasta dos decimales y sin miles.',
  INVALID_ACCOUNT:
    'Revisa las cuentas. Deben estar activas, ser compatibles y tener un nombre único o un identificador.',
  CATEGORY: 'Revisa el nombre y el tipo de la categoría activa.',
  INVALID_DETAILS:
    'Revisa la descripción obligatoria (hasta 150 caracteres) y las notas (hasta 1000).',
  BALANCE_LIMIT: 'El saldo superaría el límite admitido.',
  OVERPAYMENT: 'El pago superaría la deuda de la tarjeta.',
};

@Component({ imports: [RouterLink], templateUrl: './exchange.html', styleUrl: './exchange.css' })
export class Exchange {
  readonly privacy = inject(Appearance).privacy;
  private readonly http = inject(HttpClient);
  private readonly session = inject(Session);
  private readonly router = inject(Router);
  private readonly destroy = inject(DestroyRef);
  private readonly view = inject(ChangeDetectorRef);
  private readonly dialog = viewChild.required<ElementRef<HTMLDialogElement>>('dialog');
  private readonly picker = viewChild.required<ElementRef<HTMLInputElement>>('picker');
  private readonly status = viewChild.required<ElementRef<HTMLElement>>('status');
  private readonly url = '/api/v1/exchange';
  private csv = '';
  private key = '';
  readonly preview = signal<Preview | null>(null);
  readonly busy = signal(false);
  readonly message = signal('');
  readonly error = signal('');
  readonly selected = new Set<number>();
  readonly columns = [
    'Fecha',
    'Tipo',
    'Cuenta',
    'Categoría',
    'Destino',
    'Importe en COP',
    'Descripción',
    'Notas',
  ];
  readonly errors = errors;
  exporting = false;

  async read(file?: File) {
    if (!file || this.busy()) return;
    this.clear();
    if (file.size > 32768 || !file.size) {
      this.picker().nativeElement.value = '';
      this.error.set('Elige un CSV con contenido de hasta 32 KiB.');
      return;
    }
    this.busy.set(true);
    try {
      this.csv = new TextDecoder('utf-8', { fatal: true }).decode(await file.arrayBuffer());
    } catch {
      this.busy.set(false);
      this.picker().nativeElement.value = '';
      this.error.set('No se pudo leer el archivo. Guárdalo con codificación UTF-8.');
      return;
    }
    if (this.destroy.destroyed) return;
    this.review();
  }
  private review(stale = false) {
    this.selected.clear();
    this.key = '';
    this.busy.set(true);
    this.error.set('');
    this.write<Preview>('preview', { csv: this.csv }, crypto.randomUUID()).subscribe({
      next: (result) => {
        this.preview.set(result);
        this.busy.set(false);
        const invalid = result.rows.filter((r) => r.error).length;
        const duplicates = result.rows.filter((r) => r.duplicate).length;
        this.notice(
          (stale
            ? 'Los datos cambiaron. Revisa la nueva vista previa y vuelve a seleccionar. '
            : '') +
            'Filas revisadas: ' +
            result.rows.length +
            '. Con errores: ' +
            invalid +
            '. Posibles duplicados: ' +
            duplicates +
            '.',
        );
      },
      error: (e: HttpErrorResponse) => {
        this.clear();
        this.picker().nativeElement.value = '';
        this.fail(
          e,
          'No se pudo revisar el archivo. Usa la cabecera de la plantilla, comillas válidas y entre 1 y 100 filas.',
        );
      },
    });
  }
  private write<T>(action: string, body: object, key: string) {
    return this.http.get<{ token: string }>('/api/v1/auth/csrf').pipe(
      switchMap(({ token }) =>
        this.http.post<T>(this.url + '/' + action, body, {
          headers: { 'X-CSRF-TOKEN': token, 'Idempotency-Key': key },
        }),
      ),
      takeUntilDestroyed(this.destroy),
    );
  }
  toggle(line: Line) {
    if (line.error || this.busy()) return;
    if (this.selected.has(line.row)) this.selected.delete(line.row);
    else this.selected.add(line.row);
    this.key = '';
    this.error.set('');
  }
  private clear() {
    this.preview.set(null);
    this.csv = '';
    this.key = '';
    this.selected.clear();
    this.error.set('');
    this.message.set('');
  }
  cancel() {
    this.clear();
    this.picker().nativeElement.value = '';
    this.notice('Vista previa cancelada. No se enviaron filas para importar.');
    this.picker().nativeElement.focus();
  }
  open(exporting: boolean) {
    this.exporting = exporting;
    this.error.set('');
    this.view.detectChanges();
    this.dialog().nativeElement.showModal();
  }
  duplicates() {
    return (
      this.preview()?.rows.filter((row) => row.duplicate && this.selected.has(row.row)).length ?? 0
    );
  }
  confirm() {
    const result = this.preview();
    if (!result || this.busy() || !this.selected.size) return;
    this.key ||= crypto.randomUUID();
    this.busy.set(true);
    this.error.set('');
    this.write<{ imported: number }>(
      'import',
      { csv: this.csv, fingerprint: result.fingerprint, selected: [...this.selected] },
      this.key,
    ).subscribe({
      next: (response) => {
        this.busy.set(false);
        this.dialog().nativeElement.close();
        this.clear();
        this.picker().nativeElement.value = '';
        this.notice('Movimientos importados: ' + response.imported + '.');
      },
      error: (e: HttpErrorResponse) => {
        if (e.status === 409) {
          this.dialog().nativeElement.close();
          this.review(true);
          return;
        }
        this.fail(
          e,
          e.error?.code === 'OVERPAYMENT'
            ? 'Los pagos juntos superan la deuda. Cancela y ajusta la selección.'
            : 'No se importó el lote. Revisa las cuentas, los saldos y las filas seleccionadas.',
        );
      },
    });
  }
  download(action: 'template' | 'export') {
    if (this.busy()) return;
    this.busy.set(true);
    this.error.set('');
    this.http
      .get(this.url + '/' + action, { responseType: 'blob' })
      .pipe(takeUntilDestroyed(this.destroy))
      .subscribe({
        next: (blob) => {
          const anchor = document.createElement('a');
          anchor.href = URL.createObjectURL(blob);
          anchor.download = action === 'template' ? 'plantilla.csv' : 'movimientos.csv';
          anchor.click();
          setTimeout(() => URL.revokeObjectURL(anchor.href), 1000);
          this.busy.set(false);
          this.dialog().nativeElement.close();
          this.notice('Descarga solicitada.');
        },
        error: (e: HttpErrorResponse) => this.fail(e, 'No pudimos descargar el archivo.'),
      });
  }
  private notice(text: string) {
    this.message.set(text);
    this.view.detectChanges();
    this.status().nativeElement.focus();
  }
  private fail(e: HttpErrorResponse, text: string) {
    this.busy.set(false);
    if (e.status === 401) {
      this.session.profile.set(null);
      void this.router.navigateByUrl('/acceso', { replaceUrl: true });
      return;
    }
    this.error.set(
      !e.status || e.status >= 500
        ? 'No pudimos verificar el resultado. Reintenta sin cambiar la selección.'
        : text,
    );
  }
}
