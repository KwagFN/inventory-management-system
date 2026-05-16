package inventory_management_system.dto.request;

import inventory_management_system.domain.model.MovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record CreateStockMovementRequest (
        @NotNull(message = "Product ID is required")
        UUID productId,

        @NotNull(message = "Movement type is required")
        MovementType movementType,

        @NotNull(message = "Quantity is required")
        @Positive(message = "Quantity must be positive")
        Integer quantity,

        String reason
) {}
