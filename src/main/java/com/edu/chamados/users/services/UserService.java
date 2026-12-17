package com.edu.chamados.users.services;

import com.edu.chamados.departments.entities.Department;
import com.edu.chamados.departments.repositories.DepartmentRepository;
import com.edu.chamados.shared.exceptions.BusinessRuleException;
import com.edu.chamados.shared.exceptions.ResourceNotFoundException;
import com.edu.chamados.shared.web.PageResponse;
import com.edu.chamados.users.dtos.UserRequest;
import com.edu.chamados.users.dtos.UserResponse;
import com.edu.chamados.users.entities.UserAccount;
import com.edu.chamados.users.entities.UserType;
import com.edu.chamados.users.repositories.UserRepository;
import com.edu.chamados.users.mappers.UserMapper;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
@Transactional
public class UserService {
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    public UserService(UserRepository userRepository, DepartmentRepository departmentRepository, UserMapper userMapper, PasswordEncoder passwordEncoder) { this.userRepository = userRepository; this.departmentRepository = departmentRepository; this.userMapper = userMapper; this.passwordEncoder=passwordEncoder; }

    public UserResponse create(UserRequest request) {
        if(request.type()!=UserType.TECNICO) throw new BusinessRuleException("O administrador pode cadastrar apenas técnicos.");
        validateUnique(request, null);
        UserAccount user = userMapper.toEntity(request); applyDepartment(user, request); user.setPassword(passwordEncoder.encode(request.password())); return toResponse(userRepository.save(user));
    }
    public PageResponse<UserResponse> list(String name, UserType type, Long departmentId, Pageable pageable) {
        Specification<UserAccount> spec = (root, query, cb) -> {
            var predicates = cb.conjunction();
            if (name != null && !name.isBlank()) predicates.getExpressions().add(cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%"));
            if (type != null) predicates.getExpressions().add(cb.equal(root.get("type"), type));
            if (departmentId != null) predicates.getExpressions().add(cb.equal(root.get("department").get("id"), departmentId));
            return predicates;
        };
        return PageResponse.from(userRepository.findAll(spec, pageable).map(userMapper::toResponse));
    }
    public UserResponse get(Long id) { return userMapper.toResponse(find(id)); }
    public UserResponse update(Long id, UserRequest request) { UserAccount user = find(id); if(request.type()!=UserType.TECNICO) throw new BusinessRuleException("O administrador pode manter apenas técnicos."); validateUnique(request, id); userMapper.update(request, user); applyDepartment(user, request); if(request.password()!=null && !request.password().isBlank()) user.setPassword(passwordEncoder.encode(request.password())); return toResponse(user); }

    public UserAccount find(Long id) { return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado.")); }
    private void validateUnique(UserRequest request, Long id) {
        boolean emailUsed = id == null ? userRepository.existsByEmailIgnoreCase(request.email()) : userRepository.existsByEmailIgnoreCaseAndIdNot(request.email(), id);
        boolean registrationUsed = id == null ? userRepository.existsByRegistration(request.registration()) : userRepository.existsByRegistrationAndIdNot(request.registration(), id);
        if (emailUsed) throw new BusinessRuleException("O e-mail já está em uso.");
        if (registrationUsed) throw new BusinessRuleException("A matrícula já está em uso.");
    }
    private void applyDepartment(UserAccount target, UserRequest source) {
        target.setEmail(source.email().toLowerCase());
        if (source.departmentId() == null) throw new BusinessRuleException("Técnico deve pertencer a um setor.");
        target.setDepartment(departmentRepository.findById(source.departmentId()).orElseThrow(() -> new ResourceNotFoundException("Setor não encontrado.")));
    }
    public UserResponse toResponse(UserAccount user) { return userMapper.toResponse(user); }
    public void deactivateTechnician(Long id) { UserAccount user=find(id); if(user.getType()!=UserType.TECNICO) throw new BusinessRuleException("Apenas técnicos podem ser desativados."); user.setActive(false); }
}
