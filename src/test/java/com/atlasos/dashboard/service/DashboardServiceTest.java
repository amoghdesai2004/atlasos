
package com.atlasos.dashboard.service;

import com.atlasos.dashboard.dto.DashboardResponse;
import com.atlasos.dashboard.dto.EngineerWorkloadResponse;

import com.atlasos.project.entity.ProjectStatus;
import com.atlasos.project.repository.ProjectRepository;

import com.atlasos.task.entity.TaskStatus;
import com.atlasos.task.entity.TaskPriority;
import com.atlasos.task.repository.TaskRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private DashboardService dashboardService;

    // TEST 1: RETURN COMPLETE DASHBOARD STATISTICS
    @Test
    void shouldReturnCompleteDashboardStatistics() {

        UUID engineerId = UUID.randomUUID();

        // Project statistics
        when(projectRepository.count()).thenReturn(2L);

        when(projectRepository.countProjectsByStatus())
                .thenReturn(List.<Object[]>of(
                        new Object[]{ProjectStatus.ACTIVE, 1L},
                        new Object[]{ProjectStatus.PLANNED, 1L}
                ));

        // Task statistics
        when(taskRepository.count()).thenReturn(4L);

        when(taskRepository.countTasksByStatus())
                .thenReturn(List.<Object[]>of(
                        new Object[]{TaskStatus.TODO, 1L},
                        new Object[]{TaskStatus.IN_PROGRESS, 1L},
                        new Object[]{TaskStatus.DONE, 2L}
                ));

        when(taskRepository.countTasksByPriority())
                .thenReturn(List.<Object[]>of(
                        new Object[]{TaskPriority.HIGH, 2L},
                        new Object[]{TaskPriority.MEDIUM, 1L},
                        new Object[]{TaskPriority.LOW, 1L}
                ));

        when(taskRepository.countOverdueTasks(
                any(LocalDate.class),
                eq(TaskStatus.DONE)
        )).thenReturn(1L);

        when(taskRepository.countTasksByAssignee())
                .thenReturn(List.<Object[]>of(
                        new Object[]{engineerId, "Amogh", 3L}
                ));

        // Execute
        DashboardResponse result = dashboardService.getDashboard();

        // Verify project statistics
        assertEquals(
                2L,
                result.projectStatistics().totalProjects()
        );

        assertEquals(
                1L,
                result.projectStatistics()
                        .projectsByStatus()
                        .get(ProjectStatus.ACTIVE)
        );

        assertEquals(
                1L,
                result.projectStatistics()
                        .projectsByStatus()
                        .get(ProjectStatus.PLANNED)
        );

        assertEquals(
                0L,
                result.projectStatistics()
                        .projectsByStatus()
                        .get(ProjectStatus.COMPLETED)
        );

        // Verify task statistics
        assertEquals(
                4L,
                result.taskStatistics().totalTasks()
        );

        assertEquals(
                1L,
                result.taskStatistics()
                        .tasksByStatus()
                        .get(TaskStatus.TODO)
        );

        assertEquals(
                2L,
                result.taskStatistics()
                        .tasksByStatus()
                        .get(TaskStatus.DONE)
        );

        assertEquals(
                2L,
                result.taskStatistics()
                        .tasksByPriority()
                        .get(TaskPriority.HIGH)
        );

        // Verify overdue tasks
        assertEquals(
                1L,
                result.taskStatistics().overdueTasks()
        );

        // 2 completed out of 4 tasks = 50%
        assertEquals(
                50.0,
                result.taskStatistics().completionRate()
        );

        // Verify engineer workload
        assertEquals(1, result.engineerWorkload().size());

        EngineerWorkloadResponse engineer =
                result.engineerWorkload().get(0);

        assertEquals(engineerId, engineer.engineerId());
        assertEquals("Amogh", engineer.engineerName());
        assertEquals(3L, engineer.assignedTasks());
    }

    // TEST 2: HANDLE EMPTY DATABASE
    @Test
    void shouldReturnZeroStatisticsWhenDatabaseIsEmpty() {

        when(projectRepository.count()).thenReturn(0L);

        when(projectRepository.countProjectsByStatus())
                .thenReturn(List.of());

        when(taskRepository.count()).thenReturn(0L);

        when(taskRepository.countTasksByStatus())
                .thenReturn(List.of());

        when(taskRepository.countTasksByPriority())
                .thenReturn(List.of());

        when(taskRepository.countOverdueTasks(
                any(LocalDate.class),
                eq(TaskStatus.DONE)
        )).thenReturn(0L);

        when(taskRepository.countTasksByAssignee())
                .thenReturn(List.of());

        DashboardResponse result = dashboardService.getDashboard();

        assertEquals(
                0L,
                result.projectStatistics().totalProjects()
        );

        assertEquals(
                0L,
                result.taskStatistics().totalTasks()
        );

        assertEquals(
                0.0,
                result.taskStatistics().completionRate()
        );

        assertEquals(
                0L,
                result.taskStatistics().overdueTasks()
        );

        assertTrue(result.engineerWorkload().isEmpty());

        // Every project status should be initialized to zero
        for (ProjectStatus status : ProjectStatus.values()) {
            assertEquals(
                    0L,
                    result.projectStatistics()
                            .projectsByStatus()
                            .get(status)
            );
        }

        // Every task status should be initialized to zero
        for (TaskStatus status : TaskStatus.values()) {
            assertEquals(
                    0L,
                    result.taskStatistics()
                            .tasksByStatus()
                            .get(status)
            );
        }

        // Every priority should be initialized to zero
        for (TaskPriority priority : TaskPriority.values()) {
            assertEquals(
                    0L,
                    result.taskStatistics()
                            .tasksByPriority()
                            .get(priority)
            );
        }
    }

    // TEST 3: RETURN EMPTY ENGINEER WORKLOAD
    @Test
    void shouldReturnEmptyEngineerWorkloadWhenNoTasksAreAssigned() {

        when(projectRepository.count()).thenReturn(0L);

        when(projectRepository.countProjectsByStatus())
                .thenReturn(List.of());

        when(taskRepository.count()).thenReturn(0L);

        when(taskRepository.countTasksByStatus())
                .thenReturn(List.of());

        when(taskRepository.countTasksByPriority())
                .thenReturn(List.of());

        when(taskRepository.countOverdueTasks(
                any(LocalDate.class),
                eq(TaskStatus.DONE)
        )).thenReturn(0L);

        when(taskRepository.countTasksByAssignee())
                .thenReturn(List.of());

        DashboardResponse result = dashboardService.getDashboard();

        assertNotNull(result.engineerWorkload());
        assertTrue(result.engineerWorkload().isEmpty());

        verify(taskRepository).countTasksByAssignee();
    }
}
