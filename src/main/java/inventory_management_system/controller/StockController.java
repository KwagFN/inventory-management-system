package inventory_management_system.controller;

import inventory_management_system.dto.request.CreateStockMovementRequest;
import inventory_management_system.dto.response.StockMovementResponse;
import inventory_management_system.service.InventoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/stock")
@RequiredArgsConstructor
public class StockController {

    private final InventoryService inventoryService;

    @PostMapping("/movements")
    public ResponseEntity<StockMovementResponse> processMovement(
            @Valid @RequestBody CreateStockMovementRequest request) {

        StockMovementResponse response = inventoryService.processMovement(request);

        URI location = ServletUriComponentsBuilder
                .fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();

        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/movements/{productId}")
    public ResponseEntity<List<StockMovementResponse>> findMovementsByProduct(
            @PathVariable UUID productId) {
        return ResponseEntity.ok(inventoryService.findMovementsByProduct(productId));
    }
}