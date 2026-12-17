package com.ivan.taskflowapi.service;

import com.ivan.taskflowapi.exception.ForbiddenException;
import com.ivan.taskflowapi.models.Project;
import com.ivan.taskflowapi.models.ProjectMember;
import com.ivan.taskflowapi.models.Task;
import com.ivan.taskflowapi.models.User;
import com.ivan.taskflowapi.models.enums.ProjectMemberRole;
import org.springframework.stereotype.Service;

@Service
public class ProjectAuthorizationService {

    public static void verifyUserIsProjectOwner(Project project, User owner) {
        if (!(project.getOwner().getId().equals(owner.getId()))) {
            throw new ForbiddenException("You're not authorized to execute this function");
        }
    }

    public static void ensureTaskBelongsToProject(Task task, Project project) {
        if (!task.getProject().getId().equals(project.getId())) {
            throw new ForbiddenException("Task does not belong to this project");
        }
    }

    public static void validateAdminOrOwner(ProjectMember member) {
        if (member.getRole() != ProjectMemberRole.ADMIN && member.getRole() != ProjectMemberRole.OWNER) {
            throw new ForbiddenException("You must be an admin or owner to perform this action");
        }
    }

    public static void validateProjectOwnerShip(Project project, User owner) {
        if (!project.getOwner().getId().equals(owner.getId())) {
            throw new ForbiddenException("You are not the owner of this project");
        }
    }
}
