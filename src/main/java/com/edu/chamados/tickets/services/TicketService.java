package com.edu.chamados.tickets.services;

import com.edu.chamados.departments.entities.Category;
import com.edu.chamados.departments.repositories.CategoryRepository;
import com.edu.chamados.shared.exceptions.BusinessRuleException;
import com.edu.chamados.shared.exceptions.ResourceNotFoundException;
import com.edu.chamados.shared.web.PageResponse;
import com.edu.chamados.tickets.dtos.*;
import com.edu.chamados.tickets.entities.Interaction;
import com.edu.chamados.tickets.entities.Ticket;
import com.edu.chamados.tickets.enums.Priority;
import com.edu.chamados.tickets.enums.TicketStatus;
import com.edu.chamados.tickets.repositories.InteractionRepository;
import com.edu.chamados.tickets.repositories.TicketRepository;
import com.edu.chamados.users.entities.UserAccount;
import com.edu.chamados.users.entities.UserType;
import com.edu.chamados.users.services.UserService;
import com.edu.chamados.tickets.mappers.TicketMapper;
import com.edu.chamados.tickets.mappers.InteractionMapper;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Transactional
public class TicketService {
    private final TicketRepository ticketRepository;
    private final InteractionRepository interactionRepository;
    private final CategoryRepository categoryRepository;
    private final UserService userService;
    private final TicketMapper ticketMapper; private final InteractionMapper interactionMapper;
    public TicketService(TicketRepository ticketRepository, InteractionRepository interactionRepository, CategoryRepository categoryRepository, UserService userService, TicketMapper ticketMapper, InteractionMapper interactionMapper) { this.ticketRepository = ticketRepository; this.interactionRepository = interactionRepository; this.categoryRepository = categoryRepository; this.userService = userService; this.ticketMapper=ticketMapper; this.interactionMapper=interactionMapper; }

    public TicketResponse create(TicketCreateRequest request, UserAccount requester) {
        if (requester.getType() != UserType.SOLICITANTE) throw new BusinessRuleException("Apenas solicitantes podem abrir chamados.");
        Ticket ticket = ticketMapper.toEntity(request);
        ticket.setPriority(request.priority() == null ? Priority.MEDIA : request.priority()); ticket.setStatus(TicketStatus.ABERTO); ticket.setOpeningDate(LocalDateTime.now());
        ticket.setRequester(requester); ticket.setCategory(findCategory(request.categoryId()));
        return ticketMapper.toResponse(ticketRepository.save(ticket));
    }
    public PageResponse<TicketResponse> list(TicketStatus status, Priority priority, Long departmentId, Long categoryId, Long requesterId, Long technicianId, LocalDate startDate, LocalDate endDate, Pageable pageable, UserAccount actor) {
        Specification<Ticket> criteria = spec(status, priority, departmentId, categoryId, requesterId, technicianId, startDate, endDate);
        if(actor.getType()==UserType.SOLICITANTE) criteria=criteria.and((r,q,c)->c.equal(r.get("requester").get("id"),actor.getId()));
        if(actor.getType()==UserType.TECNICO) criteria=criteria.and((r,q,c)->c.equal(r.get("category").get("department").get("id"),actor.getDepartment().getId()));
        return PageResponse.from(ticketRepository.findAll(criteria, pageable).map(ticketMapper::toResponse));
    }
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN','TECNICO','SOLICITANTE')")
    public TicketDetailsResponse get(Long id, UserAccount actor) { Ticket ticket = find(id); authorizeView(ticket, actor); return new TicketDetailsResponse(ticketMapper.toResponse(ticket), interactionMapper.toResponseList(ticket.getInteractions())); }
    public TicketResponse assume(Long id, UserAccount technician) {
        Ticket ticket = find(id); ensureOpen(ticket, "assumido");
        if (technician.getType() != UserType.TECNICO) throw new BusinessRuleException("O usuário informado não é técnico.");
        if (technician.getDepartment() == null || !technician.getDepartment().getId().equals(ticket.getCategory().getDepartment().getId())) throw new org.springframework.security.access.AccessDeniedException("Acesso negado.");
        ticket.setTechnician(technician); ticket.setStatus(TicketStatus.EM_ATENDIMENTO); return ticketMapper.toResponse(ticket);
    }
    public TicketResponse resolve(Long id, ResolveTicketRequest request, UserAccount technician) {
        Ticket ticket = find(id); ensureActive(ticket); ensureAssignedTechnician(ticket, technician.getId());
        if(!sameDepartment(ticket, technician)) throw new BusinessRuleException("O técnico não pertence ao setor deste chamado.");
        ticket.setSolution(request.solution()); ticket.setClosingDate(LocalDateTime.now()); ticket.setStatus(TicketStatus.RESOLVIDO); return ticketMapper.toResponse(ticket);
    }
    public TicketResponse cancel(Long id, UserAccount requester) {
        Ticket ticket = find(id); ensureOpen(ticket, "cancelado");
        if (!ticket.getRequester().getId().equals(requester.getId())) throw new org.springframework.security.access.AccessDeniedException("Acesso negado.");
        ticket.setStatus(TicketStatus.CANCELADO); return ticketMapper.toResponse(ticket);
    }
    public InteractionResponse addInteraction(Long id, InteractionRequest request, UserAccount author) {
        Ticket ticket = find(id); if (ticket.getStatus() == TicketStatus.RESOLVIDO || ticket.getStatus() == TicketStatus.CANCELADO) throw new BusinessRuleException("Chamados encerrados não aceitam novas interações.");
        boolean requester = ticket.getRequester().getId().equals(author.getId()); boolean technician = ticket.getTechnician() != null && ticket.getTechnician().getId().equals(author.getId());
        if (!requester && !technician) throw new org.springframework.security.access.AccessDeniedException("Acesso negado.");
        Interaction interaction = interactionMapper.toEntity(request); interaction.setTicket(ticket); interaction.setAuthor(author); interaction.setDateTime(LocalDateTime.now()); return interactionMapper.toResponse(interactionRepository.save(interaction));
    }
    public PageResponse<TicketResponse> listByUser(Long userId, TicketStatus status, Pageable pageable) {
        UserAccount user = userService.find(userId);
        Specification<Ticket> spec = user.getType() == UserType.SOLICITANTE ? (root, query, cb) -> cb.equal(root.get("requester").get("id"), userId) : (root, query, cb) -> cb.equal(root.get("technician").get("id"), userId);
        if (status != null) spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        return PageResponse.from(ticketRepository.findAll(spec, pageable).map(ticketMapper::toResponse));
    }
    private Specification<Ticket> spec(TicketStatus status, Priority priority, Long departmentId, Long categoryId, Long requesterId, Long technicianId, LocalDate startDate, LocalDate endDate) { return (root, query, cb) -> {
        var p = cb.conjunction();
        if (status != null) p.getExpressions().add(cb.equal(root.get("status"), status)); if (priority != null) p.getExpressions().add(cb.equal(root.get("priority"), priority));
        if (departmentId != null) p.getExpressions().add(cb.equal(root.get("category").get("department").get("id"), departmentId)); if (categoryId != null) p.getExpressions().add(cb.equal(root.get("category").get("id"), categoryId));
        if (requesterId != null) p.getExpressions().add(cb.equal(root.get("requester").get("id"), requesterId)); if (technicianId != null) p.getExpressions().add(cb.equal(root.get("technician").get("id"), technicianId));
        if (startDate != null) p.getExpressions().add(cb.greaterThanOrEqualTo(root.get("openingDate"), startDate.atStartOfDay())); if (endDate != null) p.getExpressions().add(cb.lessThan(root.get("openingDate"), endDate.plusDays(1).atStartOfDay())); return p; }; }
    private Ticket find(Long id) { return ticketRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Chamado não encontrado.")); }
    private Category findCategory(Long id) { return categoryRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Categoria não encontrada.")); }
    private void ensureOpen(Ticket ticket, String action) { if (ticket.getStatus() != TicketStatus.ABERTO) throw new BusinessRuleException("Apenas chamados abertos podem ser " + action + "s."); }
    private void ensureActive(Ticket ticket) { if (ticket.getStatus() != TicketStatus.EM_ATENDIMENTO) throw new BusinessRuleException("Apenas chamados em atendimento podem ser resolvidos."); }
    private void ensureAssignedTechnician(Ticket ticket, Long technicianId) { if (ticket.getTechnician() == null || !ticket.getTechnician().getId().equals(technicianId)) throw new org.springframework.security.access.AccessDeniedException("Acesso negado."); }
    private boolean sameDepartment(Ticket ticket, UserAccount tech) { return tech.getDepartment()!=null && tech.getDepartment().getId().equals(ticket.getCategory().getDepartment().getId()); }
    private void authorizeView(Ticket ticket, UserAccount actor) {
        if(actor.getType()==UserType.ADMIN) return;
        if(actor.getType()==UserType.SOLICITANTE && ticket.getRequester().getId().equals(actor.getId())) return;
        if(actor.getType()==UserType.TECNICO && sameDepartment(ticket, actor)) return;
        throw new org.springframework.security.access.AccessDeniedException("Acesso negado.");
    }
}
