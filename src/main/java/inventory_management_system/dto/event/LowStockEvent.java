package inventory_management_system.dto.event;

import java.util.UUID;

public record LowStockEvent(
        UUID productId,
        String productName,
        String productSku,
        Integer currentQuantity,
        Integer minQuantity
) {}
