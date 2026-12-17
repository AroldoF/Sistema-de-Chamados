package com.edu.chamados.departments.mappers;
import com.edu.chamados.departments.dtos.CategoryResponse;
import com.edu.chamados.departments.entities.Category;
import com.edu.chamados.departments.dtos.CategoryRequest;
import org.mapstruct.*;
import java.util.List;
@Mapper(componentModel="spring") public interface CategoryMapper {
 @Mapping(target="departmentId",source="department.id") @Mapping(target="departmentName",source="department.name") CategoryResponse toResponse(Category category);
 List<CategoryResponse> toResponseList(List<Category> categories);
 @Mapping(target="id",ignore=true) @Mapping(target="department",ignore=true) Category toEntity(CategoryRequest request);
 @Mapping(target="id",ignore=true) @Mapping(target="department",ignore=true) void update(CategoryRequest source,@MappingTarget Category target);
}
