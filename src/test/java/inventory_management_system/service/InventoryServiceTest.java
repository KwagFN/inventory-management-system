package inventory_management_system.service;

import inventory_management_system.domain.model.MovementType;
import inventory_management_system.domain.model.Product;
import inventory_management_system.domain.model.StockMovement;
import inventory_management_system.dto.event.LowStockEvent;
import inventory_management_system.dto.request.CreateStockMovementRequest;
import inventory_management_system.dto.response.StockMovementResponse;
import inventory_management_system.exception.InsufficientStockException;
import inventory_management_system.exception.ProductNotFoundException;
import inventory_management_system.mapper.ProductMapper;
import inventory_management_system.mapper.StockMovementMapper;
import inventory_management_system.repository.ProductRepository;
import inventory_management_system.repository.StockMovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InventoryServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private StockMovementRepository stockMovementRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private StockMovementMapper stockMovementMapper;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private InventoryService inventoryService;

    private Product product;
    private UUID productId;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        product = new Product();
        product.setId(productId);
        product.setName("Gamer Keyboard");
        product.setSku("TEC-001");
        product.setQuantity(10);
        product.setMinQuantity(3);
        product.setUnitPrice(BigDecimal.valueOf(299.99));
    }

    @Test
    @DisplayName("Should process OUTGOING movement successfully")
    void shouldProcessOutgoingMovementSuccessfully() {
        CreateStockMovementRequest request = new CreateStockMovementRequest(
                productId, MovementType.OUTGOING, 5, "Sell"
        );

        StockMovement movement = new StockMovement();
        StockMovementResponse expectedResponse = new StockMovementResponse(
                UUID.randomUUID(), productId, MovementType.OUTGOING, 5, "Sell", null
        );

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(product));
        when(stockMovementRepository.save(any())).thenReturn(movement);
        when(stockMovementMapper.toResponse(movement)).thenReturn(expectedResponse);

        StockMovementResponse response = inventoryService.processMovement(request);

        assertThat(response).isNotNull();
        assertThat(product.getQuantity()).isEqualTo(5);
        verify(productRepository).save(product);
        verify(stockMovementRepository).save(any());
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    @DisplayName("Should publish low stock event when quantity falls below minimum")
    void shouldPublishLowStockEventWhenBelowMinimum() {
        product.setQuantity(4);
        product.setMinQuantity(3);

        CreateStockMovementRequest request = new CreateStockMovementRequest(
                productId, MovementType.OUTGOING, 2, "Sell"
        );

        StockMovement movement = new StockMovement();
        StockMovementResponse expectedResponse = new StockMovementResponse(
                UUID.randomUUID(), productId, MovementType.OUTGOING, 2, "Sell", null
        );

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(product));
        when(stockMovementRepository.save(any())).thenReturn(movement);
        when(stockMovementMapper.toResponse(movement)).thenReturn(expectedResponse);

        inventoryService.processMovement(request);

        verify(rabbitTemplate).convertAndSend(anyString(), anyString(), any(LowStockEvent.class));
    }

    @Test
    @DisplayName("Should throw InsufficientStockException when quantity is not enough")
    void shouldThrowInsufficientStockExceptionWhenNotEnoughStock() {
        CreateStockMovementRequest request = new CreateStockMovementRequest(
                productId, MovementType.OUTGOING, 99, "Sell"
        );

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(product));

        assertThatThrownBy(() -> inventoryService.processMovement(request))
                .isInstanceOf(InsufficientStockException.class)
                .hasMessageContaining("Insufficient stock");

        verify(productRepository, never()).save(any());
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    @DisplayName("Should throw ProductNotFoundException when product does not exist")
    void shouldThrowProductNotFoundExceptionWhenProductDoesNotExist() {
        CreateStockMovementRequest request = new CreateStockMovementRequest(
                productId, MovementType.OUTGOING, 5, "Sell"
        );

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> inventoryService.processMovement(request))
                .isInstanceOf(ProductNotFoundException.class)
                .hasMessageContaining("Product not found");
    }

    @Test
    @DisplayName("Should process INCOMING movement and increase stock")
    void shouldProcessIncomingMovementAndIncreaseStock() {
        CreateStockMovementRequest request = new CreateStockMovementRequest(
                productId, MovementType.INCOMING, 20, "Replacement"
        );

        StockMovement movement = new StockMovement();
        StockMovementResponse expectedResponse = new StockMovementResponse(
                UUID.randomUUID(), productId, MovementType.INCOMING, 20, "Replacement", null
        );

        when(productRepository.findByIdWithLock(productId)).thenReturn(Optional.of(product));
        when(stockMovementRepository.save(any())).thenReturn(movement);
        when(stockMovementMapper.toResponse(movement)).thenReturn(expectedResponse);

        inventoryService.processMovement(request);

        assertThat(product.getQuantity()).isEqualTo(30);
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }
}