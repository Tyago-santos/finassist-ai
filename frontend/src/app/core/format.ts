const brl = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' });

export function formatBRL(value: number | null | undefined): string {
  return brl.format(Number(value ?? 0));
}

export function formatCompact(value: number): string {
  if (Math.abs(value) >= 1000) {
    return 'R$ ' + (value / 1000).toLocaleString('pt-BR', { maximumFractionDigits: 1 }) + 'k';
  }
  return formatBRL(value);
}

export function formatDate(value: string | null | undefined): string {
  if (!value) return '—';
  const [year, month, day] = value.substring(0, 10).split('-');
  return `${day}/${month}/${year}`;
}

export function formatMonth(value: string | null | undefined): string {
  if (!value) return '';
  const date = new Date(value.substring(0, 10) + 'T12:00:00');
  return date.toLocaleDateString('pt-BR', { month: 'long', year: 'numeric' });
}

export function formatShortMonth(value: string): string {
  const date = new Date(value.substring(0, 10) + 'T12:00:00');
  return date.toLocaleDateString('pt-BR', { month: 'short' }).replace('.', '');
}

export function percent(value: number | null | undefined, digits = 1): string {
  return Number(value ?? 0).toLocaleString('pt-BR', {
    minimumFractionDigits: digits,
    maximumFractionDigits: digits
  }) + '%';
}

export function initials(name: string): string {
  return name.split(' ').filter(Boolean).slice(0, 2).map(p => p[0]).join('').toUpperCase();
}

export function todayISO(): string {
  return new Date().toISOString().substring(0, 10);
}

export function firstDayOfMonthISO(): string {
  const now = new Date();
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-01`;
}

export function greeting(): string {
  const hour = new Date().getHours();
  if (hour < 12) return 'Bom dia';
  if (hour < 18) return 'Boa tarde';
  return 'Boa noite';
}
