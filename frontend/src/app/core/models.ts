export type FinancialType = 'INCOME' | 'EXPENSE';
export type TransactionStatus = 'CONFIRMED' | 'PENDING';

export interface User {
  id: string;
  name: string;
  email: string;
  currency: string;
  locale: string;
  theme: 'dark' | 'light';
  emergencyFundMonths: number;
  emergencyFundSaved: number;
  createdAt?: string;
}

export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface Account {
  id: string;
  name: string;
  type: 'CHECKING' | 'SAVINGS' | 'CASH' | 'DIGITAL_WALLET' | 'OTHER';
  initialBalance: number;
  currentBalance: number;
  color: string;
  icon?: string;
  archived: boolean;
}

export interface Category {
  id: string;
  name: string;
  type: FinancialType;
  color: string;
  icon?: string;
  essential: boolean;
  archived: boolean;
  system: boolean;
}

export interface Transaction {
  id: string;
  description: string;
  amount: number;
  type: FinancialType;
  date: string;
  status: TransactionStatus;
  notes?: string;
  accountId: string;
  accountName: string;
  categoryId?: string;
  categoryName?: string;
  categoryColor?: string;
  categoryIcon?: string;
  createdAt?: string;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface Budget {
  id: string;
  categoryId: string;
  categoryName: string;
  categoryColor: string;
  categoryIcon?: string;
  referenceMonth: string;
  limitAmount: number;
  usedAmount: number;
  availableAmount: number;
  usagePercentage: number;
  alertLevel: 'OK' | 'ATTENTION' | 'WARNING' | 'OVER';
  alertsTriggered: number[];
  alert50: boolean;
  alert80: boolean;
  alert100: boolean;
}

export interface Goal {
  id: string;
  name: string;
  description?: string;
  targetAmount: number;
  savedAmount: number;
  remainingAmount: number;
  progressPercentage: number;
  monthlyRequired: number;
  deadline?: string;
  status: 'ACTIVE' | 'COMPLETED' | 'CANCELLED';
}

export interface Subscription {
  id: string;
  name: string;
  amount: number;
  frequency: 'WEEKLY' | 'MONTHLY' | 'YEARLY';
  billingDay: number;
  categoryId?: string;
  categoryName?: string;
  accountId?: string;
  accountName?: string;
  status: 'ACTIVE' | 'CANCELLED';
  monthlyCost: number;
  annualCost: number;
  nextBillingDate: string;
}

export interface DebtPayment {
  id: string;
  amount: number;
  paidAt: string;
  note?: string;
}

export interface Debt {
  id: string;
  name: string;
  creditor?: string;
  originalAmount: number;
  outstandingAmount: number;
  paidAmount: number;
  interestRate: number;
  installments: number;
  installmentAmount?: number;
  dueDate?: string;
  status: 'ACTIVE' | 'PAID';
  payments: DebtPayment[];
}

export interface DebtSummary {
  totalOriginal: number;
  totalOutstanding: number;
  totalPaid: number;
  monthlyCommitment: number;
  activeDebts: number;
  debts: Debt[];
}

export interface DebtSimulation {
  feasible: boolean;
  months: number;
  totalPaid: number;
  totalInterest: number;
  monthlyPayment: number;
  message: string;
}

export interface MonthlyPoint {
  key: string;
  label: string;
  income: number;
  expense: number;
  balance: number;
}

export interface CategorySlice {
  categoryId?: string;
  name: string;
  color: string;
  icon?: string;
  total: number;
  percentage: number;
}

export interface Dashboard {
  periodLabel: string;
  from: string;
  to: string;
  totals: {
    totalBalance: number;
    balanceChangePercentage: number;
    monthIncome: number;
    incomeChangePercentage: number;
    monthExpense: number;
    expenseChangePercentage: number;
    monthResult: number;
    resultChangePercentage: number;
    committedPercentage: number;
    savingsPercentage: number;
  };
  evolution: MonthlyPoint[];
  expensesByCategory: CategorySlice[];
  recentTransactions: Transaction[];
  goals: Goal[];
  budgetAlerts: Budget[];
  assistantSuggestion: string;
}

export interface Asset {
  id: string;
  name: string;
  type: string;
  value: number;
  notes?: string;
}

export interface NetWorth {
  cashAndAccounts: number;
  otherAssets: number;
  totalAssets: number;
  otherLiabilities: number;
  debts: number;
  totalLiabilities: number;
  netWorth: number;
  assets: Asset[];
  liabilities: Asset[];
}

export interface EmergencyFund {
  monthlyEssentialAverage: number;
  desiredMonths: number;
  targetAmount: number;
  savedAmount: number;
  remainingAmount: number;
  progressPercentage: number;
  monthsCovered: number;
  essentialCategories: CategorySlice[];
}

export interface PurchaseSimulation {
  planId?: string;
  name: string;
  amount: number;
  installments: number;
  installmentAmount: number;
  monthlyIncome: number;
  impactPercentage: number;
  monthsToSave: number;
  targetDate?: string;
  feasible: boolean;
  message: string;
}

export interface JournalEntry {
  id: string;
  transactionId?: string;
  transactionDescription?: string;
  reason?: string;
  planned: boolean;
  notes?: string;
  createdAt: string;
}

export interface JournalAnalysis {
  plannedCount: number;
  unplannedCount: number;
  plannedAmount: number;
  unplannedAmount: number;
}

export interface CategoryReportRow {
  categoryId?: string;
  name: string;
  color: string;
  icon?: string;
  total: number;
  percentage: number;
  count: number;
}

export interface MonthlyReport {
  month: string;
  label: string;
  income: number;
  expense: number;
  result: number;
  savingsRate: number;
  transactionCount: number;
  previousIncome: number;
  previousExpense: number;
  incomeChangePercentage: number;
  expenseChangePercentage: number;
  categories: CategoryReportRow[];
}

export interface Conversation {
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string;
  messageCount: number;
}

export interface ChatMessage {
  id: string;
  role: 'USER' | 'ASSISTANT';
  content: string;
  toolsUsed: string[];
  createdAt: string;
}

export interface ConversationDetail {
  id: string;
  title: string;
  createdAt: string;
  updatedAt: string;
  messages: ChatMessage[];
}

export interface ChatExchange {
  userMessage: ChatMessage;
  assistantMessage: ChatMessage;
}

export interface AssistantReply {
  content: string;
  toolsUsed: string[];
  periodLabel: string;
}

export interface ClassificationSuggestion {
  type: FinancialType;
  categoryId?: string;
  categoryName: string;
  description: string;
  amount?: number;
  confidence: number;
  explanation: string;
}
