package com.edu.chamados.departments.mappers;
import com.edu.chamados.departments.dtos.DepartmentResponse;
import com.edu.chamados.departments.dtos.DepartmentRequest;
import com.edu.chamados.departments.entities.Department;
import org.mapstruct.*;
import java.util.List;
@Mapper(componentModel="spring") public interface DepartmentMapper {
 @Mapping(target="id",ignore=true) @Mapping(target="categories",ignore=true) void update(DepartmentRequest request,@MappingTarget Department department);
 @Mapping(target="id",ignore=true) @Mapping(target="categories",ignore=true) Department toEntity(DepartmentRequest request);
 DepartmentResponse toResponse(Department department); List<DepartmentResponse> toResponseList(List<Department> departments);
}
