package com.finassist.asset;

import java.math.BigDecimal;
import java.util.List;

public record NetWorthResponse(
        BigDecimal cashAndAccounts,
        BigDecimal otherAssets,
        BigDecimal totalAssets,
        BigDecimal otherLiabilities,
        BigDecimal debts,
        BigDecimal totalLiabilities,
        BigDecimal netWorth,
        List<AssetResponse> assets,
        List<AssetResponse> liabilities
) {
}
