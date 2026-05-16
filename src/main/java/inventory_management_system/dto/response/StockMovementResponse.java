package inventory_management_system.dto.response;

import inventory_management_system.domain.model.MovementType;

import java.time.LocalDateTime;
import java.util.UUID;

public record StockMovementResponse(
        UUID id,
        UUID productId,
        MovementType movementType,
        Integer quantity,
        String reason,
        LocalDateTime createdAt
) {}
