package com.finassist.journal;

import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import com.finassist.transaction.Transaction;
import com.finassist.transaction.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class JournalService {

    private final JournalRepository journalRepository;
    private final TransactionRepository transactionRepository;
    private final CurrentUser currentUser;

    public JournalService(JournalRepository journalRepository,
                          TransactionRepository transactionRepository,
                          CurrentUser currentUser) {
        this.journalRepository = journalRepository;
        this.transactionRepository = transactionRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<JournalResponse> list() {
        List<FinancialJournal> entries = journalRepository.findByUserIdOrderByCreatedAtDesc(currentUser.id());
        Map<UUID, Transaction> transactions = transactionRepository.findAllById(
                        entries.stream().map(FinancialJournal::getTransactionId)
                                .filter(java.util.Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(Transaction::getId, Function.identity()));
        return entries.stream().map(entry -> toResponse(entry, transactions)).toList();
    }

    @Transactional
    public JournalResponse create(JournalRequest request) {
        if (request.transactionId() != null) {
            transactionRepository.findById(request.transactionId())
                    .filter(t -> t.getUserId().equals(currentUser.id()))
                    .orElseThrow(() -> ApiException.badRequest("Transação não encontrada."));
        }
        FinancialJournal entry = new FinancialJournal();
        entry.setUserId(currentUser.id());
        entry.setTransactionId(request.transactionId());
        entry.setReason(request.reason());
        entry.setPlanned(request.planned());
        entry.setNotes(request.notes());
        entry = journalRepository.save(entry);
        return toResponse(entry, Map.of());
    }

    @Transactional
    public void delete(UUID id) {
        FinancialJournal entry = journalRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Registro do diário não encontrado."));
        journalRepository.delete(entry);
    }

    @Transactional(readOnly = true)
    public JournalAnalysisResponse analysis() {
        List<FinancialJournal> entries = journalRepository.findByUserIdOrderByCreatedAtDesc(currentUser.id());
        Map<UUID, Transaction> transactions = transactionRepository.findAllById(
                        entries.stream().map(FinancialJournal::getTransactionId)
                                .filter(java.util.Objects::nonNull).toList())
                .stream().collect(Collectors.toMap(Transaction::getId, Function.identity()));
        long plannedCount = entries.stream().filter(FinancialJournal::isPlanned).count();
        long unplannedCount = entries.size() - plannedCount;
        BigDecimal planned = sum(entries, transactions, true);
        BigDecimal unplanned = sum(entries, transactions, false);
        return new JournalAnalysisResponse(plannedCount, unplannedCount, planned, unplanned);
    }

    private BigDecimal sum(List<FinancialJournal> entries, Map<UUID, Transaction> transactions, boolean planned) {
        return entries.stream().filter(e -> e.isPlanned() == planned)
                .map(e -> e.getTransactionId() == null ? null : transactions.get(e.getTransactionId()))
                .filter(java.util.Objects::nonNull)
                .map(Transaction::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private JournalResponse toResponse(FinancialJournal entry, Map<UUID, Transaction> transactions) {
        Transaction transaction = entry.getTransactionId() == null ? null : transactions.get(entry.getTransactionId());
        return new JournalResponse(entry.getId(), entry.getTransactionId(),
                transaction == null ? null : transaction.getDescription(), entry.getReason(),
                entry.isPlanned(), entry.getNotes(), entry.getCreatedAt());
    }
}
