export type UserRole = 'CLIENT' | 'BANK_AGENT' | 'ADMINISTRATOR';

export interface User {
  id: string;
  bankId?: number;
  username: string;
  email?: string;
  roles: UserRole[];
  firstName?: string;
  lastName?: string;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
}

export interface AuthState {
  user: User | null;
  token: string | null;
  refreshToken: string | null;
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (username: string, password: string) => Promise<void>;
  refreshSession: () => Promise<string>;
  restoreSession: () => Promise<void>;
  logout: () => void;
  setToken: (token: string, refreshToken?: string | null) => void;
}

export interface Account {
  id: number;
  accountNumber: string;
  ownerId: number;
  type: 'SAVINGS' | 'CHECKING' | 'INVESTMENT';
  balance: number;
  reservedAmount: number;
  availableBalance: number;
  currency: string;
  status: 'ACTIVE' | 'FROZEN' | 'CLOSED';
  openedAt: string;
  closedAt?: string;
}

export interface OpenAccountRequest {
  type: 'SAVINGS' | 'CHECKING' | 'INVESTMENT';
  currency: string;
  initialDeposit: number;
}

export interface BalanceResponse {
  balance: number;
  reservedAmount: number;
  availableBalance: number;
}

export interface LedgerEntry {
  id: number;
  accountId: number;
  amount: number;
  type: 'DEBIT' | 'CREDIT' | string;
  balanceAfter?: number;
  description?: string;
  reference?: string;
  createdAt: string;
}

export interface Reservation {
  id: number;
  reference: string;
  accountId: number;
  amount: number;
  currency: string;
  status: string;
  createdAt: string;
  expiresAt?: string;
}

export interface AccountStatusHistory {
  id: number;
  oldStatus?: string;
  newStatus: string;
  reason?: string;
  changedAt: string;
}

export interface Transfer {
  id: number;
  reference: string;
  sourceAccountId: number;
  targetAccountId: number;
  clientId: string;
  amount: number;
  currency: string;
  description?: string;
  type: 'INTERNAL_TRANSFER' | 'EXTERNAL_TRANSFER';
  status: 'PENDING' | 'AWAITING_APPROVAL' | 'VALIDATED' | 'REJECTED' | 'COMPLETED' | 'FAILED' | 'CANCELLED';
  createdAt: string;
  completedAt?: string;
}

export interface TransferHistory {
  id: number;
  previousStatus?: string;
  newStatus: string;
  reason?: string;
  changedAt: string;
}

export interface TransferValidation {
  id: number;
  checkType: string;
  passed: boolean;
  reason?: string;
  validatedAt?: string;
}

export interface TransferRequest {
  sourceAccountId: number;
  targetAccountId?: number;
  targetAccountNumber?: string;
  clientId: string;
  amount: number;
  currency: string;
  description?: string;
  type: 'INTERNAL_TRANSFER' | 'EXTERNAL_TRANSFER';
}

export interface Card {
  id: number;
  cardNumber: string;
  holderName: string;
  expiryDate: string;
  status: 'PENDING' | 'ACTIVE' | 'BLOCKED' | 'EXPIRED';
  dailyLimit: number;
  monthlyLimit: number;
  onlinePaymentEnabled: boolean;
  clientId: number;
  accountId: number;
  cardType: {
    id: number;
    name: string;
  };
}

export interface CardRequest {
  accountId: number;
  clientId: number;
  holderName: string;
  cardTypeId: number;
  expiryDate?: string;
  dailyLimit?: number;
  monthlyLimit?: number;
  onlinePaymentEnabled?: boolean;
}

export interface Payment {
  id: number;
  cardId: number;
  amount: number;
  currency: string;
  merchantName?: string;
  status: 'PENDING' | 'CONFIRMED' | 'CANCELLED';
  createdAt: string;
}

export interface PaymentRequest {
  cardId: number;
  amount: number;
  currency: string;
  merchantName?: string;
}

export interface CardStatusHistory {
  id: number;
  oldStatus?: string;
  newStatus?: string;
  reason?: string;
  changedAt?: string;
}

export interface LoanProduct {
  id: number;
  code: string;
  name: string;
  interestRate: number;
  minAmount: number;
  maxAmount: number;
  minDurationMonths: number;
  maxDurationMonths: number;
  active: boolean;
}

export interface LoanApplication {
  id: number;
  productId: number;
  productCode?: string;
  productName?: string;
  interestRate?: number;
  applicantId: number;
  accountId: number;
  requestedAmount: number;
  declaredMonthlyIncome?: number;
  durationMonths: number;
  purpose: string;
  monthlyPayment?: number;
  status: 'SUBMITTED' | 'INELIGIBLE' | 'UNDER_REVIEW' | 'APPROVED' | 'REJECTED' | 'WITHDRAWN';
  submittedAt: string;
  decidedAt?: string;
}

export interface LoanApplicationHistory {
  id: number;
  applicationId: number;
  previousStatus?: string;
  newStatus: string;
  message?: string;
  canReapply: boolean;
  changedAt: string;
}

export interface LoanInstallment {
  id: number;
  loanItemId: number;
  number: number;
  dueDate: string;
  amount: number;
  principalPart: number;
  interestPart: number;
  status: string;
  paidAt?: string;
}

export interface LoanItem {
  id: number;
  productId: number;
  applicationId: number;
  accountId: number;
  contractNumber: string;
  principal: number;
  interestRate: number;
  remainingBalance: number;
  startDate: string;
  endDate: string;
  status: string;
  totalInstallments: number;
  paidInstallments: number;
  pendingInstallments: number;
  lateInstallments: number;
}

export interface NotificationTemplate {
  id: string;
  code: string;
  notificationType: string;
  channel: string;
  language: string;
  subject: string;
  body: string;
  active: boolean;
  version?: number;
}

export interface AssistantInsightResponse {
  summary: string;
  answer: string;
  statistics: Array<{ label: string; value: number; unit: string }>;
  insights: Array<{ title: string; detail: string; tone: 'positive' | 'info' | 'attention' }>;
}

export interface AssistantChatTurn { role: 'user' | 'assistant'; content: string }
export interface AssistantChatContext {
  availableBalance: number | null;
  accountCount: number | null;
  activeAccountCount: number | null;
  openLoanApplications: number | null;
  unreadNotifications: number | null;
  currency: string;
  last30DayDebits: number | null;
  last30DayCredits: number | null;
}

export interface NotificationPreference {
  id?: string;
  notificationType: string;
  channel: string;
  enabled: boolean;
  explicit?: boolean;
  preferenceId?: string;
}

export interface SubmitLoanApplicationRequest {
  productId: number;
  accountId: number;
  requestedAmount: number;
  monthlyIncome: number;
  durationMonths: number;
  purpose: string;
}

export interface LoanSimulationRequest {
  productId: number;
  principal: number;
  durationMonths: number;
}

export interface LoanSimulationResponse {
  productId: number;
  productCode: string;
  productName: string;
  principal: number;
  interestRate: number;
  durationMonths: number;
  monthlyPayment: number;
  totalPayment: number;
  totalInterest: number;
  schedule: Array<{
    installmentNumber: number;
    dueDate: string;
    principal: number;
    interest: number;
    payment: number;
    remainingBalance: number;
  }>;
}

export interface KycRequest {
  id: string;
  userId: string;
  status: 'PENDING' | 'UNDER_REVIEW' | 'VERIFIED' | 'REJECTED';
  documents?: Array<{
    type: string;
    fileName: string;
    storagePath: string;
    uploadedAt: string;
  }>;
  submittedAt?: string;
  reviewedAt?: string;
  reviewerId?: string;
  rejectionReason?: string;
}

export interface KycCreateRequest {
  userId: string;
}

export interface KycDocumentRequest {
  type: string;
  fileName: string;
  storagePath: string;
}

export interface Notification {
  id: string;
  userId: string;
  type: 'ACCOUNT' | 'TRANSACTION' | 'CARD' | 'LOAN' | 'KYC' | 'SECURITY' | 'SYSTEM';
  title: string;
  message: string;
  status: 'UNREAD' | 'READ' | 'ARCHIVED';
  createdAt: string;
  readAt?: string;
  data?: Record<string, unknown>;
}

export interface ApiError {
  message: string;
  status: number;
  errors?: Record<string, string[]>;
}
