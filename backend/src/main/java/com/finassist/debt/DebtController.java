package com.finassist.debt;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/debts")
@Tag(name = "Dívidas", description = "Dívidas, pagamentos e simulações")
public class DebtController {

    private final DebtService debtService;

    public DebtController(DebtService debtService) {
        this.debtService = debtService;
    }

    @GetMapping
    public List<DebtResponse> list() {
        return debtService.list();
    }

    @GetMapping("/summary")
    public DebtSummaryResponse summary() {
        return debtService.summary();
    }

    @PostMapping
    public ResponseEntity<DebtResponse> create(@Valid @RequestBody DebtRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(debtService.create(request));
    }

    @PutMapping("/{id}")
    public DebtResponse update(@PathVariable UUID id, @Valid @RequestBody DebtRequest request) {
        return debtService.update(id, request);
    }

    @PostMapping("/{id}/payments")
    public DebtResponse pay(@PathVariable UUID id, @Valid @RequestBody DebtPaymentRequest request) {
        return debtService.registerPayment(id, request);
    }

    @PostMapping("/{id}/simulate")
    public SimulationResponse simulate(@PathVariable UUID id, @Valid @RequestBody SimulationRequest request) {
        return debtService.simulate(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        debtService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
