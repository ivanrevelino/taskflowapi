package com.ivan.taskflowapi.service;

import com.ivan.taskflowapi.dto.task.TaskRequestDTO;
import com.ivan.taskflowapi.dto.task.TaskResponseDTO;
import com.ivan.taskflowapi.exception.BadRequestException;
import com.ivan.taskflowapi.exception.ForbiddenException;
import com.ivan.taskflowapi.exception.ResourceNotFoundException;
import com.ivan.taskflowapi.mapper.TaskMapper;
import com.ivan.taskflowapi.models.Project;
import com.ivan.taskflowapi.models.ProjectMember;
import com.ivan.taskflowapi.models.Task;
import com.ivan.taskflowapi.models.User;
import com.ivan.taskflowapi.models.enums.ProjectMemberRole;
import com.ivan.taskflowapi.models.enums.TaskStatus;
import com.ivan.taskflowapi.repository.ProjectMemberRepository;
import com.ivan.taskflowapi.repository.TaskRepository;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    private final TaskRepository repository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TaskMapper taskMapper;
    private final ProjectService projectService;
    private final UserService userService;
    private final AIService aiService;

    public String summarizeTask(Long projectId, Long taskId) {
        Task task = findTaskForAi(projectId, taskId);
        String prompt = aiService.summarizeTask(task);
        return aiService.ask(prompt);
    }

    public String explainTask(Long projectId, Long taskId) {
        Task task = findTaskForAi(projectId, taskId);
        String prompt = aiService.explainTask(task);
        return aiService.ask(prompt);
    }

    public Page<TaskResponseDTO> findAll(Long projectId, Pageable pageable) {

        User user = userService.getAuthenticatedUser();
        Project project = projectService.findById(projectId);

        ensureUserIsMember(project, user);

        return repository.findByProjectId(projectId, pageable).map(taskMapper::toDTO);
    }

    public Page<TaskResponseDTO> findByStatus(TaskStatus status, Long projectId, Pageable pageable) {
        Project project = projectService.findById(projectId);
        User user = userService.getAuthenticatedUser();

        ensureUserIsMember(project, user);

        return repository.findByProjectIdAndStatus(projectId, status, pageable).map(taskMapper::toDTO);
    }

    @Transactional
    public TaskResponseDTO create(@Valid TaskRequestDTO request, Long projectId) {

        User user = userService.getAuthenticatedUser();
        Project project = projectService.findById(projectId);

        ProjectMember member = projectMemberRepository.findByProjectIdAndUser(projectId, user)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        if (!(member.getRole() == ProjectMemberRole.OWNER || member.getRole() == ProjectMemberRole.ADMIN)) {
            throw new ForbiddenException();
        }

        Task taskToBeSaved = Task.builder()
                .title(request.title())
                .description(request.description())
                .status(TaskStatus.TO_DO)
                .project(project).build();

        Task saved = repository.save(taskToBeSaved);

        log.info("CREATION SUCCESS - User(id: {}, username: {}) created Task(id: {}, title: {}) for Project(id: {}, name: {})",
                user.getId(), user.getUsername(), saved.getId(), saved.getTitle(), project.getId(), project.getName());

        return taskMapper.toDTO(saved);
    }

    @Transactional
    public TaskResponseDTO update(Long projectId, Long taskId, TaskRequestDTO request) {
        User user = userService.getAuthenticatedUser();
        Project project = projectService.findById(projectId);

        ProjectMember member = projectMemberRepository.findByProjectIdAndUser(project.getId(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        validateAdminOrOwner(member);

        Task task = findById(taskId);
        taskMapper.updateFromDTO(request, task);

        Task saved = repository.save(task);

        log.info("UPDATE SUCCESS - User(id: {}, username: {}) updated Task(id: {}, title: {}) for Project(id: {}, name: {})",
                user.getId(), user.getUsername(), saved.getId(), saved.getTitle(), project.getId(), project.getName());

        return taskMapper.toDTO(task);
    }

    @Transactional
    public void claim(Long projectId, Long taskId) {

        User user = userService.getAuthenticatedUser();
        Project project = projectService.findById(projectId);
        Task task = repository.findByIdForUpdate(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task Not Found"));

        ensureTaskBelongsToProject(task, project);

        if (task.getAssignee() != null) {
            throw new BadRequestException("This task is being assigned");
        }

        if (task.getStatus() != TaskStatus.TO_DO) {
            throw new BadRequestException("Only tasks with TO_DO status can be claimed");
        }

        task.setAssignee(user);
        task.setStatus(TaskStatus.IN_PROGRESS);

        repository.save(task);

    }

    @Transactional
    public void release(Long projectId, Long taskId) {

        User user = userService.getAuthenticatedUser();
        Project project = projectService.findById(projectId);
        Task task = this.findById(taskId);

        ensureTaskBelongsToProject(task, project);

        if (task.getAssignee() == null) {
            throw new BadRequestException("This task has no assignee");
        }

        if (!task.getAssignee().equals(user)) {
            throw new ForbiddenException("You cannot release this task. Because you're not the claimer");
        }

        task.setAssignee(null);
        task.setStatus(TaskStatus.TO_DO);

        repository.save(task);
    }

    @Transactional
    public void completeTask(Long projectId, Long taskId) {
        User user = userService.getAuthenticatedUser();
        Project project = projectService.findById(projectId);
        Task task = findById(taskId);

        ensureTaskBelongsToProject(task, project);
        ensureUserIsMember(project, user);

        if (task.getAssignee() == null) {
            throw new BadRequestException("This task has no assignee");
        }

        if (!task.getAssignee().equals(user)) {
            throw new ForbiddenException("You cannot complete this task. Because you're not the claimer");
        }

        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletedAt(LocalDateTime.now());
        repository.save(task);
    }

    public Task findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task Not Found"));
    }

    private Task findTaskForAi(Long projectId, Long taskId) {
        User user = userService.getAuthenticatedUser();
        Project project = projectService.findById(projectId);
        ensureUserIsMember(project, user);

        Task task = findById(taskId);
        ensureTaskBelongsToProject(task, project);
        return task;
    }

    public void delete(Long taskId, Long projectId) {
        User user = userService.getAuthenticatedUser();
        Project project = projectService.findById(projectId);

        ProjectMember member = projectMemberRepository.findByProjectIdAndUser(project.getId(), user)
                .orElseThrow(() -> new ResourceNotFoundException("Member not found"));

        if (member.getRole() != ProjectMemberRole.OWNER && member.getRole() != ProjectMemberRole.ADMIN) {
            throw new ForbiddenException("You are not authorized to delete tasks in this project");
        }

        Task taskToBeDeleted = findById(taskId);

        ensureTaskBelongsToProject(taskToBeDeleted, project);

        repository.delete(taskToBeDeleted);
    }

    private static void ensureTaskBelongsToProject(Task task, Project project) {
        if (!task.getProject().getId().equals(project.getId())) {
            throw new ForbiddenException("Task does not belong to this project");
        }
    }

    private static void validateAdminOrOwner(ProjectMember member) {
        if (member.getRole() != ProjectMemberRole.ADMIN && member.getRole() != ProjectMemberRole.OWNER) {
            throw new ForbiddenException();
        }
    }

    private void ensureUserIsMember(Project project, User user) {
        if (!(projectMemberRepository.existsByProjectIdAndUserId(project.getId(), user.getId()))) {
            throw new ResourceNotFoundException("Member not found");
        }
    }
}
