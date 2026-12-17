package com.edu.chamados.tickets.mappers;
import com.edu.chamados.tickets.dtos.InteractionResponse;
import com.edu.chamados.tickets.entities.Interaction;
import com.edu.chamados.tickets.dtos.InteractionRequest;
import org.mapstruct.*;
import java.util.List;
@Mapper(componentModel="spring") public interface InteractionMapper {
 @Mapping(target="authorId",source="author.id") @Mapping(target="authorName",source="author.name") InteractionResponse toResponse(Interaction interaction);
 List<InteractionResponse> toResponseList(List<Interaction> interactions);
 @Mapping(target="id",ignore=true) @Mapping(target="dateTime",ignore=true) @Mapping(target="ticket",ignore=true) @Mapping(target="author",ignore=true) Interaction toEntity(InteractionRequest request);
}
