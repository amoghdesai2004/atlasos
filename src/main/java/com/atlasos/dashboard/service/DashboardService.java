
package com.atlasos.dashboard.service;

import com.atlasos.dashboard.dto.DashboardResponse;
import com.atlasos.dashboard.dto.EngineerWorkloadResponse;
import com.atlasos.dashboard.dto.ProjectStatisticsResponse;
import com.atlasos.dashboard.dto.TaskStatisticsResponse;

import com.atlasos.project.entity.ProjectStatus;
import com.atlasos.project.repository.ProjectRepository;

import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.repository.TaskRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DashboardService {

    private final ProjectRepository projectRepository;
    private final TaskRepository taskRepository;

    public DashboardService(
            ProjectRepository projectRepository,
            TaskRepository taskRepository) {
        this.projectRepository = projectRepository;
        this.taskRepository = taskRepository;
    }

    @Transactional(readOnly = true)
    public DashboardResponse getDashboard() {

        ProjectStatisticsResponse projectStatistics =
                getProjectStatistics();

        TaskStatisticsResponse taskStatistics =
                getTaskStatistics();

        List<EngineerWorkloadResponse> engineerWorkload =
                getEngineerWorkload();

        return new DashboardResponse(
                projectStatistics,
                taskStatistics,
                engineerWorkload
        );
    }

    private ProjectStatisticsResponse getProjectStatistics() {

        long totalProjects = projectRepository.count();

        Map<ProjectStatus, Long> projectsByStatus =
                new EnumMap<>(ProjectStatus.class);

        // Initialize every status with zero
        for (ProjectStatus status : ProjectStatus.values()) {
            projectsByStatus.put(status, 0L);
        }

        List<Object[]> results =
                projectRepository.countProjectsByStatus();

        for (Object[] row : results) {
            ProjectStatus status = (ProjectStatus) row[0];
            Long count = ((Number) row[1]).longValue();

            projectsByStatus.put(status, count);
        }

        return new ProjectStatisticsResponse(
                totalProjects,
                projectsByStatus
        );
    }

    private TaskStatisticsResponse getTaskStatistics() {

        long totalTasks = taskRepository.count();

        Map<TaskStatus, Long> tasksByStatus =
                new EnumMap<>(TaskStatus.class);

        Map<TaskPriority, Long> tasksByPriority =
                new EnumMap<>(TaskPriority.class);

        // Initialize all task statuses with zero
        for (TaskStatus status : TaskStatus.values()) {
            tasksByStatus.put(status, 0L);
        }

        // Initialize all task priorities with zero
        for (TaskPriority priority : TaskPriority.values()) {
            tasksByPriority.put(priority, 0L);
        }

        // Get task counts grouped by status
        List<Object[]> statusResults =
                taskRepository.countTasksByStatus();

        for (Object[] row : statusResults) {
            TaskStatus status = (TaskStatus) row[0];
            Long count = ((Number) row[1]).longValue();

            tasksByStatus.put(status, count);
        }

        // Get task counts grouped by priority
        List<Object[]> priorityResults =
                taskRepository.countTasksByPriority();

        for (Object[] row : priorityResults) {
            TaskPriority priority = (TaskPriority) row[0];
            Long count = ((Number) row[1]).longValue();

            tasksByPriority.put(priority, count);
        }

        // Calculate overdue tasks
        long overdueTasks = taskRepository.countOverdueTasks(
                LocalDate.now(),
                TaskStatus.DONE
        );

        // Calculate completion percentage
        long completedTasks =
                tasksByStatus.get(TaskStatus.DONE);

        double completionRate = totalTasks == 0
                ? 0.0
                : (completedTasks * 100.0) / totalTasks;

        return new TaskStatisticsResponse(
                totalTasks,
                tasksByStatus,
                tasksByPriority,
                overdueTasks,
                completionRate
        );
    }

    private List<EngineerWorkloadResponse> getEngineerWorkload() {

        List<Object[]> results =
                taskRepository.countTasksByAssignee();

        List<EngineerWorkloadResponse> workload =
                new ArrayList<>();

        for (Object[] row : results) {

            UUID engineerId = (UUID) row[0];
            String engineerName = (String) row[1];
            long assignedTasks = ((Number) row[2]).longValue();

            workload.add(
                    new EngineerWorkloadResponse(
                            engineerId,
                            engineerName,
                            assignedTasks
                    )
            );
        }

        return workload;
    }
}
