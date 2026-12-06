package com.finassist.asset;

import com.finassist.account.Account;
import com.finassist.account.AccountRepository;
import com.finassist.account.AccountService;
import com.finassist.debt.Debt;
import com.finassist.debt.DebtRepository;
import com.finassist.debt.DebtStatus;
import com.finassist.shared.exception.ApiException;
import com.finassist.shared.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class AssetService {

    private final AssetRepository assetRepository;
    private final LiabilityRepository liabilityRepository;
    private final AccountRepository accountRepository;
    private final AccountService accountService;
    private final DebtRepository debtRepository;
    private final CurrentUser currentUser;

    public AssetService(AssetRepository assetRepository,
                        LiabilityRepository liabilityRepository,
                        AccountRepository accountRepository,
                        AccountService accountService,
                        DebtRepository debtRepository,
                        CurrentUser currentUser) {
        this.assetRepository = assetRepository;
        this.liabilityRepository = liabilityRepository;
        this.accountRepository = accountRepository;
        this.accountService = accountService;
        this.debtRepository = debtRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public NetWorthResponse netWorth() {
        UUID userId = currentUser.id();
        BigDecimal cash = accountRepository.findByUserIdAndArchivedFalseOrderByNameAsc(userId).stream()
                .map(accountService::currentBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Asset> assets = assetRepository.findByUserIdOrderByValueDesc(userId);
        BigDecimal otherAssets = assets.stream().map(Asset::getValue).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Liability> liabilities = liabilityRepository.findByUserIdOrderByValueDesc(userId);
        BigDecimal otherLiabilities = liabilities.stream().map(Liability::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal debts = debtRepository.findByUserIdAndStatus(userId, DebtStatus.ACTIVE).stream()
                .map(Debt::getOutstandingAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalAssets = cash.add(otherAssets);
        BigDecimal totalLiabilities = otherLiabilities.add(debts);
        return new NetWorthResponse(cash, otherAssets, totalAssets, otherLiabilities, debts,
                totalLiabilities, totalAssets.subtract(totalLiabilities),
                assets.stream().map(AssetResponse::from).toList(),
                liabilities.stream().map(AssetResponse::from).toList());
    }

    @Transactional
    public AssetResponse createAsset(AssetRequest request) {
        Asset asset = new Asset();
        asset.setUserId(currentUser.id());
        apply(asset, request);
        return AssetResponse.from(assetRepository.save(asset));
    }

    @Transactional
    public AssetResponse updateAsset(UUID id, AssetRequest request) {
        Asset asset = assetRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Ativo não encontrado."));
        apply(asset, request);
        return AssetResponse.from(assetRepository.save(asset));
    }

    @Transactional
    public void deleteAsset(UUID id) {
        Asset asset = assetRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Ativo não encontrado."));
        assetRepository.delete(asset);
    }

    @Transactional
    public AssetResponse createLiability(AssetRequest request) {
        Liability liability = new Liability();
        liability.setUserId(currentUser.id());
        apply(liability, request);
        return AssetResponse.from(liabilityRepository.save(liability));
    }

    @Transactional
    public AssetResponse updateLiability(UUID id, AssetRequest request) {
        Liability liability = liabilityRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Passivo não encontrado."));
        apply(liability, request);
        return AssetResponse.from(liabilityRepository.save(liability));
    }

    @Transactional
    public void deleteLiability(UUID id) {
        Liability liability = liabilityRepository.findByIdAndUserId(id, currentUser.id())
                .orElseThrow(() -> ApiException.notFound("Passivo não encontrado."));
        liabilityRepository.delete(liability);
    }

    private void apply(Asset asset, AssetRequest request) {
        asset.setName(request.name().trim());
        asset.setType(request.type());
        asset.setValue(request.value());
        asset.setNotes(request.notes());
    }

    private void apply(Liability liability, AssetRequest request) {
        liability.setName(request.name().trim());
        liability.setType(request.type());
        liability.setValue(request.value());
        liability.setNotes(request.notes());
    }
}
