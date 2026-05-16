package inventory_management_system.mapper;

import inventory_management_system.domain.model.StockMovement;
import inventory_management_system.dto.response.StockMovementResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface StockMovementMapper {

    @Mapping(source = "product.id", target = "productId")
    StockMovementResponse toResponse(StockMovement StockMovement );
}
