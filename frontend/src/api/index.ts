import axios, { AxiosResponse } from 'axios';
import type {
  CreateReportRequest,
  UpdateReportRequest,
  ApprovalRequest,
  PaymentRequest,
  VerifyAttachmentRequest,
  ApiResponse,
  ExpenseReport,
  ReportDetailResponse,
  ReimbursementPolicy,
  StatsResponse,
  ExpenseAttachment,
  PaymentRecord
} from '../types';

const api = axios.create({
  baseURL: '/api',
  timeout: 30000,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const message = error.response?.data?.message || error.message || '请求失败';
    return Promise.reject(new Error(message));
  }
);

export const reportApi = {
  create: (data: CreateReportRequest): Promise<ApiResponse<ExpenseReport>> =>
    api.post('/expense/reports', data).then((r) => r.data),

  update: (id: number, data: UpdateReportRequest): Promise<ApiResponse<ExpenseReport>> =>
    api.put(`/expense/reports/${id}`, data).then((r) => r.data),

  submit: (id: number): Promise<ApiResponse<ExpenseReport>> =>
    api.post(`/expense/reports/${id}/submit`).then((r) => r.data),

  approve: (id: number, data: ApprovalRequest): Promise<ApiResponse<ExpenseReport>> =>
    api.put(`/expense/reports/${id}/approve`, data).then((r) => r.data),

  reject: (id: number, data: ApprovalRequest): Promise<ApiResponse<ExpenseReport>> =>
    api.put(`/expense/reports/${id}/reject`, data).then((r) => r.data),

  returnToEdit: (id: number, data: ApprovalRequest): Promise<ApiResponse<ExpenseReport>> =>
    api.put(`/expense/reports/${id}/return`, data).then((r) => r.data),

  batchApprove: (reportIds: number[], approverId: number): Promise<ApiResponse<void>> =>
    api.post('/expense/reports/batch-approve', { reportIds, approverId }).then((r) => r.data),

  getMyReports: (applicantId?: number): Promise<ApiResponse<ExpenseReport[]>> =>
    api.get('/expense/reports/mine', { params: { applicantId } }).then((r) => r.data),

  getPendingReviews: (): Promise<ApiResponse<ExpenseReport[]>> =>
    api.get('/expense/reports/pending').then((r) => r.data),

  getDetail: (id: number): Promise<ApiResponse<ReportDetailResponse>> =>
    api.get(`/expense/reports/${id}/detail`).then((r) => r.data),
};

export const attachmentApi = {
  upload: (reportId: number, segmentId?: number, fileType?: string, file: File): Promise<ApiResponse<ExpenseAttachment>> => {
    const formData = new FormData();
    formData.append('file', file);
    if (segmentId) formData.append('segmentId', segmentId.toString());
    if (fileType) formData.append('fileType', fileType);
    
    return api.post(`/expense/reports/${reportId}/attachments`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }).then((r) => r.data);
  },

  performOcr: (id: number): Promise<ApiResponse<ExpenseAttachment>> =>
    api.post(`/expense/attachments/${id}/ocr`).then((r) => r.data),

  verify: (id: number, data: VerifyAttachmentRequest): Promise<ApiResponse<ExpenseAttachment>> =>
    api.put(`/expense/attachments/${id}/verify`, data).then((r) => r.data),

  getByReport: (reportId: number): Promise<ApiResponse<ExpenseAttachment[]>> =>
    api.get(`/expense/reports/${reportId}/attachments`).then((r) => r.data),
};

export const policyApi = {
  getAll: (): Promise<ApiResponse<ReimbursementPolicy[]>> =>
    api.get('/expense/policies').then((r) => r.data),

  getByLevel: (level: string): Promise<ApiResponse<ReimbursementPolicy[]>> =>
    api.get(`/expense/policies/level/${level}`).then((r) => r.data),

  getLatest: (level: string, type: string): Promise<ApiResponse<ReimbursementPolicy>> =>
    api.get('/expense/policies/latest', { params: { level, type } }).then((r) => r.data),

  update: (id: number, data: Partial<ReimbursementPolicy>): Promise<ApiResponse<ReimbursementPolicy>> =>
    api.put(`/expense/policies/${id}`, data).then((r) => r.data),
};

export const paymentApi = {
  initiate: (reportId: number, data: PaymentRequest): Promise<ApiResponse<PaymentRecord>> =>
    api.post(`/expense/reports/${reportId}/payment`, data).then((r) => r.data),

  markPaid: (reportId: number): Promise<ApiResponse<PaymentRecord>> =>
    api.post(`/expense/reports/${reportId}/payment/mark-paid`).then((r) => r.data),

  getByReport: (reportId: number): Promise<ApiResponse<PaymentRecord>> =>
    api.get(`/expense/reports/${reportId}/payment`).then((r) => r.data),
};

export const statsApi = {
  getMonthly: (): Promise<ApiResponse<StatsResponse>> =>
    api.get('/expense/stats').then((r) => r.data),

  getByPeriod: (startDate?: string, endDate?: string): Promise<ApiResponse<StatsResponse>> =>
    api.get('/expense/stats/period', { params: { startDate, endDate } }).then((r) => r.data),

  exportExcel: (startDate?: string, endDate?: string): Promise<AxiosResponse<Blob>> =>
    api.get('/expense/stats/export', {
      params: { startDate, endDate },
      responseType: 'blob',
    }),
};

export default api;
