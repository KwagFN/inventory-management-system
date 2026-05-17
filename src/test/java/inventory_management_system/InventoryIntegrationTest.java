package inventory_management_system;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import inventory_management_system.domain.model.MovementType;
import inventory_management_system.dto.request.CreateProductRequest;
import inventory_management_system.dto.request.CreateStockMovementRequest;
import inventory_management_system.dto.response.ProductResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.RabbitMQContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class InventoryIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16");

    @Container
    @ServiceConnection
    static RabbitMQContainer rabbitmq = new RabbitMQContainer("rabbitmq:3-management");

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    @Test
    @DisplayName("Should create product and return 201 with Location header")
    void shouldCreateProductAndReturn201() throws Exception {
        CreateProductRequest request = new CreateProductRequest(
                "Monitor 4K", "144hz", "MON-001", 10, 2, BigDecimal.valueOf(1999.99)
        );

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Monitor 4K"))
                .andExpect(jsonPath("$.sku").value("MON-001"))
                .andExpect(jsonPath("$.quantity").value(10));
    }

    @Test
    @DisplayName("Should return 422 when stock is insufficient")
    void shouldReturn422WhenStockIsInsufficient() throws Exception {
        CreateProductRequest productRequest = new CreateProductRequest(
                "Headset", "Wireless", "HEAD-002", 3, 1, BigDecimal.valueOf(499.99)
        );

        MvcResult result = mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(productRequest)))
                .andExpect(status().isCreated())
                .andReturn();

        ProductResponse product = objectMapper.readValue(
                result.getResponse().getContentAsString(), ProductResponse.class
        );

        CreateStockMovementRequest movementRequest = new CreateStockMovementRequest(
                product.id(), MovementType.OUTGOING, 99, "Venda"
        );

        mockMvc.perform(post("/api/v1/stock/movements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(movementRequest)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Insufficient Stock"));
    }

    @Test
    @DisplayName("Should return 400 when request has invalid fields")
    void shouldReturn400WhenRequestIsInvalid() throws Exception {
        String invalidRequest = """
                {
                    "name": "Produto",
                    "sku": "",
                    "quantity": 10,
                    "minQuantity": 2,
                    "unitPrice": -50.00
                }
                """;

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"));
    }

    @Test
    @DisplayName("Should return 404 when product is not found")
    void shouldReturn404WhenProductNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/products/00000000-0000-0000-0000-000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Product Not Found"));
    }
}