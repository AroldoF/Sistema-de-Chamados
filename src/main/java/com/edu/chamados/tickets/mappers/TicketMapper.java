package com.edu.chamados.tickets.mappers;
import com.edu.chamados.tickets.dtos.TicketResponse;
import com.edu.chamados.tickets.entities.Ticket;
import com.edu.chamados.tickets.dtos.TicketCreateRequest;
import org.mapstruct.*;
import java.util.List;
@Mapper(componentModel="spring") public interface TicketMapper {
 @Mapping(target="requesterId",source="requester.id") @Mapping(target="requesterName",source="requester.name")
 @Mapping(target="categoryId",source="category.id") @Mapping(target="categoryName",source="category.name")
 @Mapping(target="departmentId",source="category.department.id") @Mapping(target="technicianId",source="technician.id") @Mapping(target="technicianName",source="technician.name") TicketResponse toResponse(Ticket ticket);
 List<TicketResponse> toResponseList(List<Ticket> tickets);
 @Mapping(target="id",ignore=true) @Mapping(target="status",ignore=true) @Mapping(target="openingDate",ignore=true) @Mapping(target="closingDate",ignore=true) @Mapping(target="solution",ignore=true) @Mapping(target="requester",ignore=true) @Mapping(target="category",ignore=true) @Mapping(target="technician",ignore=true) @Mapping(target="interactions",ignore=true) Ticket toEntity(TicketCreateRequest request);
}
