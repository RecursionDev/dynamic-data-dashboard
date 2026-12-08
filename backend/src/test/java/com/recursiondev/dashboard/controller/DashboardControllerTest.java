
package com.recursiondev.dashboard.controller;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.recursiondev.dashboard.dto.request.DashboardRequest;
import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.security.JwtService;
import com.recursiondev.dashboard.service.DashboardService;

import jakarta.persistence.EntityNotFoundException;

@WebMvcTest(DashboardController.class)
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DashboardService dashboardService;

    @MockBean
    private JwtService jwtService;

    private Dashboard createDashboard(String title) {

        Workspace workspace = new Workspace();
        workspace.setName("User A Workspace");
        workspace.setDescription("Testing workspace");

        ReflectionTestUtils.setField(workspace, "id", 5L);

        Dashboard dashboard = new Dashboard();
        dashboard.setTitle(title);
        dashboard.setDescription("Testing dashboard");
        dashboard.setWorkspace(workspace);
        dashboard.setWorkspaceId(5L);

        return dashboard;
    }
    @Test
    void testCreateDashboard() throws Exception {

        Dashboard dashboard = createDashboard("User A Dashboard");

        when(dashboardService.createDashboard(
                any(DashboardRequest.class), eq(5L), eq("usera@test.com")))
                .thenReturn(dashboard);

        mockMvc.perform(post("/api/dashboards/workspace/5")
                .with(csrf())
                .with(user("usera@test.com"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "title": "User A Dashboard",
                            "description": "Testing dashboard"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("User A Dashboard"))
                .andExpect(jsonPath("$.workspaceId").value(5));

        verify(dashboardService).createDashboard(
                any(DashboardRequest.class), eq(5L), eq("usera@test.com"));
    }

    @Test
    void testGetAllDashboards() throws Exception {

        when(dashboardService.getAllDashboards(5L, "usera@test.com"))
                .thenReturn(List.of(createDashboard("User A Dashboard")));

        mockMvc.perform(get("/api/dashboards/workspace/5")
                .with(user("usera@test.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("User A Dashboard"))
                .andExpect(jsonPath("$[0].workspaceId").value(5));
    }

    @Test
    void testGetDashboardById() throws Exception {

        when(dashboardService.getDashboardById(6L, "usera@test.com"))
                .thenReturn(createDashboard("User A Dashboard"));

        mockMvc.perform(get("/api/dashboards/6")
                .with(user("usera@test.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("User A Dashboard"));
    }

    @Test
    void testGetDashboardByIdNotFound() throws Exception {

        when(dashboardService.getDashboardById(6L, "userb@test.com"))
                .thenThrow(new EntityNotFoundException("Dashboard not found"));

        mockMvc.perform(get("/api/dashboards/6")
                .with(user("userb@test.com")))
                .andExpect(status().isNotFound());
    }

    @Test
    void testUpdateDashboard() throws Exception {

        when(dashboardService.updateDashboard(
                eq(6L), any(DashboardRequest.class), eq("usera@test.com")))
                .thenReturn(createDashboard("Updated Dashboard"));

        mockMvc.perform(put("/api/dashboards/6")
                .with(csrf())
                .with(user("usera@test.com"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "title": "Updated Dashboard",
                            "description": "Updated description"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Updated Dashboard"));
    }

    @Test
    void testDeleteDashboard() throws Exception {

        doNothing().when(dashboardService)
                .deleteDashboard(6L, "usera@test.com");

        mockMvc.perform(delete("/api/dashboards/6")
                .with(csrf())
                .with(user("usera@test.com")))
                .andExpect(status().isOk());

        verify(dashboardService).deleteDashboard(6L, "usera@test.com");
    }
}
