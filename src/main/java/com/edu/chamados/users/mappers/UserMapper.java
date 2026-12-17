package com.edu.chamados.users.mappers;
import com.edu.chamados.users.dtos.UserResponse;
import com.edu.chamados.users.entities.UserAccount;
import com.edu.chamados.users.dtos.UserRequest;
import org.mapstruct.*;
import java.util.List;
@Mapper(componentModel="spring") public interface UserMapper {
 @Mapping(target="departmentId",source="department.id") @Mapping(target="departmentName",source="department.name") UserResponse toResponse(UserAccount user);
 List<UserResponse> toResponseList(List<UserAccount> users);
 @Mapping(target="id",ignore=true) @Mapping(target="password",ignore=true) @Mapping(target="active",ignore=true) @Mapping(target="department",ignore=true) UserAccount toEntity(UserRequest request);
 @Mapping(target="id",ignore=true) @Mapping(target="password",ignore=true) @Mapping(target="active",ignore=true) @Mapping(target="department",ignore=true) void update(UserRequest request,@MappingTarget UserAccount user);
}
