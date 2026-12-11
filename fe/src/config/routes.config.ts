export const ROUTES = {
  root: '/',
  overview: '/overview',
  inputs: '/inputs',
  plans: '/plans',
  assignments: '/assignments',
  planAssignments: '/plans/:planId/assignments',
  compare: '/compare',
  whatIf: '/what-if',
} as const;

export function buildPlanAssignmentsPath(planId: number): string {
  return `/plans/${planId}/assignments`;
}
