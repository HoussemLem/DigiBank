import {
  ArrowLeftRight, Bell, CreditCard, Landmark, Mail, MessageSquare, Settings,
  ShieldExclamationPoint, Siren, Smartphone, User,
} from 'lucide-react';

export const NOTIFICATION_TYPES = ['TRANSACTION', 'PAYMENT', 'LOAN', 'ACCOUNT', 'SECURITY', 'FRAUD', 'SYSTEM'];
export const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
export const NOTIFICATION_STATUSES = ['PENDING', 'PROCESSING', 'COMPLETED', 'PARTIALLY_FAILED', 'FAILED'];
export const CHANNELS = ['IN_APP', 'EMAIL', 'SMS', 'PUSH'];
export const DELIVERY_STATUSES = ['PENDING', 'SENT', 'DELIVERED', 'FAILED'];
export const LANGUAGES = ['fr', 'en'];

export const TYPE_ICONS = {
  TRANSACTION: ArrowLeftRight,
  PAYMENT: CreditCard,
  LOAN: Landmark,
  ACCOUNT: User,
  SECURITY: ShieldExclamationPoint,
  FRAUD: Siren,
  SYSTEM: Settings,
};

export const CHANNEL_ICONS = { IN_APP: Bell, EMAIL: Mail, SMS: MessageSquare, PUSH: Smartphone };
export const CHANNEL_LABELS = { IN_APP: 'In-app', EMAIL: 'Email', SMS: 'SMS', PUSH: 'Push' };

/** Tone used by <Pill>: neutral | info | success | warning | danger. */
export const STATUS_TONES = {
  PENDING: 'neutral',
  PROCESSING: 'info',
  COMPLETED: 'success',
  PARTIALLY_FAILED: 'warning',
  FAILED: 'danger',
  SENT: 'info',
  DELIVERED: 'success',
};
export const PRIORITY_TONES = { LOW: 'neutral', MEDIUM: 'info', HIGH: 'warning', CRITICAL: 'danger' };

export const DEMO_USERS = {
  client: { role: 'client', label: 'Client', username: 'client1', description: 'Inbox and preferences' },
  agent: { role: 'agent', label: 'Bank agent', username: 'agent1', description: 'Sends notifications, reads templates' },
  admin: { role: 'admin', label: 'Administrator', username: 'admin1', description: 'Templates, deliveries, stats' },
};

/** Ready-made requests for the Send page. {{clientEmail}} is replaced by the client's email claim. */
export const SEND_PRESETS = [
  {
    id: 'loan',
    label: 'Loan approved',
    hint: 'Template LOAN_APPROVED · HIGH',
    form: {
      type: 'LOAN', priority: 'HIGH', mode: 'template', templateCode: 'LOAN_APPROVED', language: 'fr',
      variables: [['contractNumber', 'CTR-2026-0042'], ['amount', '15 000,00 TND'], ['reference', 'LOAN-2026-0042']],
      sourceService: 'loan-credit-service',
    },
  },
  {
    id: 'payment',
    label: 'Payment success',
    hint: 'Template PAYMENT_SUCCESS · MEDIUM',
    form: {
      type: 'PAYMENT', priority: 'MEDIUM', mode: 'template', templateCode: 'PAYMENT_SUCCESS', language: 'fr',
      variables: [['amount', '89,90 TND'], ['merchant', 'Monoprix Lac 2']],
      sourceService: 'card-payment-service',
    },
  },
  {
    id: 'fraud',
    label: 'Fraud alert',
    hint: 'CRITICAL · ignores opt-outs',
    form: {
      type: 'FRAUD', priority: 'CRITICAL', mode: 'template', templateCode: 'FRAUD_SUSPECTED', language: 'fr',
      variables: [['amount', '2 400,00 TND']],
      sourceService: 'ai-assistant-service', phoneNumber: '+21620123456', deviceToken: 'demo-device-token-0001',
    },
  },
  {
    id: 'login',
    label: 'New device login',
    hint: 'Template NEW_DEVICE_LOGIN · HIGH',
    form: {
      type: 'SECURITY', priority: 'HIGH', mode: 'template', templateCode: 'NEW_DEVICE_LOGIN', language: 'fr',
      variables: [['device', 'Chrome · Windows'], ['date', '03/12/2026 14:05']],
      sourceService: 'user-service',
    },
  },
  {
    id: 'free',
    label: 'Free text',
    hint: 'No template · LOW',
    form: {
      type: 'SYSTEM', priority: 'LOW', mode: 'text', title: 'Maintenance planifiée',
      message: 'DigiBank sera indisponible dimanche de 02:00 à 04:00 pour maintenance.', sourceService: 'test-console',
    },
  },
  {
    id: 'invalid',
    label: 'Validation error',
    hint: 'Bad phone + email · 400',
    form: {
      type: 'SYSTEM', priority: 'LOW', mode: 'text', title: 'Test de validation',
      message: 'Le service doit refuser cette requête avec des erreurs par champ.',
      sourceService: 'test-console', phoneNumber: '123', email: 'not-an-email',
    },
  },
  {
    id: 'failure',
    label: 'Delivery failure',
    hint: 'Email + push rejected · partially failed',
    form: {
      type: 'SECURITY', priority: 'CRITICAL', mode: 'text', title: 'Test échec de livraison',
      message: 'L’email (domaine sans point) et le jeton push (trop court) sont refusés par les fournisseurs.',
      sourceService: 'test-console', email: 'client1@localhost', deviceToken: 'bad',
    },
  },
];

export function formatDateTime(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return String(value);
  return date.toLocaleString(undefined, {
    day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit', second: '2-digit',
  });
}

export function timeAgo(value) {
  if (!value) return '';
  const seconds = Math.round((Date.now() - new Date(value).getTime()) / 1000);
  if (Number.isNaN(seconds)) return '';
  if (seconds < 5) return 'just now';
  if (seconds < 60) return `${seconds}s ago`;
  if (seconds < 3600) return `${Math.floor(seconds / 60)} min ago`;
  if (seconds < 86400) return `${Math.floor(seconds / 3600)} h ago`;
  return `${Math.floor(seconds / 86400)} d ago`;
}

export const humanize = (value) => (value ? value.replaceAll('_', ' ').toLowerCase() : '');
export const newEventId = () => `ui-${crypto.randomUUID().slice(0, 8)}`;
