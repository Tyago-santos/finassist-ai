package com.finassist.asset;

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
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@Tag(name = "Patrimônio", description = "Ativos, passivos e patrimônio líquido")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @GetMapping("/api/net-worth")
    public NetWorthResponse netWorth() {
        return assetService.netWorth();
    }

    @PostMapping("/api/assets")
    public ResponseEntity<AssetResponse> createAsset(@Valid @RequestBody AssetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assetService.createAsset(request));
    }

    @PutMapping("/api/assets/{id}")
    public AssetResponse updateAsset(@PathVariable UUID id, @Valid @RequestBody AssetRequest request) {
        return assetService.updateAsset(id, request);
    }

    @DeleteMapping("/api/assets/{id}")
    public ResponseEntity<Void> deleteAsset(@PathVariable UUID id) {
        assetService.deleteAsset(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/liabilities")
    public ResponseEntity<AssetResponse> createLiability(@Valid @RequestBody AssetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(assetService.createLiability(request));
    }

    @PutMapping("/api/liabilities/{id}")
    public AssetResponse updateLiability(@PathVariable UUID id, @Valid @RequestBody AssetRequest request) {
        return assetService.updateLiability(id, request);
    }

    @DeleteMapping("/api/liabilities/{id}")
    public ResponseEntity<Void> deleteLiability(@PathVariable UUID id) {
        assetService.deleteLiability(id);
        return ResponseEntity.noContent().build();
    }
}
