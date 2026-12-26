import type { IconName } from './icon';

export interface Section {
  path: string;
  title: string;
  icon: IconName;
  intro: string;
  example: string;
}

export const sections: Section[] = [
  { path: 'inicio', title: 'Inicio', icon: 'home', intro: '', example: '' },
  {
    path: 'movimientos',
    title: 'Movimientos',
    icon: 'moves',
    intro: 'Distingue los ingresos, los gastos y las transferencias.',
    example:
      'Si pasas dinero de tu cuenta de ahorros a tu billetera, cambia el saldo de ambas cuentas. Tu patrimonio se mantiene igual.',
  },
  {
    path: 'cuentas',
    title: 'Cuentas',
    icon: 'wallet',
    intro: 'Identifica dónde guardas tu dinero y cuánto debes.',
    example:
      'El efectivo y el saldo de una cuenta de ahorros son activos. La deuda de una tarjeta de crédito se resta al calcular tu patrimonio.',
  },
  {
    path: 'clasificaciones',
    title: 'Categorías y etiquetas',
    icon: 'tag',
    intro: 'Organiza tus ingresos y gastos.',
    example: '',
  },
  {
    path: 'presupuestos',
    title: 'Presupuestos',
    icon: 'pie',
    intro: 'Define cuánto quieres gastar en cada categoría.',
    example:
      'Si reservas 200.000 COP para transporte y gastas 80.000 COP, quedan 120.000 COP de tu presupuesto para el mes.',
  },
  {
    path: 'metas',
    title: 'Metas',
    icon: 'goal',
    intro: 'Convierte un objetivo de ahorro en aportes pequeños.',
    example:
      'Para ahorrar 600.000 COP en seis meses desde cero, necesitarías apartar 100.000 COP al mes. El dinero reservado sigue siendo parte de tu patrimonio.',
  },
  {
    path: 'recurrentes',
    title: 'Recurrentes',
    icon: 'repeat',
    intro: 'Reconoce los movimientos que se repiten con frecuencia.',
    example:
      'Una suscripción mensual es un gasto recurrente. El recordatorio de pago y la confirmación del gasto son eventos distintos.',
  },
  {
    path: 'informes',
    title: 'Informes',
    icon: 'chart',
    intro: 'Comprende cómo cambia tu dinero con el tiempo.',
    example:
      'Para conocer el balance mensual, resta los gastos de los ingresos del mes. Excluye las transferencias entre tus cuentas.',
  },
  {
    path: 'configuracion',
    title: 'Configuración',
    icon: 'settings',
    intro: 'Elige cómo prefieres ver la aplicación.',
    example: '',
  },
];
export const steps = [sections[2], sections[1], sections[4]];
