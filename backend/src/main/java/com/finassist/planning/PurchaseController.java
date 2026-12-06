package com.finassist.planning;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/purchases")
@Tag(name = "Planejador de compras", description = "Simulações de compra e economia")
public class PurchaseController {

    private final PurchaseService purchaseService;

    public PurchaseController(PurchaseService purchaseService) {
        this.purchaseService = purchaseService;
    }

    @GetMapping
    public List<PurchaseSimulationResponse> list() {
        return purchaseService.list();
    }

    @PostMapping("/simulate")
    public PurchaseSimulationResponse simulate(@Valid @RequestBody PurchaseSimulationRequest request) {
        return purchaseService.simulate(request);
    }

    @PostMapping
    public ResponseEntity<PurchaseSimulationResponse> save(@Valid @RequestBody PurchaseSimulationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(purchaseService.save(request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        purchaseService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
