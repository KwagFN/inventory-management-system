package inventory_management_system.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record CreateProductRequest(
        @NotBlank(message = "Name is required")
        @Size(max = 255, message = "Name must have at most 255 characters")
        String name,

        String description,

        @NotBlank(message = "SKU is required")
        @Size(max = 100, message = "SKU must have at most 100 characters")
        String sku,

        @NotNull(message = "Quantity is required")
        @PositiveOrZero (message = "Quantity must be zero or positive")
        Integer quantity,

        @NotNull(message = "Min quantity is required")
        @PositiveOrZero(message = "Min quantity must be zero or positive")
        Integer minQuantity,

        @NotNull(message = "Unit price is required")
        @Positive(message = "Unit price must be positive")
        BigDecimal unitPrice
) {}
