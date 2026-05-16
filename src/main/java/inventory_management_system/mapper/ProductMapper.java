package inventory_management_system.mapper;

import inventory_management_system.domain.model.Product;
import inventory_management_system.dto.request.CreateProductRequest;
import inventory_management_system.dto.response.ProductResponse;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProductMapper {
    Product toEntity(CreateProductRequest request);
    ProductResponse toResponse(Product product);
}
