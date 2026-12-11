export type Role =
  | "FINANCE_ADMIN"
  | "DEPARTMENT_OFFICER"
  | "PROCUREMENT_OFFICER"
  | "AUDITOR"
  | "PUBLIC";

export interface UserProfile {
  id: number;
  username: string;
  fullName: string;
  email: string;
  role: Role;
  departmentId: number | null;
  departmentName: string | null;
}

export interface LoginResponse {
  token: string;
  tokenType: string;
  expiresInMs: number;
  user: UserProfile;
}

export interface Department {
  id: number;
  code: string;
  name: string;
  description: string | null;
  contactEmail: string | null;
  active: boolean;
}

export interface FiscalYear {
  id: number;
  year: number;
  name: string;
  startDate: string;
  endDate: string;
  status: string;
}

export interface Allocation {
  id: number;
  programName: string;
  category: string;
  allocatedAmount: number;
  description: string | null;
}

export interface Revision {
  id: number;
  revisionNumber: number;
  previousAmount: number;
  newAmount: number;
  reason: string;
  status: string;
  requestedBy: string;
  approvedBy: string | null;
  createdAt: string;
  decidedAt: string | null;
}

export interface Budget {
  id: number;
  fiscalYearId: number;
  fiscalYearYear: number;
  departmentId: number;
  departmentName: string;
  title: string;
  status: string;
  totalAmount: number;
  allocatedAmount: number;
  spentAmount: number;
  utilizationPercent: number;
  version: number;
  notes: string | null;
  createdBy: string;
  approvedBy: string | null;
  approvedAt: string | null;
  updatedAt: string;
  allocations: Allocation[];
}

export interface Vendor {
  id: number;
  name: string;
  registrationNumber: string;
  taxId: string | null;
  category: string;
  contactEmail: string | null;
  phone: string | null;
  address: string | null;
  qualified: boolean;
  qualificationNotes: string | null;
  riskRating: string | null;
  active: boolean;
  createdAt: string;
}

export interface Expenditure {
  id: number;
  departmentId: number;
  departmentName: string;
  fiscalYearId: number;
  fiscalYearYear: number;
  budgetAllocationId: number | null;
  programName: string | null;
  vendorId: number | null;
  vendorName: string | null;
  projectId: number | null;
  projectName: string | null;
  category: string;
  amount: number;
  expenditureDate: string;
  description: string | null;
  invoiceReference: string | null;
  paymentReference: string | null;
  status: string;
  createdBy: string;
}

export interface Payment {
  id: number;
  vendorId: number;
  vendorName: string;
  contractId: number | null;
  invoiceNumber: string | null;
  amount: number;
  currency: string;
  paymentDate: string;
  status: string;
  reference: string | null;
  description: string | null;
}

export interface Procurement {
  id: number;
  title: string;
  departmentId: number;
  departmentName: string;
  budgetId: number | null;
  vendorId: number | null;
  vendorName: string | null;
  type: string;
  status: string;
  estimatedAmount: number;
  awardedAmount: number | null;
  startDate: string | null;
  endDate: string | null;
  description: string | null;
  tenderCount: number;
  bidCount: number;
  createdAt: string;
}

export interface Bid {
  id: number;
  tenderId: number;
  vendorId: number;
  vendorName: string;
  amount: number;
  submittedAt: string;
  status: string;
  technicalScore: number | null;
  financialScore: number | null;
  comments: string | null;
}

export interface Tender {
  id: number;
  tenderNumber: string;
  title: string;
  description: string | null;
  departmentId: number;
  departmentName: string;
  procurementId: number | null;
  estimatedValue: number;
  publishDate: string | null;
  closingDate: string | null;
  status: string;
  bidCount: number;
  bids: Bid[];
}

export interface Contract {
  id: number;
  contractNumber: string;
  procurementId: number | null;
  tenderId: number | null;
  vendorId: number;
  vendorName: string;
  value: number;
  signedDate: string | null;
  startDate: string | null;
  endDate: string | null;
  status: string;
}

export interface Milestone {
  id: number;
  projectId: number;
  title: string;
  plannedDate: string | null;
  actualDate: string | null;
  status: string;
  budgetAmount: number | null;
  spentAmount: number | null;
  notes: string | null;
}

export interface Project {
  id: number;
  code: string;
  name: string;
  departmentId: number;
  departmentName: string;
  description: string | null;
  status: string;
  plannedStart: string | null;
  plannedEnd: string | null;
  actualStart: string | null;
  actualEnd: string | null;
  approvedBudget: number;
  currentExpenditure: number;
  budgetVariance: number;
  utilizationPercent: number;
  location: string | null;
  progressPercent: number;
  publicVisible: boolean;
  createdAt: string;
}

export interface ProjectDetail {
  project: Project;
  milestones: Milestone[];
  expenditures: Expenditure[];
}

export interface AuditCase {
  id: number;
  caseNumber: string;
  title: string;
  departmentId: number | null;
  departmentName: string | null;
  status: string;
  openedDate: string | null;
  closedDate: string | null;
  leadAuditor: string;
  summary: string | null;
  findingCount: number;
  createdAt: string;
}

export interface AuditFinding {
  id: number;
  auditCaseId: number;
  findingType: string;
  severity: string;
  description: string | null;
  recommendation: string | null;
  status: string;
  amountAtRisk: number | null;
  createdDate: string | null;
}

export interface AuditLog {
  id: number;
  actor: string;
  action: string;
  entityType: string;
  entityId: string | null;
  details: string | null;
  ipAddress: string | null;
  createdAt: string;
}

export interface AuditCaseDetail {
  auditCase: AuditCase;
  findings: AuditFinding[];
  history: AuditLog[];
}

export interface Alert {
  id: number;
  alertType: string;
  severity: string;
  status: string;
  score: number;
  expenditureId: number | null;
  vendorId: number | null;
  vendorName: string | null;
  projectId: number | null;
  projectName: string | null;
  modelVersion: string;
  explanation: string;
  factorsJson: string | null;
  detectedAt: string;
  reviewedBy: string | null;
  reviewedAt: string | null;
}

export interface Decision {
  id: number;
  decision: string;
  reviewer: string;
  comments: string | null;
  decidedAt: string;
}

export interface AlertDetail {
  alert: Alert;
  decisions: Decision[];
}

export interface DetectionResult {
  created: number;
  skipped: number;
  modelVersion: string;
  alerts: Alert[];
  note: string;
}

export interface ModelInfo {
  modelName: string;
  modelVersion: string;
  status: string;
  description: string;
  trainedAt: string;
  datasetReference: string;
}

export interface DepartmentSpend {
  departmentId: number;
  departmentName: string;
  budget: number;
  spent: number;
  utilizationPercent: number;
}

export interface CategorySpend {
  category: string;
  amount: number;
}

export interface MonthlySpend {
  month: string;
  amount: number;
}

export interface StatusCount {
  label: string;
  count: number;
}

export interface ExecutiveOverview {
  totalBudget: number;
  totalExpenditure: number;
  budgetUtilizationPercent: number;
  totalContractValue: number;
  totalPaid: number;
  openAlerts: number;
  criticalAlerts: number;
  openAuditCases: number;
  amountAtRisk: number;
  departmentCount: number;
  projectCount: number;
  vendorCount: number;
  fiscalYear: number;
  departmentSpending: DepartmentSpend[];
  categorySpending: CategorySpend[];
  monthlyTrend: MonthlySpend[];
  alertsByStatus: StatusCount[];
  alertsBySeverity: StatusCount[];
}

export interface DepartmentDetail {
  departmentId: number;
  departmentName: string;
  budget: number;
  spent: number;
  utilizationPercent: number;
  categories: CategorySpend[];
  monthlyTrend: MonthlySpend[];
}

export interface ForecastPoint {
  month: string;
  actual: number | null;
  forecast: number | null;
}

export interface BudgetForecast {
  modelVersion: string;
  points: ForecastPoint[];
  projectedYearEnd: number;
  explanation: string;
}

export interface PublicReport {
  id: number;
  title: string;
  reportType: string;
  period: string;
  summary: string;
  publishedAt: string;
  publishedBy: string;
  documentRef: string | null;
}

export interface PublicTender {
  tenderNumber: string;
  title: string;
  departmentName: string;
  estimatedValue: number;
  publishDate: string | null;
  closingDate: string | null;
  status: string;
}

export interface PublicOverview {
  fiscalYear: number;
  publishedBudget: number;
  publishedExpenditure: number;
  utilizationPercent: number;
  departmentCount: number;
  projectCount: number;
  activeTenders: number;
  departmentSpending: DepartmentSpend[];
  categorySpending: CategorySpend[];
  monthlyTrend: MonthlySpend[];
  projects: Project[];
  reports: PublicReport[];
  dataNote: string;
}
