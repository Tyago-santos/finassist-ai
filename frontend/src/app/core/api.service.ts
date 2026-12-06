import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Account, Asset, AssistantReply, Budget, Category, CategorySlice, ChatExchange, ClassificationSuggestion,
  Conversation, ConversationDetail, Dashboard, Debt, DebtSimulation, DebtSummary, EmergencyFund, Goal,
  JournalAnalysis, JournalEntry, MonthlyReport, NetWorth, PageResponse, PurchaseSimulation, Subscription,
  Transaction, User
} from './models';

@Injectable({ providedIn: 'root' })
export class ApiService {
  private http = inject(HttpClient);
  private base = '/api';

  dashboard(month?: string, months = 6): Observable<Dashboard> {
    let params = new HttpParams().set('months', months);
    if (month) params = params.set('month', month);
    return this.http.get<Dashboard>(`${this.base}/dashboard`, { params });
  }

  accounts(): Observable<Account[]> {
    return this.http.get<Account[]>(`${this.base}/accounts`);
  }

  createAccount(body: unknown): Observable<Account> {
    return this.http.post<Account>(`${this.base}/accounts`, body);
  }

  updateAccount(id: string, body: unknown): Observable<Account> {
    return this.http.put<Account>(`${this.base}/accounts/${id}`, body);
  }

  archiveAccount(id: string, archived: boolean): Observable<unknown> {
    return this.http.patch(`${this.base}/accounts/${id}/archive`, null, { params: { archived } });
  }

  categories(includeArchived = false): Observable<Category[]> {
    return this.http.get<Category[]>(`${this.base}/categories`, { params: { includeArchived } });
  }

  createCategory(body: unknown): Observable<Category> {
    return this.http.post<Category>(`${this.base}/categories`, body);
  }

  updateCategory(id: string, body: unknown): Observable<Category> {
    return this.http.put<Category>(`${this.base}/categories/${id}`, body);
  }

  archiveCategory(id: string, archived: boolean): Observable<unknown> {
    return this.http.patch(`${this.base}/categories/${id}/archive`, null, { params: { archived } });
  }

  transactions(filters: Record<string, string | number | boolean | undefined>): Observable<PageResponse<Transaction>> {
    let params = new HttpParams();
    Object.entries(filters).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        params = params.set(key, String(value));
      }
    });
    return this.http.get<PageResponse<Transaction>>(`${this.base}/transactions`, { params });
  }

  createTransaction(body: unknown): Observable<Transaction> {
    return this.http.post<Transaction>(`${this.base}/transactions`, body);
  }

  updateTransaction(id: string, body: unknown): Observable<Transaction> {
    return this.http.put<Transaction>(`${this.base}/transactions/${id}`, body);
  }

  deleteTransaction(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/transactions/${id}`);
  }

  budgets(month?: string): Observable<Budget[]> {
    let params = new HttpParams();
    if (month) params = params.set('month', month);
    return this.http.get<Budget[]>(`${this.base}/budgets`, { params });
  }

  createBudget(body: unknown): Observable<Budget> {
    return this.http.post<Budget>(`${this.base}/budgets`, body);
  }

  updateBudget(id: string, body: unknown): Observable<Budget> {
    return this.http.put<Budget>(`${this.base}/budgets/${id}`, body);
  }

  deleteBudget(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/budgets/${id}`);
  }

  goals(): Observable<Goal[]> {
    return this.http.get<Goal[]>(`${this.base}/goals`);
  }

  createGoal(body: unknown): Observable<Goal> {
    return this.http.post<Goal>(`${this.base}/goals`, body);
  }

  updateGoal(id: string, body: unknown): Observable<Goal> {
    return this.http.put<Goal>(`${this.base}/goals/${id}`, body);
  }

  contributeGoal(id: string, amount: number): Observable<Goal> {
    return this.http.post<Goal>(`${this.base}/goals/${id}/contributions`, { amount });
  }

  deleteGoal(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/goals/${id}`);
  }

  subscriptions(): Observable<Subscription[]> {
    return this.http.get<Subscription[]>(`${this.base}/subscriptions`);
  }

  createSubscription(body: unknown): Observable<Subscription> {
    return this.http.post<Subscription>(`${this.base}/subscriptions`, body);
  }

  updateSubscription(id: string, body: unknown): Observable<Subscription> {
    return this.http.put<Subscription>(`${this.base}/subscriptions/${id}`, body);
  }

  cancelSubscription(id: string): Observable<void> {
    return this.http.patch<void>(`${this.base}/subscriptions/${id}/cancel`, null);
  }

  deleteSubscription(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/subscriptions/${id}`);
  }

  debts(): Observable<Debt[]> {
    return this.http.get<Debt[]>(`${this.base}/debts`);
  }

  debtSummary(): Observable<DebtSummary> {
    return this.http.get<DebtSummary>(`${this.base}/debts/summary`);
  }

  createDebt(body: unknown): Observable<Debt> {
    return this.http.post<Debt>(`${this.base}/debts`, body);
  }

  updateDebt(id: string, body: unknown): Observable<Debt> {
    return this.http.put<Debt>(`${this.base}/debts/${id}`, body);
  }

  payDebt(id: string, body: unknown): Observable<Debt> {
    return this.http.post<Debt>(`${this.base}/debts/${id}/payments`, body);
  }

  simulateDebt(id: string, extraMonthly: number): Observable<DebtSimulation> {
    return this.http.post<DebtSimulation>(`${this.base}/debts/${id}/simulate`, { extraMonthly });
  }

  deleteDebt(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/debts/${id}`);
  }

  netWorth(): Observable<NetWorth> {
    return this.http.get<NetWorth>(`${this.base}/net-worth`);
  }

  createAsset(body: unknown): Observable<Asset> {
    return this.http.post<Asset>(`${this.base}/assets`, body);
  }

  deleteAsset(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/assets/${id}`);
  }

  createLiability(body: unknown): Observable<Asset> {
    return this.http.post<Asset>(`${this.base}/liabilities`, body);
  }

  deleteLiability(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/liabilities/${id}`);
  }

  emergencyFund(): Observable<EmergencyFund> {
    return this.http.get<EmergencyFund>(`${this.base}/emergency-fund`);
  }

  updateEmergencyFund(months: number, savedAmount: number): Observable<EmergencyFund> {
    return this.http.put<EmergencyFund>(`${this.base}/emergency-fund`, { months, savedAmount });
  }

  purchases(): Observable<PurchaseSimulation[]> {
    return this.http.get<PurchaseSimulation[]>(`${this.base}/purchases`);
  }

  simulatePurchase(body: unknown): Observable<PurchaseSimulation> {
    return this.http.post<PurchaseSimulation>(`${this.base}/purchases/simulate`, body);
  }

  savePurchase(body: unknown): Observable<PurchaseSimulation> {
    return this.http.post<PurchaseSimulation>(`${this.base}/purchases`, body);
  }

  deletePurchase(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/purchases/${id}`);
  }

  journal(): Observable<JournalEntry[]> {
    return this.http.get<JournalEntry[]>(`${this.base}/journal`);
  }

  journalAnalysis(): Observable<JournalAnalysis> {
    return this.http.get<JournalAnalysis>(`${this.base}/journal/analysis`);
  }

  createJournal(body: unknown): Observable<JournalEntry> {
    return this.http.post<JournalEntry>(`${this.base}/journal`, body);
  }

  deleteJournal(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/journal/${id}`);
  }

  report(month?: string): Observable<MonthlyReport> {
    let params = new HttpParams();
    if (month) params = params.set('month', month);
    return this.http.get<MonthlyReport>(`${this.base}/reports/monthly`, { params });
  }

  exportCsv(from?: string, to?: string): Observable<Blob> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get(`${this.base}/reports/export`, { params, responseType: 'blob' });
  }

  conversations(): Observable<Conversation[]> {
    return this.http.get<Conversation[]>(`${this.base}/ai/conversations`);
  }

  conversation(id: string): Observable<ConversationDetail> {
    return this.http.get<ConversationDetail>(`${this.base}/ai/conversations/${id}`);
  }

  createConversation(title?: string): Observable<Conversation> {
    return this.http.post<Conversation>(`${this.base}/ai/conversations`, { title });
  }

  sendMessage(id: string, content: string): Observable<ChatExchange> {
    return this.http.post<ChatExchange>(`${this.base}/ai/conversations/${id}/messages`, { content });
  }

  deleteConversation(id: string): Observable<void> {
    return this.http.delete<void>(`${this.base}/ai/conversations/${id}`);
  }

  ask(content: string): Observable<AssistantReply> {
    return this.http.post<AssistantReply>(`${this.base}/ai/ask`, { content });
  }

  classify(text: string): Observable<ClassificationSuggestion> {
    return this.http.post<ClassificationSuggestion>(`${this.base}/ai/classify`, { text });
  }

  profile(): Observable<User> {
    return this.http.get<User>(`${this.base}/users/me`);
  }

  updateProfile(body: unknown): Observable<User> {
    return this.http.put<User>(`${this.base}/users/me`, body);
  }

  deleteAccount(): Observable<void> {
    return this.http.delete<void>(`${this.base}/users/me`);
  }
}
