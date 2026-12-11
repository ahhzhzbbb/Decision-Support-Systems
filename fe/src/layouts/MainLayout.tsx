import { useState, type FormEvent } from 'react';
import { NavLink, Outlet } from 'react-router-dom';
import {
  Building2,
  ClipboardCheck,
  Database,
  GitCompare,
  LayoutDashboard,
  Menu,
  Plus,
  SlidersHorizontal,
  Sparkles,
  X,
} from 'lucide-react';
import { AlertBanner } from '../components/AlertBanner';
import { Button } from '../components/Button';
import { TextInput } from '../components/FormField';
import { Modal } from '../components/Modal';
import { APP_CONFIG } from '../config/app.config';
import { NAVIGATION_ITEMS, type NavIconKey } from '../config/navigation.config';
import {
  BUTTON_LABELS,
  FORM_LABELS,
  MODAL_TITLES,
  NAV_LABELS,
} from '../constants/labels';
import { MESSAGES } from '../constants/messages';
import { extractErrorMessage } from '../services/httpClient';
import { periodService } from '../services/period.service';
import type { PeriodDto } from '../types/period.types';
import { usePeriod } from './PeriodContext';

const ICON_MAP: Record<NavIconKey, typeof LayoutDashboard> = {
  overview: LayoutDashboard,
  inputs: Database,
  plans: SlidersHorizontal,
  assignments: ClipboardCheck,
  compare: GitCompare,
  whatIf: Sparkles,
};

const INITIAL_PERIOD_FORM: PeriodDto = {
  academicYear: '2026-2027',
  semester: 1,
  registrationStart: '2026-08-01',
  registrationEnd: '2026-08-25',
  stayStart: '2026-09-01',
  stayEnd: '2027-06-30',
};

export function MainLayout() {
  const {
    periods,
    selectedPeriodId,
    setSelectedPeriodId,
    loadingPeriods,
    refreshPeriods,
    bumpDataVersion,
  } = usePeriod();

  const [collapsed, setCollapsed] = useState(false);
  const [mobileOpen, setMobileOpen] = useState(false);
  const [periodModalOpen, setPeriodModalOpen] = useState(false);
  const [periodForm, setPeriodForm] = useState<PeriodDto>(INITIAL_PERIOD_FORM);
  const [savingPeriod, setSavingPeriod] = useState(false);
  const [periodFormError, setPeriodFormError] = useState<string | null>(null);

  const handleToggleSidebar = () => {
    if (window.innerWidth < 768) {
      setMobileOpen((prev) => !prev);
    } else {
      setCollapsed((prev) => !prev);
    }
  };

  const handleCreatePeriod = async (event: FormEvent) => {
    event.preventDefault();
    setPeriodFormError(null);
    if (
      periodForm.registrationStart > periodForm.registrationEnd ||
      periodForm.registrationEnd >= periodForm.stayStart ||
      periodForm.stayStart >= periodForm.stayEnd
    ) {
      setPeriodFormError(MESSAGES.periodDateInvalid);
      return;
    }

    setSavingPeriod(true);
    try {
      const created = await periodService.createPeriod(periodForm);
      await refreshPeriods(created.periodId);
      bumpDataVersion();
      setPeriodModalOpen(false);
      setPeriodForm(INITIAL_PERIOD_FORM);
    } catch (error) {
      setPeriodFormError(extractErrorMessage(error).message);
    } finally {
      setSavingPeriod(false);
    }
  };

  const renderNavItems = (isIconOnly: boolean) => (
    <nav className="flex flex-col gap-1 px-2 py-3">
      {NAVIGATION_ITEMS.map((item) => {
        const Icon = ICON_MAP[item.icon];
        const label = NAV_LABELS[item.labelKey];
        return (
          <NavLink
            key={item.id}
            to={item.path}
            title={isIconOnly ? label : undefined}
            onClick={() => setMobileOpen(false)}
            className={({ isActive }) =>
              `flex items-center gap-3 rounded-full px-3.5 py-2.5 text-sm transition-colors ${
                isIconOnly ? 'justify-center px-0' : ''
              } ${
                isActive
                  ? 'bg-[#E8F0FE] font-medium text-[#1A73E8]'
                  : 'text-[#202124] hover:bg-[#F1F3F4]'
              }`
            }
          >
            <Icon className="h-5 w-5 shrink-0" />
            {!isIconOnly && <span className="truncate">{label}</span>}
          </NavLink>
        );
      })}
    </nav>
  );

  return (
    <div className="flex min-h-screen flex-col bg-[#F8FAFD] text-[#202124]">
      <header className="sticky top-0 z-30 flex h-16 shrink-0 items-center justify-between gap-4 border-b border-[#DADCE0] bg-[#F8FAFD] px-4">
        <div className="flex items-center gap-3 min-w-0">
          <button
            type="button"
            onClick={handleToggleSidebar}
            aria-label={BUTTON_LABELS.toggleSidebar}
            className="inline-flex h-10 w-10 items-center justify-center rounded-full text-[#5F6368] hover:bg-[#F1F3F4] hover:text-[#202124] cursor-pointer"
          >
            <Menu className="h-5 w-5" />
          </button>
          <div className="flex items-center gap-2.5 min-w-0">
            <span className="inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-[#E8F0FE] text-[#1A73E8]">
              <Building2 className="h-5 w-5" />
            </span>
            <span className="truncate text-base font-semibold tracking-tight text-[#202124]">
              {APP_CONFIG.appName}
            </span>
          </div>
        </div>

        <div className="flex items-center gap-2">
          <select
            aria-label={FORM_LABELS.periodSelector}
            value={selectedPeriodId ?? ''}
            disabled={loadingPeriods || periods.length === 0}
            onChange={(e) => {
              const val = e.target.value ? Number(e.target.value) : null;
              setSelectedPeriodId(val);
            }}
            className="h-9 max-w-[220px] rounded-md border border-[#DADCE0] bg-white px-3 text-sm text-[#202124] focus:border-[#1A73E8] focus:outline-none disabled:bg-[#F1F3F4] disabled:text-[#5F6368]"
          >
            {periods.length === 0 ? (
              <option value="">{MESSAGES.noPeriodSelected}</option>
            ) : (
              periods.map((period) => (
                <option key={period.periodId} value={period.periodId}>
                  {`${period.academicYear} · HK${period.semester} (#${period.periodId})`}
                </option>
              ))
            )}
          </select>
          <Button
            variant="secondary"
            size="md"
            onClick={() => {
              setPeriodFormError(null);
              setPeriodModalOpen(true);
            }}
          >
            <Plus className="h-4 w-4" />
            <span className="hidden sm:inline">{BUTTON_LABELS.createPeriod}</span>
          </Button>
        </div>
      </header>

      <div className="flex flex-1 min-h-0">
        <aside
          className={`hidden md:block shrink-0 border-r border-[#DADCE0] bg-[#F8FAFD] transition-all ${
            collapsed ? 'w-16' : 'w-60'
          }`}
        >
          {renderNavItems(collapsed)}
        </aside>

        {mobileOpen && (
          <div
            className="fixed inset-0 z-40 flex md:hidden"
            onClick={() => setMobileOpen(false)}
          >
            <div className="fixed inset-0 bg-black/30" />
            <aside
              className="relative z-10 flex w-60 flex-col border-r border-[#DADCE0] bg-[#F8FAFD]"
              onClick={(e) => e.stopPropagation()}
            >
              <div className="flex h-16 items-center justify-between border-b border-[#DADCE0] px-4">
                <span className="text-base font-medium text-[#202124]">{APP_CONFIG.appShortName}</span>
                <button
                  type="button"
                  onClick={() => setMobileOpen(false)}
                  aria-label={BUTTON_LABELS.close}
                  className="rounded-full p-1.5 text-[#5F6368] hover:bg-[#F1F3F4] cursor-pointer"
                >
                  <X className="h-5 w-5" />
                </button>
              </div>
              {renderNavItems(false)}
            </aside>
          </div>
        )}

        <main className="flex-1 min-w-0 bg-white p-6">
          <Outlet />
        </main>
      </div>

      <footer className="flex flex-wrap items-center justify-between gap-2 border-t border-[#DADCE0] bg-[#F8FAFD] px-6 py-3 text-xs text-[#5F6368]">
        <span>
          {APP_CONFIG.footerText} · {APP_CONFIG.version}
        </span>
        <div className="flex items-center gap-4">
          {APP_CONFIG.footerLinks.map((link) => (
            <a
              key={link.label}
              href={`${APP_CONFIG.docsBaseUrl}${link.href}`}
              target="_blank"
              rel="noreferrer"
              className="hover:text-[#1A73E8] hover:underline"
            >
              {link.label}
            </a>
          ))}
        </div>
      </footer>

      <Modal
        open={periodModalOpen}
        title={MODAL_TITLES.createPeriod}
        onClose={() => setPeriodModalOpen(false)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setPeriodModalOpen(false)}>
              {BUTTON_LABELS.cancel}
            </Button>
            <Button
              variant="primary"
              type="submit"
              form="create-period-form"
              disabled={savingPeriod}
            >
              {BUTTON_LABELS.save}
            </Button>
          </>
        }
      >
        <form id="create-period-form" onSubmit={handleCreatePeriod} className="space-y-4">
          {periodFormError && <AlertBanner tone="error" message={periodFormError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <TextInput
              id="period-academic-year"
              label={FORM_LABELS.academicYear}
              value={periodForm.academicYear}
              onChange={(e) => setPeriodForm({ ...periodForm, academicYear: e.target.value })}
              required
            />
            <TextInput
              id="period-semester"
              label={FORM_LABELS.semester}
              type="number"
              min={1}
              value={periodForm.semester}
              onChange={(e) => setPeriodForm({ ...periodForm, semester: Number(e.target.value) })}
              required
            />
            <TextInput
              id="period-reg-start"
              label={FORM_LABELS.registrationStart}
              type="date"
              value={periodForm.registrationStart}
              onChange={(e) => setPeriodForm({ ...periodForm, registrationStart: e.target.value })}
              required
            />
            <TextInput
              id="period-reg-end"
              label={FORM_LABELS.registrationEnd}
              type="date"
              value={periodForm.registrationEnd}
              onChange={(e) => setPeriodForm({ ...periodForm, registrationEnd: e.target.value })}
              required
            />
            <TextInput
              id="period-stay-start"
              label={FORM_LABELS.stayStart}
              type="date"
              value={periodForm.stayStart}
              onChange={(e) => setPeriodForm({ ...periodForm, stayStart: e.target.value })}
              required
            />
            <TextInput
              id="period-stay-end"
              label={FORM_LABELS.stayEnd}
              type="date"
              value={periodForm.stayEnd}
              onChange={(e) => setPeriodForm({ ...periodForm, stayEnd: e.target.value })}
              required
            />
          </div>
        </form>
      </Modal>
    </div>
  );
}
