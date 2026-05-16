package inventory_management_system.service;

import inventory_management_system.domain.model.MovementType;
import inventory_management_system.domain.model.Product;
import inventory_management_system.domain.model.StockMovement;
import inventory_management_system.dto.request.CreateProductRequest;
import inventory_management_system.dto.request.CreateStockMovementRequest;
import inventory_management_system.dto.response.ProductResponse;
import inventory_management_system.dto.response.StockMovementResponse;
import inventory_management_system.exception.InsufficientStockException;
import inventory_management_system.exception.ProductNotFoundException;
import inventory_management_system.mapper.ProductMapper;
import inventory_management_system.mapper.StockMovementMapper;
import inventory_management_system.repository.ProductRepository;
import inventory_management_system.repository.StockMovementRepository;
import inventory_management_system.config.RabbitMQConfig;
import inventory_management_system.dto.event.LowStockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class InventoryService {

    private final ProductRepository productRepository;
    private final StockMovementRepository stockMovementRepository;
    private final ProductMapper productMapper;
    private final StockMovementMapper stockMovementMapper;
    private static final Logger log = LoggerFactory.getLogger(InventoryService.class);
    private final RabbitTemplate rabbitTemplate;

    @Transactional
    public ProductResponse createProduct(CreateProductRequest request) {
        Product product = productMapper.toEntity(request);
        Product saved =  productRepository.save(product);
        return productMapper.toResponse(saved);
    }

    public List<ProductResponse> findAllProducts() {
        return productRepository.findAll()
                .stream()
                .map(productMapper::toResponse)
                .toList();
    }

    public ProductResponse findProductById(UUID id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        return productMapper.toResponse(product);
    }

    @Transactional
    public StockMovementResponse processMovement(CreateStockMovementRequest request) {

        Product product = productRepository.findByIdWithLock(request.productId())
                .orElseThrow(() -> new ProductNotFoundException(request.productId()));

        if (request.movementType() == MovementType.OUTGOING) {
            if (product.getQuantity() < request.quantity()) {
                throw new InsufficientStockException(request.quantity(), product.getQuantity());
            }
            product.setQuantity(product.getQuantity() - request.quantity());
        } else {
            product.setQuantity(product.getQuantity() + request.quantity());
        }

        productRepository.save(product);

        StockMovement movement = new StockMovement();
        movement.setProduct(product);
        movement.setMovementType(request.movementType());
        movement.setQuantity(request.quantity());
        movement.setReason(request.reason());

        if (request.movementType() == MovementType.OUTGOING
                && product.getQuantity() <= product.getMinQuantity()) {

            LowStockEvent event = new LowStockEvent(
                    product.getId(),
                    product.getName(),
                    product.getSku(),
                    product.getQuantity(),
                    product.getMinQuantity()
            );

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE,
                    RabbitMQConfig.ROUTING_KEY,
                    event
            );

            log.warn("Low stock alert published for product: {} | Current: {} | Min: {}",
                    product.getName(), product.getQuantity(), product.getMinQuantity());
        }

        StockMovement saved = stockMovementRepository.save(movement);
        return stockMovementMapper.toResponse(saved);
    }

    public List<StockMovementResponse> findMovementsByProduct(UUID productId) {
        return stockMovementRepository.findByProductIdOrderByCreatedAtDesc(productId)
                .stream()
                .map(stockMovementMapper::toResponse)
                .toList();
    }
}
