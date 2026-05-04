export enum ExpenseStatus {
  DRAFT = 'DRAFT',
  SUBMITTED = 'SUBMITTED',
  UNDER_REVIEW = 'UNDER_REVIEW',
  APPROVED = 'APPROVED',
  REJECTED = 'REJECTED',
  REIMBURSED = 'REIMBURSED'
}

export enum TransportType {
  FLIGHT = 'FLIGHT',
  TRAIN = 'TRAIN',
  BUS = 'BUS',
  TAXI = 'TAXI',
  SELF_DRIVE = 'SELF_DRIVE'
}

export enum FileType {
  RECEIPT = 'RECEIPT',
  TICKET = 'TICKET',
  INVOICE = 'INVOICE',
  OTHER = 'OTHER'
}

export enum AttachmentStatus {
  PENDING = 'PENDING',
  VERIFIED = 'VERIFIED',
  REJECTED = 'REJECTED'
}

export enum EmployeeLevel {
  STAFF = 'STAFF',
  MANAGER = 'MANAGER',
  DIRECTOR = 'DIRECTOR',
  VP = 'VP'
}

export enum ApprovalAction {
  APPROVE = 'APPROVE',
  REJECT = 'REJECT',
  RETURN = 'RETURN'
}

export enum PaymentMethod {
  BANK_TRANSFER = 'BANK_TRANSFER'
}

export enum PaymentStatus {
  PENDING = 'PENDING',
  PAID = 'PAID'
}

export interface ExpenseReport {
  id: number;
  title: string;
  applicantId: number;
  departmentId?: number;
  tripPurpose?: string;
  status: ExpenseStatus;
  totalAmount: number;
  currency: string;
  createdAt: string;
  submittedAt?: string;
}

export interface TripSegment {
  id?: number;
  reportId: number;
  departureCity?: string;
  arrivalCity?: string;
  departureDate?: string;
  returnDate?: string;
  transportType?: TransportType;
  transportAmount: number;
  accommodationAmount: number;
  mealAmount: number;
  otherAmount: number;
  remark?: string;
}

export interface TripSegmentRequest {
  id?: number;
  departureCity?: string;
  arrivalCity?: string;
  departureDate?: string;
  returnDate?: string;
  transportType?: TransportType;
  transportAmount?: number;
  accommodationAmount?: number;
  mealAmount?: number;
  otherAmount?: number;
  remark?: string;
}

export interface ExpenseAttachment {
  id: number;
  reportId: number;
  segmentId?: number;
  fileType?: FileType;
  fileName?: string;
  filePath?: string;
  fileHash?: string;
  ocrAmount?: number;
  verifiedAmount?: number;
  status: AttachmentStatus;
  createdAt: string;
  verifiedAt?: string;
}

export interface ReimbursementPolicy {
  id: number;
  transportType?: TransportType;
  employeeLevel?: EmployeeLevel;
  maxDailyAccommodation: number;
  maxDailyMeal: number;
  maxTransportAmount: number;
  perKmAllowance: number;
  effectiveDate?: string;
}

export interface ApprovalRecord {
  id: number;
  reportId: number;
  approverId: number;
  action?: ApprovalAction;
  comment?: string;
  actedAt: string;
}

export interface PaymentRecord {
  id: number;
  reportId: number;
  amount?: number;
  paymentMethod?: PaymentMethod;
  accountInfo?: string;
  status: PaymentStatus;
  paidAt?: string;
}

export interface CreateReportRequest {
  title: string;
  applicantId: number;
  departmentId?: number;
  tripPurpose?: string;
  segments?: TripSegmentRequest[];
  exceedReason?: string;
}

export interface UpdateReportRequest {
  title: string;
  tripPurpose?: string;
  segments?: TripSegmentRequest[];
  exceedReason?: string;
}

export interface ApprovalRequest {
  approverId: number;
  comment?: string;
}

export interface PaymentRequest {
  amount: number;
  paymentMethod?: PaymentMethod;
  accountInfo?: string;
}

export interface VerifyAttachmentRequest {
  verifiedAmount: number;
  comment?: string;
}

export interface ReportDetailResponse {
  report: ExpenseReport;
  segments: TripSegment[];
  attachments: ExpenseAttachment[];
  approvalRecords: ApprovalRecord[];
  paymentRecord?: PaymentRecord;
}

export interface StatsResponse {
  monthlyTotal: number;
  totalReports: number;
  averagePerEmployee: number;
  departmentBreakdown: Record<string, number>;
  exceedRate: number;
}

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  errorCode?: string;
  message?: string;
}
