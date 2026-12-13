
package com.recursiondev.dashboard.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.recursiondev.dashboard.entity.Workspace;
import com.recursiondev.dashboard.security.JwtService;
import com.recursiondev.dashboard.service.WorkspaceService;

@WebMvcTest(WorkspaceController.class)
class WorkspaceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WorkspaceService workspaceService;

    @MockBean
    private JwtService jwtService;

    @Test
    void testCreateWorkspace() throws Exception {

        Workspace workspace = new Workspace();
        workspace.setName("Test Workspace");
        workspace.setDescription("Testing workspace");

        when(workspaceService.createWorkspace(
                "Test Workspace", "Testing workspace", "usera@test.com"))
                .thenReturn(workspace);

        mockMvc.perform(post("/api/workspaces")
                .with(csrf())
                .with(user("usera@test.com"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Test Workspace",
                            "description": "Testing workspace"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Workspace"));

        verify(workspaceService).createWorkspace(
                "Test Workspace", "Testing workspace", "usera@test.com");
    }

    @Test
    void testGetAllWorkspaces() throws Exception {

        Workspace workspace = new Workspace();
        workspace.setName("Test Workspace");
        workspace.setDescription("Testing workspace");

        when(workspaceService.getAllWorkspaces("usera@test.com"))
                .thenReturn(List.of(workspace));

        mockMvc.perform(get("/api/workspaces")
                .with(user("usera@test.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Test Workspace"));
    }

    @Test
    void testGetWorkspaceById() throws Exception {

        Workspace workspace = new Workspace();
        workspace.setName("Test Workspace");
        workspace.setDescription("Testing workspace");

        when(workspaceService.getWorkspaceById(1L, "usera@test.com"))
                .thenReturn(workspace);

        mockMvc.perform(get("/api/workspaces/1")
                .with(user("usera@test.com")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Workspace"));
    }

    @Test
    void testUpdateWorkspace() throws Exception {

        Workspace workspace = new Workspace();
        workspace.setName("Updated Workspace");
        workspace.setDescription("Updated description");

        when(workspaceService.updateWorkspace(
                1L, "Updated Workspace", "Updated description", "usera@test.com"))
                .thenReturn(workspace);

        mockMvc.perform(put("/api/workspaces/1")
                .with(csrf())
                .with(user("usera@test.com"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "name": "Updated Workspace",
                            "description": "Updated description"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated Workspace"));
    }

    @Test
    void testDeleteWorkspace() throws Exception {

        doNothing().when(workspaceService)
                .deleteWorkspace(1L, "usera@test.com");

        mockMvc.perform(delete("/api/workspaces/1")
                .with(csrf())
                .with(user("usera@test.com")))
                .andExpect(status().isNoContent());

        verify(workspaceService).deleteWorkspace(1L, "usera@test.com");
    }
}
