import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react';
import { Pencil, Plus, RefreshCw, Trash2 } from 'lucide-react';
import { AlertBanner } from '../components/AlertBanner';
import { Button } from '../components/Button';
import { ConfirmDeleteModal } from '../components/ConfirmDeleteModal';
import { DataTable, type TableColumn } from '../components/DataTable';
import { EmptyState } from '../components/EmptyState';
import { CheckboxInput, SelectInput, TextInput } from '../components/FormField';
import { Modal } from '../components/Modal';
import { PageHeader } from '../components/PageHeader';
import { StatusLabel } from '../components/StatusLabel';
import { Tabs, type TabItem } from '../components/Tabs';
import { formatCurrency } from '../constants/kpis';
import {
  BUTTON_LABELS,
  ENUM_LABELS,
  FORM_LABELS,
  MODAL_TITLES,
  PAGE_TITLES,
  TAB_LABELS,
} from '../constants/labels';
import { MESSAGES } from '../constants/messages';
import { TABLE_COLUMNS } from '../constants/tables';
import { useDebounce } from '../hooks/useDebounce';
import { usePeriod } from '../layouts/PeriodContext';
import { extractErrorMessage } from '../services/httpClient';
import { inputService } from '../services/input.service';
import type {
  ApplicationDto,
  ApplicationType,
  BuildingDto,
  EconomicStatus,
  Gender,
  RoomDto,
  RoomStatus,
  StudentDto,
} from '../types/input.types';

type InputsTab = 'applications' | 'students' | 'rooms' | 'buildings';

type DeleteTarget =
  | { kind: 'building'; id: number; label: string }
  | { kind: 'room'; id: number; label: string }
  | { kind: 'student'; id: string; label: string }
  | { kind: 'application'; id: number; label: string };

const DEFAULT_BUILDING: BuildingDto = {
  buildingName: '',
  distanceToCampus: 0.5,
  hasElevator: true,
};

const DEFAULT_ROOM: RoomDto = {
  buildingId: 0,
  roomNumber: '',
  capacity: 6,
  reservedSlots: 0,
  genderType: 'MALE',
  monthlyPrice: 650000,
  floor: 1,
  hasAirConditioner: false,
  isAccessible: false,
  status: 'ACTIVE',
};

const DEFAULT_STUDENT: StudentDto = {
  studentId: '',
  fullName: '',
  gender: 'MALE',
  enrollmentYear: 2026,
  major: '',
  hometown: '',
  distanceKm: 100,
  economicStatus: 'NORMAL',
  policyPriority: false,
  needsAccessibleRoom: false,
  admissionMethod: 'THPT_QG_30',
  admissionScore: 25,
  admissionMaxScore: 30,
  gpa: null,
  cpa: null,
  conductScore: null,
};

const DEFAULT_APPLICATION: ApplicationDto = {
  studentId: '',
  periodId: 0,
  applicationType: 'NEW',
  currentRoomId: null,
  maxBudget: 800000,
  preferredBuildingId: null,
  preferredCapacity: null,
  preferAirConditioner: false,
  preferKeepRoom: false,
  isValid: true,
};

export function InputsPage() {
  const { selectedPeriodId, dataVersion, bumpDataVersion } = usePeriod();
  const [activeTab, setActiveTab] = useState<InputsTab>('applications');

  const [buildings, setBuildings] = useState<BuildingDto[]>([]);
  const [rooms, setRooms] = useState<RoomDto[]>([]);
  const [allRooms, setAllRooms] = useState<RoomDto[]>([]);
  const [students, setStudents] = useState<StudentDto[]>([]);
  const [allStudents, setAllStudents] = useState<StudentDto[]>([]);
  const [applications, setApplications] = useState<ApplicationDto[]>([]);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<{ message: string; details: string[] } | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  // Filters
  const [roomFilter, setRoomFilter] = useState({
    buildingId: '',
    genderType: '',
    status: '',
    isAccessible: '',
    maxPrice: '',
  });
  const [studentFilter, setStudentFilter] = useState({
    gender: '',
    economicStatus: '',
    needsAccessible: '',
    search: '',
  });
  const [appFilter, setAppFilter] = useState({
    type: '',
    gender: '',
    economicStatus: '',
    isValid: '',
    search: '',
  });

  const debouncedRoomMaxPrice = useDebounce(roomFilter.maxPrice, 300);
  const debouncedStudentSearch = useDebounce(studentFilter.search, 300);
  const debouncedAppSearch = useDebounce(appFilter.search, 300);

  // Create / Edit Modals
  const [buildingModalOpen, setBuildingModalOpen] = useState(false);
  const [editingBuildingId, setEditingBuildingId] = useState<number | null>(null);
  const [buildingForm, setBuildingForm] = useState<BuildingDto>(DEFAULT_BUILDING);

  const [roomModalOpen, setRoomModalOpen] = useState(false);
  const [editingRoomId, setEditingRoomId] = useState<number | null>(null);
  const [roomForm, setRoomForm] = useState<RoomDto>(DEFAULT_ROOM);

  const [studentModalOpen, setStudentModalOpen] = useState(false);
  const [editingStudent, setEditingStudent] = useState(false);
  const [studentForm, setStudentForm] = useState<StudentDto>(DEFAULT_STUDENT);

  const [appModalOpen, setAppModalOpen] = useState(false);
  const [editingAppId, setEditingAppId] = useState<number | null>(null);
  const [appForm, setAppForm] = useState<ApplicationDto>(DEFAULT_APPLICATION);
  const [appStudentQuery, setAppStudentQuery] = useState('');

  const [saving, setSaving] = useState(false);
  const [modalError, setModalError] = useState<string | null>(null);

  // Unified Delete Modal
  const [deleteTarget, setDeleteTarget] = useState<DeleteTarget | null>(null);
  const [deleting, setDeleting] = useState(false);
  const [deleteError, setDeleteError] = useState<string | null>(null);

  const loadReferenceData = useCallback(async () => {
    try {
      const [bList, rList, sList] = await Promise.all([
        inputService.listBuildings(),
        inputService.listRooms(),
        inputService.listStudents(),
      ]);
      setBuildings(bList);
      setAllRooms(rList);
      setAllStudents(sList);
    } catch {
      // Surfaced in active tab loader
    }
  }, []);

  const loadActiveTab = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      if (activeTab === 'buildings') {
        const list = await inputService.listBuildings();
        setBuildings(list);
      } else if (activeTab === 'rooms') {
        const list = await inputService.listRooms({
          buildingId: roomFilter.buildingId ? Number(roomFilter.buildingId) : undefined,
          genderType: (roomFilter.genderType as Gender) || undefined,
          status: (roomFilter.status as RoomStatus) || undefined,
          isAccessible:
            roomFilter.isAccessible === '' ? undefined : roomFilter.isAccessible === 'true',
          maxPrice: debouncedRoomMaxPrice ? Number(debouncedRoomMaxPrice) : undefined,
        });
        setRooms(list);
      } else if (activeTab === 'students') {
        const list = await inputService.listStudents({
          gender: (studentFilter.gender as Gender) || undefined,
          economicStatus: (studentFilter.economicStatus as EconomicStatus) || undefined,
          needsAccessible:
            studentFilter.needsAccessible === ''
              ? undefined
              : studentFilter.needsAccessible === 'true',
          search: debouncedStudentSearch.trim() || undefined,
        });
        setStudents(list);
      } else if (activeTab === 'applications') {
        if (selectedPeriodId === null) {
          setApplications([]);
        } else {
          const list = await inputService.listApplications(selectedPeriodId, {
            type: (appFilter.type as ApplicationType) || undefined,
            gender: (appFilter.gender as Gender) || undefined,
            economicStatus: (appFilter.economicStatus as EconomicStatus) || undefined,
            isValid: appFilter.isValid === '' ? undefined : appFilter.isValid === 'true',
            search: debouncedAppSearch.trim() || undefined,
          });
          setApplications(list);
        }
      }
    } catch (err) {
      setError(extractErrorMessage(err));
    } finally {
      setLoading(false);
    }
  }, [
    activeTab,
    selectedPeriodId,
    roomFilter.buildingId,
    roomFilter.genderType,
    roomFilter.status,
    roomFilter.isAccessible,
    debouncedRoomMaxPrice,
    studentFilter.gender,
    studentFilter.economicStatus,
    studentFilter.needsAccessible,
    debouncedStudentSearch,
    appFilter.type,
    appFilter.gender,
    appFilter.economicStatus,
    appFilter.isValid,
    debouncedAppSearch,
  ]);

  useEffect(() => {
    void loadReferenceData();
  }, [loadReferenceData, dataVersion]);

  useEffect(() => {
    void loadActiveTab();
  }, [loadActiveTab, dataVersion]);

  const handleTabChange = (tab: InputsTab) => {
    setActiveTab(tab);
    setNotice(null);
  };

  const tabs: readonly TabItem<InputsTab>[] = useMemo(
    () => [
      { key: 'applications', label: TAB_LABELS.inputs.applications, count: applications.length || undefined },
      { key: 'students', label: TAB_LABELS.inputs.students, count: allStudents.length || undefined },
      { key: 'rooms', label: TAB_LABELS.inputs.rooms, count: allRooms.length || undefined },
      { key: 'buildings', label: TAB_LABELS.inputs.buildings, count: buildings.length || undefined },
    ],
    [applications.length, allStudents.length, allRooms.length, buildings.length],
  );

  // Save handlers
  const handleSaveBuilding = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    setModalError(null);
    try {
      if (editingBuildingId !== null) {
        await inputService.updateBuilding(editingBuildingId, buildingForm);
      } else {
        await inputService.createBuilding(buildingForm);
      }
      setBuildingModalOpen(false);
      setNotice(MESSAGES.savedSuccess);
      bumpDataVersion();
    } catch (err) {
      setModalError(extractErrorMessage(err).message);
    } finally {
      setSaving(false);
    }
  };

  const handleSaveRoom = async (e: FormEvent) => {
    e.preventDefault();
    setModalError(null);
    if (roomForm.reservedSlots > roomForm.capacity) {
      setModalError(MESSAGES.roomCapacityInvalid);
      return;
    }
    setSaving(true);
    try {
      if (editingRoomId !== null) {
        await inputService.updateRoom(editingRoomId, roomForm);
      } else {
        await inputService.createRoom(roomForm);
      }
      setRoomModalOpen(false);
      setNotice(MESSAGES.savedSuccess);
      bumpDataVersion();
    } catch (err) {
      setModalError(extractErrorMessage(err).message);
    } finally {
      setSaving(false);
    }
  };

  const handleSaveStudent = async (e: FormEvent) => {
    e.preventDefault();
    setModalError(null);
    if (studentForm.admissionScore > studentForm.admissionMaxScore) {
      setModalError(MESSAGES.admissionScoreInvalid);
      return;
    }
    setSaving(true);
    try {
      await inputService.upsertStudent(studentForm);
      setStudentModalOpen(false);
      setNotice(MESSAGES.savedSuccess);
      bumpDataVersion();
    } catch (err) {
      setModalError(extractErrorMessage(err).message);
    } finally {
      setSaving(false);
    }
  };

  const handleSaveApplication = async (e: FormEvent) => {
    e.preventDefault();
    if (selectedPeriodId === null) return;
    setModalError(null);

    const payload: ApplicationDto = {
      ...appForm,
      periodId: selectedPeriodId,
      currentRoomId: appForm.applicationType === 'NEW' ? null : appForm.currentRoomId,
      preferKeepRoom: appForm.applicationType === 'NEW' ? false : appForm.preferKeepRoom,
    };

    if (payload.isValid) {
      if (payload.applicationType === 'NEW' && (payload.currentRoomId || payload.preferKeepRoom)) {
        setModalError(MESSAGES.newAppRoomInvalid);
        return;
      }
      if (payload.applicationType !== 'NEW' && !payload.currentRoomId) {
        setModalError(MESSAGES.renewalRoomRequired);
        return;
      }
    }

    setSaving(true);
    try {
      if (editingAppId !== null) {
        await inputService.updateApplication(editingAppId, payload);
      } else {
        await inputService.createApplication(selectedPeriodId, payload);
      }
      setAppModalOpen(false);
      setNotice(MESSAGES.savedSuccess);
      bumpDataVersion();
    } catch (err) {
      setModalError(extractErrorMessage(err).message);
    } finally {
      setSaving(false);
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setDeleting(true);
    setDeleteError(null);
    try {
      if (deleteTarget.kind === 'building') {
        await inputService.deleteBuilding(deleteTarget.id);
      } else if (deleteTarget.kind === 'room') {
        await inputService.deleteRoom(deleteTarget.id);
      } else if (deleteTarget.kind === 'student') {
        await inputService.deleteStudent(deleteTarget.id);
      } else {
        await inputService.deleteApplication(deleteTarget.id);
      }
      setDeleteTarget(null);
      setNotice(`${MESSAGES.deleteSuccess} (${deleteTarget.label})`);
      bumpDataVersion();
    } catch (err) {
      setDeleteError(extractErrorMessage(err).message);
    } finally {
      setDeleting(false);
    }
  };

  const deleteModalConfig = useMemo(() => {
    if (!deleteTarget) return { title: '', description: '' };
    switch (deleteTarget.kind) {
      case 'building':
        return { title: MODAL_TITLES.deleteBuilding, description: MESSAGES.deleteBuildingConfirm };
      case 'room':
        return { title: MODAL_TITLES.deleteRoom, description: MESSAGES.deleteRoomConfirm };
      case 'student':
        return { title: MODAL_TITLES.deleteStudent, description: MESSAGES.deleteStudentConfirm };
      case 'application':
        return {
          title: MODAL_TITLES.deleteApplication,
          description: MESSAGES.deleteApplicationConfirm,
        };
    }
  }, [deleteTarget]);

  // Column definitions — ALL 4 tabs have consistent Edit + Delete buttons
  const buildingColumns: readonly TableColumn<BuildingDto>[] = [
    { key: 'id', header: TABLE_COLUMNS.buildings.buildingId, render: (b) => b.buildingId },
    {
      key: 'name',
      header: TABLE_COLUMNS.buildings.buildingName,
      render: (b) => <span className="font-medium text-[#202124]">{b.buildingName}</span>,
    },
    {
      key: 'dist',
      header: TABLE_COLUMNS.buildings.distanceToCampus,
      align: 'right',
      render: (b) => `${b.distanceToCampus} km`,
    },
    {
      key: 'elevator',
      header: TABLE_COLUMNS.buildings.hasElevator,
      render: (b) => (
        <StatusLabel
          label={b.hasElevator ? FORM_LABELS.yes : FORM_LABELS.no}
          tone={b.hasElevator ? 'success' : 'neutral'}
        />
      ),
    },
    {
      key: 'actions',
      header: TABLE_COLUMNS.buildings.actions,
      align: 'right',
      render: (b) => (
        <div className="inline-flex items-center justify-end gap-1">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              setModalError(null);
              setEditingBuildingId(b.buildingId ?? null);
              setBuildingForm(b);
              setBuildingModalOpen(true);
            }}
          >
            <Pencil className="h-3.5 w-3.5" />
            {BUTTON_LABELS.edit}
          </Button>
          {b.buildingId !== undefined && (
            <Button
              variant="dangerGhost"
              size="sm"
              onClick={() => {
                setDeleteError(null);
                setDeleteTarget({
                  kind: 'building',
                  id: b.buildingId!,
                  label: b.buildingName,
                });
              }}
            >
              <Trash2 className="h-3.5 w-3.5" />
              {BUTTON_LABELS.delete}
            </Button>
          )}
        </div>
      ),
    },
  ];

  const roomColumns: readonly TableColumn<RoomDto>[] = [
    {
      key: 'room',
      header: TABLE_COLUMNS.rooms.buildingRoom,
      render: (r) => (
        <span className="font-medium text-[#202124]">
          {r.buildingName ?? r.buildingId} - {r.roomNumber}
        </span>
      ),
    },
    {
      key: 'gender',
      header: TABLE_COLUMNS.rooms.genderType,
      render: (r) => ENUM_LABELS.gender[r.genderType],
    },
    { key: 'cap', header: TABLE_COLUMNS.rooms.capacity, align: 'right', render: (r) => r.capacity },
    {
      key: 'res',
      header: TABLE_COLUMNS.rooms.reservedSlots,
      align: 'right',
      render: (r) => r.reservedSlots,
    },
    {
      key: 'avail',
      header: TABLE_COLUMNS.rooms.availableSlots,
      align: 'right',
      render: (r) => <span className="font-medium">{r.availableSlots ?? 0}</span>,
    },
    {
      key: 'price',
      header: TABLE_COLUMNS.rooms.monthlyPrice,
      align: 'right',
      render: (r) => formatCurrency(r.monthlyPrice),
    },
    { key: 'floor', header: TABLE_COLUMNS.rooms.floor, align: 'right', render: (r) => r.floor },
    {
      key: 'amenities',
      header: TABLE_COLUMNS.rooms.amenities,
      render: (r) => {
        const items: string[] = [];
        if (r.hasAirConditioner) items.push('Điều hòa');
        if (r.isAccessible) items.push('Dễ tiếp cận');
        return items.length > 0 ? items.join(' · ') : FORM_LABELS.notApplicable;
      },
    },
    {
      key: 'status',
      header: TABLE_COLUMNS.rooms.status,
      render: (r) => (
        <StatusLabel
          label={ENUM_LABELS.roomStatus[r.status]}
          tone={r.status === 'ACTIVE' ? 'success' : 'warning'}
        />
      ),
    },
    {
      key: 'actions',
      header: TABLE_COLUMNS.rooms.actions,
      align: 'right',
      render: (r) => (
        <div className="inline-flex items-center justify-end gap-1">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              setModalError(null);
              setEditingRoomId(r.roomId ?? null);
              setRoomForm(r);
              setRoomModalOpen(true);
            }}
          >
            <Pencil className="h-3.5 w-3.5" />
            {BUTTON_LABELS.edit}
          </Button>
          {r.roomId !== undefined && (
            <Button
              variant="dangerGhost"
              size="sm"
              onClick={() => {
                setDeleteError(null);
                setDeleteTarget({
                  kind: 'room',
                  id: r.roomId!,
                  label: `${r.buildingName ?? r.buildingId} - ${r.roomNumber}`,
                });
              }}
            >
              <Trash2 className="h-3.5 w-3.5" />
              {BUTTON_LABELS.delete}
            </Button>
          )}
        </div>
      ),
    },
  ];

  const studentColumns: readonly TableColumn<StudentDto>[] = [
    {
      key: 'id',
      header: TABLE_COLUMNS.students.studentId,
      render: (s) => <span className="font-mono text-xs">{s.studentId}</span>,
    },
    {
      key: 'name',
      header: TABLE_COLUMNS.students.fullName,
      render: (s) => <span className="font-medium text-[#202124]">{s.fullName}</span>,
    },
    {
      key: 'gender',
      header: TABLE_COLUMNS.students.gender,
      render: (s) => ENUM_LABELS.gender[s.gender],
    },
    { key: 'year', header: TABLE_COLUMNS.students.enrollmentYear, align: 'right', render: (s) => s.enrollmentYear },
    { key: 'major', header: TABLE_COLUMNS.students.major, render: (s) => s.major },
    {
      key: 'dist',
      header: TABLE_COLUMNS.students.distanceKm,
      align: 'right',
      render: (s) => `${s.distanceKm} km`,
    },
    {
      key: 'econ',
      header: TABLE_COLUMNS.students.economicStatus,
      render: (s) => (
        <StatusLabel
          label={ENUM_LABELS.economicStatus[s.economicStatus]}
          tone={
            s.economicStatus === 'POOR'
              ? 'danger'
              : s.economicStatus === 'NEAR_POOR' || s.economicStatus === 'HARDSHIP'
                ? 'warning'
                : 'neutral'
          }
        />
      ),
    },
    {
      key: 'academic',
      header: TABLE_COLUMNS.students.academic,
      align: 'right',
      render: (s) =>
        `${s.admissionScore}/${s.admissionMaxScore} · ${s.cpa !== null ? s.cpa : FORM_LABELS.notApplicable}`,
    },
    {
      key: 'flags',
      header: TABLE_COLUMNS.students.flags,
      render: (s) => {
        const tags: string[] = [];
        if (s.policyPriority) tags.push('Chính sách');
        if (s.needsAccessibleRoom) tags.push('Tiếp cận');
        return tags.length > 0 ? tags.join(' · ') : FORM_LABELS.notApplicable;
      },
    },
    {
      key: 'actions',
      header: TABLE_COLUMNS.students.actions,
      align: 'right',
      render: (s) => (
        <div className="inline-flex items-center justify-end gap-1">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              setModalError(null);
              setEditingStudent(true);
              setStudentForm(s);
              setStudentModalOpen(true);
            }}
          >
            <Pencil className="h-3.5 w-3.5" />
            {BUTTON_LABELS.edit}
          </Button>
          <Button
            variant="dangerGhost"
            size="sm"
            onClick={() => {
              setDeleteError(null);
              setDeleteTarget({
                kind: 'student',
                id: s.studentId,
                label: `${s.studentId} · ${s.fullName}`,
              });
            }}
          >
            <Trash2 className="h-3.5 w-3.5" />
            {BUTTON_LABELS.delete}
          </Button>
        </div>
      ),
    },
  ];

  const applicationColumns: readonly TableColumn<ApplicationDto>[] = [
    { key: 'id', header: TABLE_COLUMNS.applications.applicationId, render: (a) => `#${a.applicationId}` },
    {
      key: 'student',
      header: TABLE_COLUMNS.applications.student,
      render: (a) => (
        <div>
          <div className="font-medium text-[#202124]">{a.fullName ?? a.studentId}</div>
          <div className="text-xs text-[#5F6368]">
            {a.studentId}
            {a.gender ? ` · ${ENUM_LABELS.gender[a.gender]}` : ''}
            {a.economicStatus ? ` · ${ENUM_LABELS.economicStatus[a.economicStatus]}` : ''}
          </div>
        </div>
      ),
    },
    {
      key: 'type',
      header: TABLE_COLUMNS.applications.type,
      render: (a) => (
        <StatusLabel
          label={ENUM_LABELS.applicationType[a.applicationType]}
          tone={a.applicationType === 'NEW' ? 'info' : 'neutral'}
        />
      ),
    },
    {
      key: 'curRoom',
      header: TABLE_COLUMNS.applications.currentRoom,
      render: (a) => a.currentRoomLabel ?? FORM_LABELS.notApplicable,
    },
    {
      key: 'budget',
      header: TABLE_COLUMNS.applications.maxBudget,
      align: 'right',
      render: (a) => formatCurrency(a.maxBudget),
    },
    {
      key: 'pref',
      header: TABLE_COLUMNS.applications.preferences,
      render: (a) => {
        const parts: string[] = [];
        if (a.preferredBuildingName) parts.push(a.preferredBuildingName);
        if (a.preferredCapacity) parts.push(`Phòng ${a.preferredCapacity} người`);
        if (a.preferAirConditioner) parts.push('Điều hòa');
        if (a.preferKeepRoom) parts.push(a.applicationType === 'TRANSFER' ? 'Chấp nhận phòng cũ' : 'Giữ phòng cũ');
        return parts.length > 0 ? (
          <div className="flex flex-wrap gap-1">
            {parts.map((part) => (
              <span
                key={part}
                className="rounded border border-[#E0E3E7] bg-[#F8FAFD] px-1.5 py-0.5 text-xs text-[#3C4043]"
              >
                {part}
              </span>
            ))}
          </div>
        ) : (
          <span className="text-xs text-[#5F6368]">{FORM_LABELS.notApplicable}</span>
        );
      },
    },
    {
      key: 'valid',
      header: TABLE_COLUMNS.applications.isValid,
      render: (a) => (
        <StatusLabel
          label={a.isValid ? 'Hợp lệ' : 'Không hợp lệ'}
          tone={a.isValid ? 'success' : 'danger'}
        />
      ),
    },
    {
      key: 'actions',
      header: TABLE_COLUMNS.applications.actions,
      align: 'right',
      render: (a) => (
        <div className="inline-flex items-center justify-end gap-1">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => {
              setModalError(null);
              setAppStudentQuery('');
              setEditingAppId(a.applicationId ?? null);
              setAppForm(a);
              setAppModalOpen(true);
            }}
          >
            <Pencil className="h-3.5 w-3.5" />
            {BUTTON_LABELS.edit}
          </Button>
          {a.applicationId !== undefined && (
            <Button
              variant="dangerGhost"
              size="sm"
              onClick={() => {
                setDeleteError(null);
                setDeleteTarget({
                  kind: 'application',
                  id: a.applicationId!,
                  label: `HS #${a.applicationId} · ${a.fullName ?? a.studentId}`,
                });
              }}
            >
              <Trash2 className="h-3.5 w-3.5" />
              {BUTTON_LABELS.delete}
            </Button>
          )}
        </div>
      ),
    },
  ];

  const filteredModalStudents = useMemo(() => {
    const q = appStudentQuery.trim().toLowerCase();
    const list = q
      ? allStudents.filter(
          (s) =>
            s.studentId.toLowerCase().includes(q) || s.fullName.toLowerCase().includes(q),
        )
      : allStudents;
    // Cap rendered <option> entries at 100 while always keeping selected student present
    const sliced = list.slice(0, 100);
    if (
      appForm.studentId &&
      !sliced.some((s) => s.studentId === appForm.studentId)
    ) {
      const selected = allStudents.find((s) => s.studentId === appForm.studentId);
      if (selected) sliced.unshift(selected);
    }
    return sliced;
  }, [allStudents, appStudentQuery, appForm.studentId]);

  const selectedStudentForApp = useMemo(
    () => allStudents.find((s) => s.studentId === appForm.studentId) ?? null,
    [allStudents, appForm.studentId],
  );

  const compatibleRoomsForApp = useMemo(() => {
    if (!selectedStudentForApp) return allRooms;
    return allRooms.filter((r) => r.genderType === selectedStudentForApp.gender);
  }, [allRooms, selectedStudentForApp]);

  const primaryActionButton = () => {
    if (activeTab === 'buildings') {
      return (
        <Button
          variant="primary"
          onClick={() => {
            setModalError(null);
            setEditingBuildingId(null);
            setBuildingForm(DEFAULT_BUILDING);
            setBuildingModalOpen(true);
          }}
        >
          <Plus className="h-4 w-4" />
          {BUTTON_LABELS.addBuilding}
        </Button>
      );
    }
    if (activeTab === 'rooms') {
      return (
        <Button
          variant="primary"
          disabled={buildings.length === 0}
          onClick={() => {
            setModalError(null);
            setEditingRoomId(null);
            setRoomForm({ ...DEFAULT_ROOM, buildingId: buildings[0]?.buildingId ?? 0 });
            setRoomModalOpen(true);
          }}
        >
          <Plus className="h-4 w-4" />
          {BUTTON_LABELS.addRoom}
        </Button>
      );
    }
    if (activeTab === 'students') {
      return (
        <Button
          variant="primary"
          onClick={() => {
            setModalError(null);
            setEditingStudent(false);
            setStudentForm(DEFAULT_STUDENT);
            setStudentModalOpen(true);
          }}
        >
          <Plus className="h-4 w-4" />
          {BUTTON_LABELS.addStudent}
        </Button>
      );
    }
    return (
      <Button
        variant="primary"
        disabled={selectedPeriodId === null}
        onClick={() => {
          setModalError(null);
          setAppStudentQuery('');
          setEditingAppId(null);
          setAppForm({
            ...DEFAULT_APPLICATION,
            periodId: selectedPeriodId ?? 0,
            studentId: allStudents[0]?.studentId ?? '',
          });
          setAppModalOpen(true);
        }}
      >
        <Plus className="h-4 w-4" />
        {BUTTON_LABELS.addApplication}
      </Button>
    );
  };

  return (
    <div>
      <PageHeader
        title={PAGE_TITLES.inputs}
        actions={
          <>
            {primaryActionButton()}
            <Button variant="secondary" onClick={() => void loadActiveTab()} disabled={loading}>
              <RefreshCw className="h-4 w-4" />
              {BUTTON_LABELS.refresh}
            </Button>
          </>
        }
      />

      {notice && (
        <AlertBanner
          tone="success"
          message={notice}
          onDismiss={() => setNotice(null)}
          className="mb-4"
        />
      )}

      <Tabs items={tabs} activeKey={activeTab} onChange={handleTabChange} />

      {activeTab === 'applications' && (
        <div className="space-y-4">
          {selectedPeriodId === null ? (
            <EmptyState message={MESSAGES.noPeriodSelected} />
          ) : (
            <>
              <div className="grid grid-cols-1 gap-3 rounded-lg border border-[#DADCE0] bg-[#F8FAFD] p-4 sm:grid-cols-2 lg:grid-cols-6">
                <SelectInput
                  id="f-app-type"
                  label={FORM_LABELS.applicationType}
                  value={appFilter.type}
                  onChange={(e) => setAppFilter({ ...appFilter, type: e.target.value })}
                  options={[
                    { value: '', label: FORM_LABELS.all },
                    { value: 'NEW', label: ENUM_LABELS.applicationType.NEW },
                    { value: 'RENEWAL', label: ENUM_LABELS.applicationType.RENEWAL },
                    { value: 'TRANSFER', label: ENUM_LABELS.applicationType.TRANSFER },
                  ]}
                />
                <SelectInput
                  id="f-app-gender"
                  label={FORM_LABELS.gender}
                  value={appFilter.gender}
                  onChange={(e) => setAppFilter({ ...appFilter, gender: e.target.value })}
                  options={[
                    { value: '', label: FORM_LABELS.all },
                    { value: 'MALE', label: ENUM_LABELS.gender.MALE },
                    { value: 'FEMALE', label: ENUM_LABELS.gender.FEMALE },
                  ]}
                />
                <SelectInput
                  id="f-app-econ"
                  label={FORM_LABELS.economicStatus}
                  value={appFilter.economicStatus}
                  onChange={(e) => setAppFilter({ ...appFilter, economicStatus: e.target.value })}
                  options={[
                    { value: '', label: FORM_LABELS.all },
                    { value: 'POOR', label: ENUM_LABELS.economicStatus.POOR },
                    { value: 'NEAR_POOR', label: ENUM_LABELS.economicStatus.NEAR_POOR },
                    { value: 'HARDSHIP', label: ENUM_LABELS.economicStatus.HARDSHIP },
                    { value: 'NORMAL', label: ENUM_LABELS.economicStatus.NORMAL },
                  ]}
                />
                <SelectInput
                  id="f-app-valid"
                  label={FORM_LABELS.isValid}
                  value={appFilter.isValid}
                  onChange={(e) => setAppFilter({ ...appFilter, isValid: e.target.value })}
                  options={[
                    { value: '', label: FORM_LABELS.all },
                    { value: 'true', label: FORM_LABELS.yes },
                    { value: 'false', label: FORM_LABELS.no },
                  ]}
                />
                <TextInput
                  id="f-app-search"
                  label={FORM_LABELS.search}
                  placeholder="Mã SV hoặc họ tên..."
                  value={appFilter.search}
                  onChange={(e) => setAppFilter({ ...appFilter, search: e.target.value })}
                />
                <div className="flex items-end">
                  <Button
                    variant="secondary"
                    className="w-full"
                    onClick={() =>
                      setAppFilter({
                        type: '',
                        gender: '',
                        economicStatus: '',
                        isValid: '',
                        search: '',
                      })
                    }
                  >
                    {BUTTON_LABELS.clearFilter}
                  </Button>
                </div>
              </div>
              <DataTable
                columns={applicationColumns}
                rows={applications}
                rowKey={(a) => a.applicationId ?? a.studentId}
                loading={loading}
                error={error}
                onRetry={() => void loadActiveTab()}
                emptyMessage={MESSAGES.emptyApplications}
              />
            </>
          )}
        </div>
      )}

      {activeTab === 'students' && (
        <div className="space-y-4">
          <div className="grid grid-cols-1 gap-3 rounded-lg border border-[#DADCE0] bg-[#F8FAFD] p-4 sm:grid-cols-2 lg:grid-cols-5">
            <SelectInput
              id="f-stu-gender"
              label={FORM_LABELS.gender}
              value={studentFilter.gender}
              onChange={(e) => setStudentFilter({ ...studentFilter, gender: e.target.value })}
              options={[
                { value: '', label: FORM_LABELS.all },
                { value: 'MALE', label: ENUM_LABELS.gender.MALE },
                { value: 'FEMALE', label: ENUM_LABELS.gender.FEMALE },
              ]}
            />
            <SelectInput
              id="f-stu-econ"
              label={FORM_LABELS.economicStatus}
              value={studentFilter.economicStatus}
              onChange={(e) =>
                setStudentFilter({ ...studentFilter, economicStatus: e.target.value })
              }
              options={[
                { value: '', label: FORM_LABELS.all },
                { value: 'POOR', label: ENUM_LABELS.economicStatus.POOR },
                { value: 'NEAR_POOR', label: ENUM_LABELS.economicStatus.NEAR_POOR },
                { value: 'HARDSHIP', label: ENUM_LABELS.economicStatus.HARDSHIP },
                { value: 'NORMAL', label: ENUM_LABELS.economicStatus.NORMAL },
              ]}
            />
            <SelectInput
              id="f-stu-acc"
              label={FORM_LABELS.needsAccessibleRoom}
              value={studentFilter.needsAccessible}
              onChange={(e) =>
                setStudentFilter({ ...studentFilter, needsAccessible: e.target.value })
              }
              options={[
                { value: '', label: FORM_LABELS.all },
                { value: 'true', label: FORM_LABELS.yes },
                { value: 'false', label: FORM_LABELS.no },
              ]}
            />
            <TextInput
              id="f-stu-search"
              label={FORM_LABELS.search}
              placeholder="Mã SV, họ tên, ngành..."
              value={studentFilter.search}
              onChange={(e) => setStudentFilter({ ...studentFilter, search: e.target.value })}
            />
            <div className="flex items-end">
              <Button
                variant="secondary"
                className="w-full"
                onClick={() =>
                  setStudentFilter({
                    gender: '',
                    economicStatus: '',
                    needsAccessible: '',
                    search: '',
                  })
                }
              >
                {BUTTON_LABELS.clearFilter}
              </Button>
            </div>
          </div>

          <DataTable
            columns={studentColumns}
            rows={students}
            rowKey={(s) => s.studentId}
            loading={loading}
            error={error}
            onRetry={() => void loadActiveTab()}
            emptyMessage={MESSAGES.emptyStudents}
          />
        </div>
      )}

      {activeTab === 'rooms' && (
        <div className="space-y-4">
          <div className="grid grid-cols-1 gap-3 rounded-lg border border-[#DADCE0] bg-[#F8FAFD] p-4 sm:grid-cols-2 lg:grid-cols-6">
            <SelectInput
              id="f-room-bld"
              label={FORM_LABELS.building}
              value={roomFilter.buildingId}
              onChange={(e) => setRoomFilter({ ...roomFilter, buildingId: e.target.value })}
              options={[
                { value: '', label: FORM_LABELS.all },
                ...buildings.map((b) => ({
                  value: String(b.buildingId),
                  label: b.buildingName,
                })),
              ]}
            />
            <SelectInput
              id="f-room-gender"
              label={FORM_LABELS.genderType}
              value={roomFilter.genderType}
              onChange={(e) => setRoomFilter({ ...roomFilter, genderType: e.target.value })}
              options={[
                { value: '', label: FORM_LABELS.all },
                { value: 'MALE', label: ENUM_LABELS.gender.MALE },
                { value: 'FEMALE', label: ENUM_LABELS.gender.FEMALE },
              ]}
            />
            <SelectInput
              id="f-room-status"
              label={FORM_LABELS.roomStatus}
              value={roomFilter.status}
              onChange={(e) => setRoomFilter({ ...roomFilter, status: e.target.value })}
              options={[
                { value: '', label: FORM_LABELS.all },
                { value: 'ACTIVE', label: ENUM_LABELS.roomStatus.ACTIVE },
                { value: 'MAINTENANCE', label: ENUM_LABELS.roomStatus.MAINTENANCE },
              ]}
            />
            <SelectInput
              id="f-room-acc"
              label={FORM_LABELS.isAccessible}
              value={roomFilter.isAccessible}
              onChange={(e) => setRoomFilter({ ...roomFilter, isAccessible: e.target.value })}
              options={[
                { value: '', label: FORM_LABELS.all },
                { value: 'true', label: FORM_LABELS.yes },
                { value: 'false', label: FORM_LABELS.no },
              ]}
            />
            <TextInput
              id="f-room-price"
              label={FORM_LABELS.maxPrice}
              type="number"
              min={0}
              placeholder="VD: 800000"
              value={roomFilter.maxPrice}
              onChange={(e) => setRoomFilter({ ...roomFilter, maxPrice: e.target.value })}
            />
            <div className="flex items-end">
              <Button
                variant="secondary"
                className="w-full"
                onClick={() =>
                  setRoomFilter({
                    buildingId: '',
                    genderType: '',
                    status: '',
                    isAccessible: '',
                    maxPrice: '',
                  })
                }
              >
                {BUTTON_LABELS.clearFilter}
              </Button>
            </div>
          </div>

          <DataTable
            columns={roomColumns}
            rows={rooms}
            rowKey={(r) => r.roomId ?? `${r.buildingId}-${r.roomNumber}`}
            loading={loading}
            error={error}
            onRetry={() => void loadActiveTab()}
            emptyMessage={MESSAGES.emptyRooms}
          />
        </div>
      )}

      {activeTab === 'buildings' && (
        <DataTable
          columns={buildingColumns}
          rows={buildings}
          rowKey={(b) => b.buildingId ?? b.buildingName}
          loading={loading}
          error={error}
          onRetry={() => void loadActiveTab()}
          emptyMessage={MESSAGES.emptyBuildings}
          disablePagination
        />
      )}

      {/* Building Create/Edit Modal */}
      <Modal
        open={buildingModalOpen}
        title={editingBuildingId !== null ? MODAL_TITLES.editBuilding : MODAL_TITLES.createBuilding}
        onClose={() => setBuildingModalOpen(false)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setBuildingModalOpen(false)}>
              {BUTTON_LABELS.cancel}
            </Button>
            <Button variant="primary" type="submit" form="building-form" disabled={saving}>
              {BUTTON_LABELS.save}
            </Button>
          </>
        }
      >
        <form id="building-form" onSubmit={handleSaveBuilding} className="space-y-4">
          {modalError && <AlertBanner tone="error" message={modalError} />}
          <TextInput
            id="bld-name"
            label={FORM_LABELS.buildingName}
            value={buildingForm.buildingName}
            onChange={(e) => setBuildingForm({ ...buildingForm, buildingName: e.target.value })}
            required
          />
          <TextInput
            id="bld-dist"
            label={FORM_LABELS.distanceToCampus}
            type="number"
            min={0}
            step={0.05}
            value={buildingForm.distanceToCampus}
            onChange={(e) =>
              setBuildingForm({ ...buildingForm, distanceToCampus: Number(e.target.value) })
            }
            required
          />
          <CheckboxInput
            id="bld-elev"
            label={FORM_LABELS.hasElevator}
            checked={buildingForm.hasElevator}
            onChange={(e) => setBuildingForm({ ...buildingForm, hasElevator: e.target.checked })}
          />
        </form>
      </Modal>

      {/* Room Create/Edit Modal */}
      <Modal
        open={roomModalOpen}
        title={editingRoomId !== null ? MODAL_TITLES.editRoom : MODAL_TITLES.createRoom}
        onClose={() => setRoomModalOpen(false)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setRoomModalOpen(false)}>
              {BUTTON_LABELS.cancel}
            </Button>
            <Button variant="primary" type="submit" form="room-form" disabled={saving}>
              {BUTTON_LABELS.save}
            </Button>
          </>
        }
      >
        <form id="room-form" onSubmit={handleSaveRoom} className="space-y-4">
          {modalError && <AlertBanner tone="error" message={modalError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <SelectInput
              id="room-bld"
              label={FORM_LABELS.building}
              value={String(roomForm.buildingId)}
              onChange={(e) => setRoomForm({ ...roomForm, buildingId: Number(e.target.value) })}
              options={buildings.map((b) => ({
                value: String(b.buildingId),
                label: b.buildingName,
              }))}
              required
            />
            <TextInput
              id="room-num"
              label={FORM_LABELS.roomNumber}
              value={roomForm.roomNumber}
              onChange={(e) => setRoomForm({ ...roomForm, roomNumber: e.target.value })}
              required
            />
            <SelectInput
              id="room-gender"
              label={FORM_LABELS.genderType}
              value={roomForm.genderType}
              onChange={(e) => setRoomForm({ ...roomForm, genderType: e.target.value as Gender })}
              options={[
                { value: 'MALE', label: ENUM_LABELS.gender.MALE },
                { value: 'FEMALE', label: ENUM_LABELS.gender.FEMALE },
              ]}
            />
            <SelectInput
              id="room-status"
              label={FORM_LABELS.roomStatus}
              value={roomForm.status}
              onChange={(e) => setRoomForm({ ...roomForm, status: e.target.value as RoomStatus })}
              options={[
                { value: 'ACTIVE', label: ENUM_LABELS.roomStatus.ACTIVE },
                { value: 'MAINTENANCE', label: ENUM_LABELS.roomStatus.MAINTENANCE },
              ]}
            />
            <TextInput
              id="room-cap"
              label={FORM_LABELS.capacity}
              type="number"
              min={1}
              value={roomForm.capacity}
              onChange={(e) => setRoomForm({ ...roomForm, capacity: Number(e.target.value) })}
              required
            />
            <TextInput
              id="room-res"
              label={FORM_LABELS.reservedSlots}
              type="number"
              min={0}
              max={roomForm.capacity}
              value={roomForm.reservedSlots}
              onChange={(e) => setRoomForm({ ...roomForm, reservedSlots: Number(e.target.value) })}
              required
            />
            <TextInput
              id="room-price"
              label={FORM_LABELS.monthlyPrice}
              type="number"
              min={0}
              step={10000}
              value={roomForm.monthlyPrice}
              onChange={(e) => setRoomForm({ ...roomForm, monthlyPrice: Number(e.target.value) })}
              required
            />
            <TextInput
              id="room-floor"
              label={FORM_LABELS.floor}
              type="number"
              min={1}
              value={roomForm.floor}
              onChange={(e) => setRoomForm({ ...roomForm, floor: Number(e.target.value) })}
              required
            />
          </div>
          <div className="flex flex-wrap gap-6">
            <CheckboxInput
              id="room-ac"
              label={FORM_LABELS.hasAirConditioner}
              checked={roomForm.hasAirConditioner}
              onChange={(e) => setRoomForm({ ...roomForm, hasAirConditioner: e.target.checked })}
            />
            <CheckboxInput
              id="room-acc"
              label={FORM_LABELS.isAccessible}
              checked={roomForm.isAccessible}
              onChange={(e) => setRoomForm({ ...roomForm, isAccessible: e.target.checked })}
            />
          </div>
        </form>
      </Modal>

      {/* Student Create/Edit Modal */}
      <Modal
        open={studentModalOpen}
        title={editingStudent ? MODAL_TITLES.editStudent : MODAL_TITLES.createStudent}
        size="lg"
        onClose={() => setStudentModalOpen(false)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setStudentModalOpen(false)}>
              {BUTTON_LABELS.cancel}
            </Button>
            <Button variant="primary" type="submit" form="student-form" disabled={saving}>
              {BUTTON_LABELS.save}
            </Button>
          </>
        }
      >
        <form id="student-form" onSubmit={handleSaveStudent} className="space-y-4">
          {modalError && <AlertBanner tone="error" message={modalError} />}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
            <TextInput
              id="stu-id"
              label={FORM_LABELS.studentId}
              value={studentForm.studentId}
              disabled={editingStudent}
              onChange={(e) => setStudentForm({ ...studentForm, studentId: e.target.value })}
              required
            />
            <TextInput
              id="stu-name"
              label={FORM_LABELS.fullName}
              value={studentForm.fullName}
              onChange={(e) => setStudentForm({ ...studentForm, fullName: e.target.value })}
              required
            />
            <SelectInput
              id="stu-gender"
              label={FORM_LABELS.gender}
              value={studentForm.gender}
              onChange={(e) => setStudentForm({ ...studentForm, gender: e.target.value as Gender })}
              options={[
                { value: 'MALE', label: ENUM_LABELS.gender.MALE },
                { value: 'FEMALE', label: ENUM_LABELS.gender.FEMALE },
              ]}
            />
            <TextInput
              id="stu-year"
              label={FORM_LABELS.enrollmentYear}
              type="number"
              min={1990}
              value={studentForm.enrollmentYear}
              onChange={(e) =>
                setStudentForm({ ...studentForm, enrollmentYear: Number(e.target.value) })
              }
              required
            />
            <TextInput
              id="stu-major"
              label={FORM_LABELS.major}
              value={studentForm.major}
              onChange={(e) => setStudentForm({ ...studentForm, major: e.target.value })}
              required
            />
            <TextInput
              id="stu-home"
              label={FORM_LABELS.hometown}
              value={studentForm.hometown}
              onChange={(e) => setStudentForm({ ...studentForm, hometown: e.target.value })}
              required
            />
            <TextInput
              id="stu-dist"
              label={FORM_LABELS.distanceKm}
              type="number"
              min={0}
              step={0.1}
              value={studentForm.distanceKm}
              onChange={(e) =>
                setStudentForm({ ...studentForm, distanceKm: Number(e.target.value) })
              }
              required
            />
            <SelectInput
              id="stu-econ"
              label={FORM_LABELS.economicStatus}
              value={studentForm.economicStatus}
              onChange={(e) =>
                setStudentForm({
                  ...studentForm,
                  economicStatus: e.target.value as EconomicStatus,
                })
              }
              options={[
                { value: 'NORMAL', label: ENUM_LABELS.economicStatus.NORMAL },
                { value: 'HARDSHIP', label: ENUM_LABELS.economicStatus.HARDSHIP },
                { value: 'NEAR_POOR', label: ENUM_LABELS.economicStatus.NEAR_POOR },
                { value: 'POOR', label: ENUM_LABELS.economicStatus.POOR },
              ]}
            />
            <TextInput
              id="stu-method"
              label={FORM_LABELS.admissionMethod}
              value={studentForm.admissionMethod}
              onChange={(e) => setStudentForm({ ...studentForm, admissionMethod: e.target.value })}
              required
            />
            <TextInput
              id="stu-adm-score"
              label={FORM_LABELS.admissionScore}
              type="number"
              min={0}
              step={0.01}
              value={studentForm.admissionScore}
              onChange={(e) =>
                setStudentForm({ ...studentForm, admissionScore: Number(e.target.value) })
              }
              required
            />
            <TextInput
              id="stu-adm-max"
              label={FORM_LABELS.admissionMaxScore}
              type="number"
              min={0.01}
              step={0.01}
              value={studentForm.admissionMaxScore}
              onChange={(e) =>
                setStudentForm({ ...studentForm, admissionMaxScore: Number(e.target.value) })
              }
              required
            />
            <TextInput
              id="stu-gpa"
              label={FORM_LABELS.gpa}
              type="number"
              min={0}
              max={4}
              step={0.01}
              value={studentForm.gpa ?? ''}
              onChange={(e) =>
                setStudentForm({
                  ...studentForm,
                  gpa: e.target.value === '' ? null : Number(e.target.value),
                })
              }
            />
            <TextInput
              id="stu-cpa"
              label={FORM_LABELS.cpa}
              type="number"
              min={0}
              max={4}
              step={0.01}
              value={studentForm.cpa ?? ''}
              onChange={(e) =>
                setStudentForm({
                  ...studentForm,
                  cpa: e.target.value === '' ? null : Number(e.target.value),
                })
              }
            />
            <TextInput
              id="stu-conduct"
              label={FORM_LABELS.conductScore}
              type="number"
              min={0}
              max={100}
              value={studentForm.conductScore ?? ''}
              onChange={(e) =>
                setStudentForm({
                  ...studentForm,
                  conductScore: e.target.value === '' ? null : Number(e.target.value),
                })
              }
            />
          </div>
          <div className="flex flex-wrap gap-6">
            <CheckboxInput
              id="stu-policy"
              label={FORM_LABELS.policyPriority}
              checked={studentForm.policyPriority}
              onChange={(e) => setStudentForm({ ...studentForm, policyPriority: e.target.checked })}
            />
            <CheckboxInput
              id="stu-acc"
              label={FORM_LABELS.needsAccessibleRoom}
              checked={studentForm.needsAccessibleRoom}
              onChange={(e) =>
                setStudentForm({ ...studentForm, needsAccessibleRoom: e.target.checked })
              }
            />
          </div>
        </form>
      </Modal>

      {/* Application Create/Edit Modal */}
      <Modal
        open={appModalOpen}
        title={editingAppId !== null ? MODAL_TITLES.editApplication : MODAL_TITLES.createApplication}
        size="lg"
        onClose={() => setAppModalOpen(false)}
        footer={
          <>
            <Button variant="secondary" onClick={() => setAppModalOpen(false)}>
              {BUTTON_LABELS.cancel}
            </Button>
            <Button variant="primary" type="submit" form="app-form" disabled={saving}>
              {BUTTON_LABELS.save}
            </Button>
          </>
        }
      >
        <form id="app-form" onSubmit={handleSaveApplication} className="space-y-4">
          {modalError && <AlertBanner tone="error" message={modalError} />}
          {editingAppId === null && (
            <TextInput
              id="app-student-search"
              label="Tìm nhanh sinh viên (mã SV / họ tên)"
              placeholder="Nhập để lọc danh sách sinh viên bên dưới..."
              value={appStudentQuery}
              onChange={(e) => setAppStudentQuery(e.target.value)}
            />
          )}
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <SelectInput
              id="app-student"
              label={FORM_LABELS.studentId}
              disabled={editingAppId !== null}
              value={appForm.studentId}
              onChange={(e) => setAppForm({ ...appForm, studentId: e.target.value })}
              options={filteredModalStudents.map((s) => ({
                value: s.studentId,
                label: `${s.studentId} · ${s.fullName} (${ENUM_LABELS.gender[s.gender]})`,
              }))}
              required
            />
            <SelectInput
              id="app-type"
              label={FORM_LABELS.applicationType}
              value={appForm.applicationType}
              onChange={(e) => {
                const nextType = e.target.value as ApplicationType;
                setAppForm({
                  ...appForm,
                  applicationType: nextType,
                  currentRoomId: nextType === 'NEW' ? null : appForm.currentRoomId,
                  preferKeepRoom: nextType === 'NEW' ? false : appForm.preferKeepRoom,
                });
              }}
              options={[
                { value: 'NEW', label: ENUM_LABELS.applicationType.NEW },
                { value: 'RENEWAL', label: ENUM_LABELS.applicationType.RENEWAL },
                { value: 'TRANSFER', label: ENUM_LABELS.applicationType.TRANSFER },
              ]}
            />
            <SelectInput
              id="app-cur-room"
              label={FORM_LABELS.currentRoom}
              disabled={appForm.applicationType === 'NEW'}
              value={appForm.currentRoomId ? String(appForm.currentRoomId) : ''}
              onChange={(e) =>
                setAppForm({
                  ...appForm,
                  currentRoomId: e.target.value ? Number(e.target.value) : null,
                })
              }
              options={[
                { value: '', label: FORM_LABELS.notApplicable },
                ...compatibleRoomsForApp.map((r) => ({
                  value: String(r.roomId),
                  label: `${r.buildingName ?? ''} - ${r.roomNumber} (${ENUM_LABELS.gender[r.genderType]})`,
                })),
              ]}
            />
            <TextInput
              id="app-budget"
              label={FORM_LABELS.maxBudget}
              type="number"
              min={1}
              step={10000}
              value={appForm.maxBudget}
              onChange={(e) => setAppForm({ ...appForm, maxBudget: Number(e.target.value) })}
              required
            />
            <SelectInput
              id="app-pref-bld"
              label={FORM_LABELS.preferredBuilding}
              value={appForm.preferredBuildingId ? String(appForm.preferredBuildingId) : ''}
              onChange={(e) =>
                setAppForm({
                  ...appForm,
                  preferredBuildingId: e.target.value ? Number(e.target.value) : null,
                })
              }
              options={[
                { value: '', label: 'Không chọn (ưu tiên gần trường)' },
                ...buildings.map((b) => ({
                  value: String(b.buildingId),
                  label: b.buildingName,
                })),
              ]}
            />
            <SelectInput
              id="app-pref-cap"
              label={FORM_LABELS.preferredCapacity}
              value={appForm.preferredCapacity ? String(appForm.preferredCapacity) : ''}
              onChange={(e) =>
                setAppForm({
                  ...appForm,
                  preferredCapacity: e.target.value ? Number(e.target.value) : null,
                })
              }
              options={[
                { value: '', label: 'Không yêu cầu' },
                { value: '2', label: 'Phòng 2 người' },
                { value: '4', label: 'Phòng 4 người' },
                { value: '6', label: 'Phòng 6 người' },
                { value: '8', label: 'Phòng 8 người' },
              ]}
            />
          </div>
          <div className="flex flex-wrap gap-6">
            <CheckboxInput
              id="app-pref-ac"
              label={FORM_LABELS.preferAirConditioner}
              checked={appForm.preferAirConditioner}
              onChange={(e) => setAppForm({ ...appForm, preferAirConditioner: e.target.checked })}
            />
            <CheckboxInput
              id="app-keep-room"
              label={FORM_LABELS.preferKeepRoom}
              disabled={appForm.applicationType === 'NEW'}
              checked={appForm.preferKeepRoom}
              onChange={(e) => setAppForm({ ...appForm, preferKeepRoom: e.target.checked })}
            />
            <CheckboxInput
              id="app-is-valid"
              label={FORM_LABELS.isValid}
              checked={appForm.isValid}
              onChange={(e) => setAppForm({ ...appForm, isValid: e.target.checked })}
            />
          </div>
        </form>
      </Modal>

      {/* Unified Delete Confirmation Modal */}
      <ConfirmDeleteModal
        open={deleteTarget !== null}
        title={deleteModalConfig.title}
        targetName={deleteTarget?.label ?? ''}
        description={deleteModalConfig.description}
        loading={deleting}
        error={deleteError}
        onCancel={() => setDeleteTarget(null)}
        onConfirm={() => void handleConfirmDelete()}
      />
    </div>
  );
}
