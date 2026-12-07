import { Component, ElementRef, OnInit, ViewChild, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { ToastService } from '../../core/toast.service';
import { ChatMessage, Conversation, ConversationDetail } from '../../core/models';
import { IconComponent } from '../../shared/icon.component';

@Component({
  selector: 'app-assistant',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent],
  templateUrl: './assistant.component.html',
  styleUrl: './assistant.component.scss'
})
export class AssistantComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly route = inject(ActivatedRoute);

  @ViewChild('messagesEl') messagesEl?: ElementRef<HTMLDivElement>;

  readonly conversations = signal<Conversation[]>([]);
  readonly active = signal<ConversationDetail | null>(null);
  readonly messages = signal<ChatMessage[]>([]);
  readonly loading = signal(true);
  readonly loadingMessages = signal(false);
  readonly sending = signal(false);
  readonly question = new FormControl('', { nonNullable: true });
  private handledQuery = false;

  readonly suggestions = [
    'Quanto gastei este mês?',
    'Onde estou gastando mais?',
    'Como estão meus orçamentos?',
    'Quanto preciso guardar por mês?',
    'Qual é a previsão para os próximos meses?',
    'Como estão minhas metas?'
  ];

  readonly toolLabels: Record<string, string> = {
    getFinancialSummary: 'Resumo financeiro',
    getExpensesByCategory: 'Gastos por categoria',
    getMonthlyTransactions: 'Movimentações do mês',
    compareMonthlyExpenses: 'Comparação mensal',
    getBudgetStatus: 'Orçamentos',
    getFinancialGoals: 'Metas',
    getRecurringExpenses: 'Assinaturas',
    getDebtSummary: 'Dívidas',
    simulateSavings: 'Simulação de economia',
    getFinancialForecast: 'Previsão',
    'spring-ai-tool-calling': 'Ferramentas financeiras'
  };

  ngOnInit(): void {
    this.loadConversations();
    this.route.queryParamMap.subscribe(params => {
      const question = params.get('q');
      if (question && !this.handledQuery) {
        this.handledQuery = true;
        this.startWithQuestion(question);
      }
    });
  }

  loadConversations(): void {
    this.loading.set(true);
    this.api.conversations().subscribe({
      next: data => {
        this.conversations.set(data);
        this.loading.set(false);
        if (!this.active() && data.length) {
          this.select(data[0].id);
        }
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar as conversas.');
      }
    });
  }

  select(id: string): void {
    this.loadingMessages.set(true);
    this.api.conversation(id).subscribe({
      next: detail => {
        this.active.set(detail);
        this.messages.set(detail.messages);
        this.loadingMessages.set(false);
        this.scrollToBottom();
      },
      error: () => {
        this.loadingMessages.set(false);
        this.toast.error('Não foi possível carregar a conversa.');
      }
    });
  }

  send(text?: string): void {
    const content = (text ?? this.question.value).trim();
    if (!content || this.sending()) return;

    const active = this.active();
    if (!active) {
      this.api.createConversation().subscribe({
        next: conversation => {
          this.conversations.update(items => [conversation, ...items]);
          this.active.set({
            id: conversation.id,
            title: conversation.title,
            createdAt: conversation.createdAt,
            updatedAt: conversation.updatedAt,
            messages: []
          });
          this.doSend(conversation.id, content);
        },
        error: () => this.toast.error('Não foi possível iniciar a conversa.')
      });
      return;
    }
    this.doSend(active.id, content);
  }

  askSuggestion(text: string): void {
    this.send(text);
  }

  removeActive(event: Event): void {
    const active = this.active();
    if (active) this.remove(active, event);
  }

  remove(conversation: { id: string; title: string }, event: Event): void {
    event.stopPropagation();
    if (!confirm(`Excluir a conversa "${conversation.title}"?`)) return;
    this.api.deleteConversation(conversation.id).subscribe({
      next: () => {
        this.conversations.update(items => items.filter(item => item.id !== conversation.id));
        if (this.active()?.id === conversation.id) {
          this.active.set(null);
          this.messages.set([]);
        }
        this.toast.notify('Conversa excluída.');
      },
      error: () => this.toast.error('Não foi possível excluir a conversa.')
    });
  }

  toolLabel(tool: string): string {
    return this.toolLabels[tool] ?? tool;
  }

  private startWithQuestion(question: string): void {
    this.api.createConversation(question).subscribe({
      next: conversation => {
        this.conversations.update(items => [conversation, ...items]);
        this.active.set({
          id: conversation.id,
          title: conversation.title,
          createdAt: conversation.createdAt,
          updatedAt: conversation.updatedAt,
          messages: []
        });
        this.messages.set([]);
        this.doSend(conversation.id, question);
      },
      error: () => {
        this.question.setValue(question);
        this.toast.error('Não foi possível iniciar a conversa.');
      }
    });
  }

  private doSend(conversationId: string, content: string): void {
    this.sending.set(true);
    this.question.setValue('');
    const optimistic: ChatMessage = {
      id: `temp-${Date.now()}`,
      role: 'USER',
      content,
      toolsUsed: [],
      createdAt: new Date().toISOString()
    };
    this.messages.update(items => [...items, optimistic]);
    this.scrollToBottom();

    this.api.sendMessage(conversationId, content).subscribe({
      next: exchange => {
        this.messages.update(items => [
          ...items.filter(item => item.id !== optimistic.id),
          exchange.userMessage,
          exchange.assistantMessage
        ]);
        this.sending.set(false);
        this.scrollToBottom();
        this.api.conversations().subscribe({
          next: data => this.conversations.set(data),
          error: () => undefined
        });
        const active = this.active();
        if (active && active.id === conversationId && active.messages.length === 0) {
          this.active.set({ ...active, title: content.slice(0, 60) });
        }
      },
      error: response => {
        this.sending.set(false);
        this.messages.update(items => items.filter(item => item.id !== optimistic.id));
        this.toast.error(response.error?.message ?? 'Não foi possível enviar a mensagem.');
      }
    });
  }

  private scrollToBottom(): void {
    setTimeout(() => {
      const element = this.messagesEl?.nativeElement;
      if (!element) return;
      const bottom = element.getBoundingClientRect().bottom + window.scrollY;
      window.scrollTo({ top: Math.max(0, bottom - window.innerHeight + 140), behavior: 'smooth' });
    }, 60);
  }
}
