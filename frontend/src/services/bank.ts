import { api } from './api';
import type {
  Account,
  OpenAccountRequest,
  BalanceResponse,
  LedgerEntry,
  Transfer,
  TransferRequest,
  Card,
  CardRequest,
  Payment,
  PaymentRequest,
  LoanProduct,
  LoanApplication,
  SubmitLoanApplicationRequest,
  LoanSimulationRequest,
  LoanSimulationResponse,
  KycRequest,
  KycCreateRequest,
  KycDocumentRequest,
  Notification,
  PageResponse,
  Reservation,
  AccountStatusHistory,
  TransferHistory,
  TransferValidation,
  CardStatusHistory,
  LoanApplicationHistory,
  LoanInstallment,
  NotificationPreference,
  LoanItem,
  NotificationTemplate,
  AssistantInsightResponse,
} from '@/types';

export const accountsApi = {
  list: (params?: { ownerId?: number; status?: string; type?: string; page?: number; size?: number }) =>
    api.get<{ content: Account[]; totalElements: number }>('/api/accounts', { params }).then((r) => r.data),
  mine: () => api.get<Account[]>('/api/accounts/me').then((r) => r.data),
  get: (id: number) => api.get<Account>(`/api/accounts/${id}`).then((r) => r.data),
  open: (data: OpenAccountRequest) => api.post<Account>('/api/accounts', data).then((r) => r.data),
  update: (id: number, data: { type?: string }) => api.put<Account>(`/api/accounts/${id}`, data).then((r) => r.data),
  close: (id: number, reason?: string) =>
    api.delete<Account>(`/api/accounts/${id}`, { params: { reason } }).then((r) => r.data),
  byNumber: (accountNumber: string) => api.get<Account>(`/api/accounts/number/${encodeURIComponent(accountNumber)}`).then((r) => r.data),
  search: (params?: { ownerId?: number; status?: string; type?: string; page?: number; size?: number }) => api.get<PageResponse<Account>>('/api/accounts', { params }).then((r) => r.data),
  balance: (id: number) => api.get<BalanceResponse>(`/api/accounts/${id}/balance`).then((r) => r.data),
  ledger: (id: number, params?: { from?: string; to?: string; page?: number; size?: number }) =>
    api.get<{ content: LedgerEntry[]; totalElements: number }>(`/api/accounts/${id}/ledger`, { params }).then((r) => r.data),
  reservations: (id: number, params?: { page?: number; size?: number }) => api.get<PageResponse<Reservation>>(`/api/accounts/${id}/reservations`, { params }).then((r) => r.data),
  statusHistory: (id: number) => api.get<AccountStatusHistory[]>(`/api/accounts/${id}/status-history`).then((r) => r.data),
  checkFunds: (id: number, amount: number) => api.get<{ accountId: number; currency: string; requestedAmount: number; availableBalance: number; accountActive: boolean; sufficient: boolean }>(`/api/accounts/${id}/check-funds`, { params: { amount } }).then((r) => r.data),
  validate: (id: number) => api.get<{ accountId: number; status: string; valid: boolean }>(`/api/accounts/${id}/validate`).then((r) => r.data),
  debit: (id: number, data: { amount: number; reference: string; currency?: string }) =>
    api.post(`/api/accounts/${id}/debit`, data).then((r) => r.data),
  credit: (id: number, data: { amount: number; reference: string; currency?: string }) =>
    api.post(`/api/accounts/${id}/credit`, data).then((r) => r.data),
  reserve: (id: number, data: { amount: number; reference: string; currency?: string; ttlMinutes?: number }) =>
    api.post(`/api/accounts/${id}/reserve`, data).then((r) => r.data),
  freeze: (id: number, reason: string) =>
    api.post(`/api/accounts/${id}/freeze`, { reason }).then((r) => r.data),
  unfreeze: (id: number, reason: string) =>
    api.post(`/api/accounts/${id}/unfreeze`, { reason }).then((r) => r.data),
  captureReservation: (reference: string) => api.post(`/api/reservations/${encodeURIComponent(reference)}/capture`).then((r) => r.data),
  releaseReservation: (reference: string) => api.post(`/api/reservations/${encodeURIComponent(reference)}/release`).then((r) => r.data),
};

export const transfersApi = {
  list: (params?: { clientId?: string; status?: string; accountId?: number }) =>
    api.get<Transfer[]>('/api/transactions', { params }).then((r) => r.data),
  get: (id: number) => api.get<Transfer>(`/api/transactions/${id}`).then((r) => r.data),
  byReference: (reference: string) => api.get<Transfer>(`/api/transactions/reference/${encodeURIComponent(reference)}`).then((r) => r.data),
  create: (data: TransferRequest, idempotencyKey?: string) => api.post<Transfer>('/api/transactions', data, { headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : undefined }).then((r) => r.data),
  update: (id: number, data: TransferRequest) => api.put<Transfer>(`/api/transactions/${id}`, data).then((r) => r.data),
  remove: (id: number) => api.delete(`/api/transactions/${id}`),
  history: (id: number) => api.get<TransferHistory[]>(`/api/transactions/${id}/history`).then((r) => r.data),
  validations: (id: number) => api.get<TransferValidation[]>(`/api/transactions/${id}/validations`).then((r) => r.data),
  validate: (id: number) => api.post<Transfer>(`/api/transactions/${id}/validate`).then((r) => r.data),
  execute: (id: number) => api.post<Transfer>(`/api/transactions/${id}/execute`).then((r) => r.data),
  approveHighValue: (id: number) => api.post<Transfer>(`/api/transactions/${id}/approve`).then((r) => r.data),
  cancel: (id: number, reason?: string) =>
    api.post<Transfer>(`/api/transactions/${id}/cancel`, { reason }).then((r) => r.data),
};

export const cardsApi = {
  list: () => api.get<Card[]>('/api/cards').then((r) => r.data),
  forClient: (clientId: number) => api.get<Card[]>(`/api/cards/client/${clientId}`).then((r) => r.data),
  get: (id: number) => api.get<Card>(`/api/cards/${id}`).then((r) => r.data),
  history: (id: number) => api.get<CardStatusHistory[]>(`/api/cards/${id}/history`).then((r) => r.data),
  create: (data: CardRequest) => api.post<Card>('/api/cards', data).then((r) => r.data),
  activate: (id: number) => api.patch<Card>(`/api/cards/${id}/activate`).then((r) => r.data),
  block: (id: number, reason: string) => api.patch<Card>(`/api/cards/${id}/block`, { reason }).then((r) => r.data),
  unblock: (id: number) => api.patch<Card>(`/api/cards/${id}/unblock`).then((r) => r.data),
  limits: (id: number, data: { dailyLimit: number; monthlyLimit: number }) =>
    api.patch<Card>(`/api/cards/${id}/limits`, data).then((r) => r.data),
  remove: (id: number) => api.delete(`/api/cards/${id}`),
};

export const paymentsApi = {
  list: () => api.get<Payment[]>('/api/payments').then((r) => r.data),
  get: (id: number) => api.get<Payment>(`/api/payments/${id}`).then((r) => r.data),
  forCard: (cardId: number) => api.get<Payment[]>(`/api/payments/card/${cardId}`).then((r) => r.data),
  create: (data: PaymentRequest) => api.post<Payment>('/api/payments', data).then((r) => r.data),
  confirm: (id: number) => api.patch<Payment>(`/api/payments/${id}/confirm`).then((r) => r.data),
  cancel: (id: number) => api.patch<Payment>(`/api/payments/${id}/cancel`).then((r) => r.data),
  remove: (id: number) => api.delete(`/api/payments/${id}`),
};

export const loansApi = {
  products: () => api.get<LoanProduct[]>('/api/loans/products/active').then((r) => r.data),
  allProducts: () => api.get<PageResponse<LoanProduct>>('/api/loans/products', { params: { size: 100 } }).then((r) => r.data),
  createProduct: (data: Omit<LoanProduct, 'id'>) => api.post<LoanProduct>('/api/loans/products', data).then((r) => r.data),
  updateProduct: (id: number, data: Omit<LoanProduct, 'id'>) => api.put<LoanProduct>(`/api/loans/products/${id}`, data).then((r) => r.data),
  activateProduct: (id: number) => api.patch<LoanProduct>(`/api/loans/products/${id}/activate`).then((r) => r.data),
  deactivateProduct: (id: number) => api.patch<LoanProduct>(`/api/loans/products/${id}/deactivate`).then((r) => r.data),
  deleteProduct: (id: number) => api.delete(`/api/loans/products/${id}`),
  product: (id: number) => api.get<LoanProduct>(`/api/loans/products/${id}`).then((r) => r.data),
  productByCode: (code: string) => api.get<LoanProduct>(`/api/loans/products/code/${encodeURIComponent(code)}`).then((r) => r.data),
  simulate: (data: LoanSimulationRequest) =>
    api.post<LoanSimulationResponse>('/api/loans/simulation', data).then((r) => r.data),
  applications: () => api.get<PageResponse<LoanApplication>>('/api/loans/applications/my').then((r) => r.data),
  allApplications: (status?: string) => api.get<PageResponse<LoanApplication>>('/api/loans/applications', { params: { status, size: 100 } }).then((r) => r.data),
  startReview: (id: number) => api.patch<LoanApplication>(`/api/loans/applications/${id}/review`).then((r) => r.data),
  decide: (id: number, approved: boolean, comment?: string) => api.post(`/api/loans/applications/${id}/decision`, { approved, comment }).then((r) => r.data),
  apply: (data: SubmitLoanApplicationRequest) =>
    api.post<LoanApplication>('/api/loans/applications', data).then((r) => r.data),
  application: (id: number) => api.get<LoanApplication>(`/api/loans/applications/${id}`).then((r) => r.data),
  applicationHistory: (id: number) => api.get<LoanApplicationHistory[]>(`/api/loans/applications/${id}/history`).then((r) => r.data),
  applicationDecision: (id: number) => api.get<Record<string, unknown>>(`/api/loans/applications/${id}/decision`).then((r) => r.data),
  withdraw: (id: number) => api.patch<LoanApplication>(`/api/loans/applications/${id}/withdraw`).then((r) => r.data),
  reapply: (data: { previousApplicationId: number; requestedAmount: number; monthlyIncome: number; durationMonths: number; purpose: string }) => api.post<LoanApplication>('/api/loans/applications/reapply', data).then((r) => r.data),
  installments: (loanItemId: number) => api.get<LoanInstallment[]>(`/api/loans/items/${loanItemId}/installments`).then((r) => r.data),
  registerPayment: (loanItemId: number, amount: number) => api.post(`/api/loans/items/${loanItemId}/payments`, { amount }).then((r) => r.data),
  itemsByAccount: (accountId: number, params?: { page?: number; size?: number }) => api.get<PageResponse<LoanItem>>(`/api/loans/items/account/${accountId}`, { params }).then((r) => r.data),
  item: (id: number) => api.get<LoanItem>(`/api/loans/items/${id}`).then((r) => r.data),
  adminStatus: () => api.get<Record<string, unknown>>('/api/loans/admin/status').then((r) => r.data),
  detectLateInstallments: () => api.post<Record<string, unknown>>('/api/loans/admin/detect-late-installments').then((r) => r.data),
  retryOutbox: () => api.post<Record<string, unknown>>('/api/loans/admin/retry-outbox').then((r) => r.data),
};

export const kycApi = {
  list: (status?: string) => api.get<KycRequest[]>('/api/kyc/requests', { params: { status } }).then((r) => r.data),
  get: (id: string) => api.get<KycRequest>(`/api/kyc/requests/${id}`).then((r) => r.data),
  getMine: () => api.get<KycRequest>('/api/kyc/requests/my').then((r) => r.data),
  status: (userId: string) => api.get<{ userId: string; status: string }>(`/api/kyc/users/${userId}/status`).then((r) => r.data),
  create: (data: KycCreateRequest) => api.post<KycRequest>('/api/kyc/requests', data).then((r) => r.data),
  addDocument: (id: string, data: KycDocumentRequest) =>
    api.post<KycRequest>(`/api/kyc/requests/${id}/documents`, data).then((r) => r.data),
  uploadDocument: (id: string, type: string, file: File) => {
    const form = new FormData();
    form.append('type', type);
    form.append('file', file);
    // Let the browser set the multipart boundary; setting this header manually can
    // cause Spring to receive a multipart request without its boundary parameter.
    return api.post<KycRequest>(`/api/kyc/requests/${id}/documents/upload`, form).then((r) => r.data);
  },
  downloadDocument: (id: string, index: number) => api.get<Blob>(`/api/kyc/requests/${id}/documents/${index}/download`, { responseType: 'blob' }).then((r) => r.data),
  submit: (id: string) => api.put<KycRequest>(`/api/kyc/requests/${id}/submit`).then((r) => r.data),
  startAgentReview: (id: string) => api.put<KycRequest>(`/api/kyc/requests/${id}/review`).then((r) => r.data),
  approve: (id: string, reviewerId: string) => api.put<KycRequest>(`/api/kyc/requests/${id}/approve`, null, { params: { reviewerId } }).then((r) => r.data),
  reject: (id: string, reviewerId: string, reason: string) => api.put<KycRequest>(`/api/kyc/requests/${id}/reject`, { reason }, { params: { reviewerId } }).then((r) => r.data),
  remove: (id: string) => api.delete(`/api/kyc/requests/${id}`),
};

export const cardTypesApi = {
  list: () => api.get<Array<{ id: number; name: string; annualFee: number; defaultDailyLimit: number; defaultMonthlyLimit: number }>>('/api/card-types').then((r) => r.data),
  create: (data: { name: string; annualFee: number; defaultDailyLimit: number; defaultMonthlyLimit: number }) => api.post('/api/card-types', data).then((r) => r.data),
  update: (id: number, data: { name: string; annualFee: number; defaultDailyLimit: number; defaultMonthlyLimit: number }) => api.put(`/api/card-types/${id}`, data).then((r) => r.data),
  delete: (id: number) => api.delete(`/api/card-types/${id}`),
};

export const notificationAdminApi = {
  status: () => api.get<Record<string, unknown>>('/api/notifications/admin/status').then((r) => r.data),
  stats: () => api.get<Record<string, unknown>>('/api/notifications/admin/stats').then((r) => r.data),
  retry: () => api.post<Record<string, unknown>>('/api/notifications/admin/retry-deliveries').then((r) => r.data),
  delivery: (id: string) => api.get<Record<string, unknown>>(`/api/notifications/admin/deliveries/${id}`).then((r) => r.data),
  requeueDelivery: (id: string) => api.post<Record<string, unknown>>(`/api/notifications/admin/deliveries/${id}/requeue`).then((r) => r.data),
  markDeliveryComplete: (id: string) => api.post<Record<string, unknown>>(`/api/notifications/admin/deliveries/${id}/delivered`).then((r) => r.data),
};

export type BankingAlert = {
  id: string; sourceEventId?: string; sourceService: string; category: string; title: string; description: string;
  severity: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'; status: 'OPEN' | 'ACKNOWLEDGED' | 'RESOLVED';
  accountId?: number; clientUserId?: string; assignedTo?: string; resolutionNote?: string;
  createdAt: string; acknowledgedAt?: string; resolvedAt?: string; escalatedAt?: string;
};
export type BankingAlertPage = { content: BankingAlert[]; totalElements: number; totalPages: number; number: number };
export type BankingAlertStats = { total: number; byStatus: Record<string, number>; bySeverity: Record<string, number> };
export const alertsApi = {
  list: (params?: { status?: string; severity?: string; page?: number; size?: number }) =>
    api.get<BankingAlertPage>('/api/alerts', { params }).then((r) => r.data),
  stats: () => api.get<BankingAlertStats>('/api/alerts/stats').then((r) => r.data),
  get: (id: string) => api.get<BankingAlert>(`/api/alerts/${id}`).then((r) => r.data),
  create: (data: { category: string; title: string; description: string; severity: string; accountId?: number; clientUserId?: string }) => api.post<BankingAlert>('/api/alerts', data).then((r) => r.data),
  update: (id: string, data: { category: string; title: string; description: string; severity: string; accountId?: number; clientUserId?: string }) => api.put<BankingAlert>(`/api/alerts/${id}`, data).then((r) => r.data),
  remove: (id: string) => api.delete(`/api/alerts/${id}`),
  acknowledge: (id: string) => api.patch<BankingAlert>(`/api/alerts/${id}/acknowledge`).then((r) => r.data),
  resolve: (id: string, note: string) => api.patch<BankingAlert>(`/api/alerts/${id}/resolve`, { note }).then((r) => r.data),
  reopen: (id: string) => api.patch<BankingAlert>(`/api/alerts/${id}/reopen`).then((r) => r.data),
};

export const notificationsApi = {
  mine: (params?: { unreadOnly?: boolean; type?: string; page?: number; size?: number }) =>
    api.get<{ content: Notification[]; totalElements: number }>('/api/notifications/my', { params }).then((r) => r.data),
  unreadCount: () => api.get<{ unreadCount: number }>('/api/notifications/my/unread-count').then((r) => r.data),
  markAsRead: (id: string) => api.patch<Notification>(`/api/notifications/${id}/read`).then((r) => r.data),
  markAllRead: () => api.patch('/api/notifications/my/read-all').then((r) => r.data),
  preferences: () => api.get<NotificationPreference[]>('/api/notifications/preferences').then((r) => r.data),
  effectivePreferences: () => api.get<NotificationPreference[]>('/api/notifications/preferences/effective').then((r) => r.data),
  savePreference: (notificationType: string, channel: string, enabled: boolean) => api.post<NotificationPreference>('/api/notifications/preferences', { notificationType, channel, enabled }).then((r) => r.data),
  updatePreference: (id: string, enabled: boolean) => api.put<NotificationPreference>(`/api/notifications/preferences/${id}`, { enabled }).then((r) => r.data),
  deletePreference: (id: string) => api.delete(`/api/notifications/preferences/${id}`),
  deliveries: (id: string) => api.get<Array<Record<string, unknown>>>(`/api/notifications/${id}/deliveries`).then((r) => r.data),
  send: (data: { userId: string; type: string; priority: string; templateCode: string; language?: string; variables?: Record<string, unknown>; email?: string; phoneNumber?: string }) => api.post('/api/notifications', data).then((r) => r.data),
};

export const notificationTemplatesApi = {
  list: (params?: { type?: string; active?: boolean; size?: number }) => api.get<PageResponse<NotificationTemplate>>('/api/notifications/templates', { params }).then((r) => r.data),
  byCode: (code: string) => api.get<NotificationTemplate[]>(`/api/notifications/templates/code/${encodeURIComponent(code)}`).then((r) => r.data),
  create: (data: Pick<NotificationTemplate, 'code' | 'notificationType' | 'channel' | 'subject' | 'body' | 'language' | 'active'>) => api.post<NotificationTemplate>('/api/notifications/templates', data).then((r) => r.data),
  update: (id: string, data: Pick<NotificationTemplate, 'subject' | 'body'>) => api.put<NotificationTemplate>(`/api/notifications/templates/${id}`, data).then((r) => r.data),
  preview: (id: string, variables: Record<string, unknown>) => api.post<{ subject?: string; body?: string }>(`/api/notifications/templates/${id}/preview`, variables).then((r) => r.data),
  activate: (id: string) => api.patch<NotificationTemplate>(`/api/notifications/templates/${id}/activate`).then((r) => r.data),
  deactivate: (id: string) => api.patch<NotificationTemplate>(`/api/notifications/templates/${id}/deactivate`).then((r) => r.data),
  remove: (id: string) => api.delete(`/api/notifications/templates/${id}`),
};

export const assistantApi = {
  chat: (payload: { message: string; history: import('@/types').AssistantChatTurn[]; context: import('@/types').AssistantChatContext | null }) =>
    api.post<{ message: string }>('/api/assistant/chat', payload).then((r) => r.data),
  insights: (snapshot: { availableBalance: number; accountCount: number; activeAccountCount: number; openLoanApplications: number; unreadNotifications: number; currency: string; last30DayDebits: number; last30DayCredits: number; question?: string }) =>
    api.post<AssistantInsightResponse>('/api/assistant/insights', snapshot).then((r) => r.data),
};

export const ping = () => api.get('/api/users/ping').then((r) => r.data);
