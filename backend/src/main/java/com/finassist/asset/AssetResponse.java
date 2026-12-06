package com.finassist.asset;

import java.math.BigDecimal;
import java.util.UUID;

public record AssetResponse(UUID id, String name, String type, BigDecimal value, String notes) {
    public static AssetResponse from(Asset asset) {
        return new AssetResponse(asset.getId(), asset.getName(), asset.getType(), asset.getValue(), asset.getNotes());
    }

    public static AssetResponse from(Liability liability) {
        return new AssetResponse(liability.getId(), liability.getName(), liability.getType(),
                liability.getValue(), liability.getNotes());
    }
}
