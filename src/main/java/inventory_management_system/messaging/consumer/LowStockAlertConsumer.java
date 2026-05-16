package inventory_management_system.messaging.consumer;

import inventory_management_system.dto.event.LowStockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class LowStockAlertConsumer {

    private static final Logger log = LoggerFactory.getLogger(LowStockAlertConsumer.class);

    @RabbitListener(queues = "inventory.low-stock.alerts")
    public void handleLowStockAlert(LowStockEvent event) {
        log.warn("⚠️  LOW STOCK ALERT");
        log.warn("   Product  : {} (SKU: {})", event.productName(), event.productSku());
        log.warn("   Current  : {} units", event.currentQuantity());
        log.warn("   Minimum  : {} units", event.minQuantity());
        log.warn("   Action   : Supplier must be contacted immediately!");
    }
}