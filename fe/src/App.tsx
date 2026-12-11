import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { ROUTES } from './config/routes.config';
import { MainLayout } from './layouts/MainLayout';
import { PeriodProvider } from './layouts/PeriodContext';
import { AssignmentsPage } from './pages/AssignmentsPage';
import { ComparePage } from './pages/ComparePage';
import { InputsPage } from './pages/InputsPage';
import { OverviewPage } from './pages/OverviewPage';
import { PlansPage } from './pages/PlansPage';
import { WhatIfPage } from './pages/WhatIfPage';

export function App() {
  return (
    <PeriodProvider>
      <BrowserRouter>
        <Routes>
          <Route element={<MainLayout />}>
            <Route path={ROUTES.root} element={<Navigate to={ROUTES.overview} replace />} />
            <Route path={ROUTES.overview} element={<OverviewPage />} />
            <Route path={ROUTES.inputs} element={<InputsPage />} />
            <Route path={ROUTES.plans} element={<PlansPage />} />
            <Route path={ROUTES.assignments} element={<AssignmentsPage />} />
            <Route path={ROUTES.planAssignments} element={<AssignmentsPage />} />
            <Route path={ROUTES.compare} element={<ComparePage />} />
            <Route path={ROUTES.whatIf} element={<WhatIfPage />} />
            <Route path="*" element={<Navigate to={ROUTES.overview} replace />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </PeriodProvider>
  );
}

export default App;
