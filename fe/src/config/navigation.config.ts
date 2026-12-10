import { ROUTES } from './routes.config';

export type NavIconKey =
  | 'overview'
  | 'inputs'
  | 'plans'
  | 'assignments'
  | 'compare'
  | 'whatIf';

export interface NavItemConfig {
  id: NavIconKey;
  path: string;
  labelKey: NavIconKey;
  icon: NavIconKey;
}

export const NAVIGATION_ITEMS: readonly NavItemConfig[] = [
  { id: 'overview', path: ROUTES.overview, labelKey: 'overview', icon: 'overview' },
  { id: 'inputs', path: ROUTES.inputs, labelKey: 'inputs', icon: 'inputs' },
  { id: 'plans', path: ROUTES.plans, labelKey: 'plans', icon: 'plans' },
  { id: 'assignments', path: ROUTES.assignments, labelKey: 'assignments', icon: 'assignments' },
  { id: 'compare', path: ROUTES.compare, labelKey: 'compare', icon: 'compare' },
  { id: 'whatIf', path: ROUTES.whatIf, labelKey: 'whatIf', icon: 'whatIf' },
] as const;
