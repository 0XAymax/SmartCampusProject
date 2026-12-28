package com.demo.smartcampus.classroom.service;

import com.demo.smartcampus.classroom.dto.ClassroomRequest;
import com.demo.smartcampus.classroom.entity.Classroom;
import com.demo.smartcampus.classroom.entity.ClassroomEquipment;
import com.demo.smartcampus.classroom.repository.ClassroomRepository;
import com.demo.smartcampus.common.exception.ClassroomNotFoundException;
import com.demo.smartcampus.user.entity.User;
import com.demo.smartcampus.user.entity.UserRole;
import com.demo.smartcampus.user.service.UserService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ClassroomService {

    private final ClassroomRepository classroomRepository;

    private final UserService userService;

    public ClassroomService(ClassroomRepository classroomRepository, UserService userService) {
        this.classroomRepository = classroomRepository;
        this.userService = userService;
    }

    @Transactional
    public Classroom create(ClassroomRequest request, Authentication authentication) {
        User admin = getAdmin(authentication);
        Classroom classroom = new Classroom(
                request.getName().trim(),
                request.getDepartment().trim(),
                request.getType(),
                request.getCapacity(),
                normalizeDescription(request.getDescription()),
                admin
        );
        classroom.setEquipment(normalizeEquipment(request.getEquipment()));
        return classroomRepository.save(classroom);
    }

    public List<Classroom> findAll() {
        return classroomRepository.findAll();
    }

    public Classroom findById(UUID id) {
        return classroomRepository.findById(id)
                .orElseThrow(() -> new ClassroomNotFoundException(id));
    }

    @Transactional
    public Classroom update(UUID id, ClassroomRequest request) {
        Classroom classroom = findById(id);
        classroom.setName(request.getName().trim());
        classroom.setDepartment(request.getDepartment().trim());
        classroom.setType(request.getType());
        classroom.setCapacity(request.getCapacity());
        classroom.setDescription(normalizeDescription(request.getDescription()));
        classroom.setEquipment(normalizeEquipment(request.getEquipment()));
        return classroomRepository.save(classroom);
    }

    @Transactional
    public void delete(UUID id) {
        Classroom classroom = findById(id);
        classroomRepository.delete(classroom);
    }

    private User getAdmin(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("An authenticated administrator is required");
        }

        User user = userService.findByEmail(authentication.getName())
                .orElseThrow(() -> new AccessDeniedException("Authenticated user was not found"));
        if (user.getRole() != UserRole.ADMINISTRATOR && user.getRole() != UserRole.SUPERADMIN) {
            throw new AccessDeniedException("Only administrators or superadmins can manage classrooms");
        }
        return user;
    }

    private List<ClassroomEquipment> normalizeEquipment(List<ClassroomEquipment> equipment) {
        return equipment == null ? List.of() : equipment.stream().distinct().toList();
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }
}
