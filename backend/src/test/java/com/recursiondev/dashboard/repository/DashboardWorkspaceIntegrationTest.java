
package com.recursiondev.dashboard.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import com.recursiondev.dashboard.entity.Dashboard;
import com.recursiondev.dashboard.entity.User;
import com.recursiondev.dashboard.entity.Workspace;

@DataJpaTest
class DashboardWorkspaceIntegrationTest {

    @Autowired
    private DashboardRepository dashboardRepository;

    @Autowired
    private WorkspaceRepository workspaceRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TestEntityManager entityManager;

    private User userA;
    private User userB;

    private Workspace workspaceA;
    private Workspace workspaceA2;
    private Workspace workspaceB;

    @BeforeEach
    void setUp() {

        // Create two users
        userA = new User();
        userA.setEmail("usera@test.com");
        userA.setPassword("test-password");
        userA = userRepository.saveAndFlush(userA);

        userB = new User();
        userB.setEmail("userb@test.com");
        userB.setPassword("test-password");
        userB = userRepository.saveAndFlush(userB);

        // User A owns two workspaces
        workspaceA = createWorkspace("Development", userA);
        workspaceA2 = createWorkspace("Testing", userA);

        // User B owns a separate workspace
        workspaceB = createWorkspace("Marketing", userB);
    }

    private Workspace createWorkspace(String name, User owner) {

        Workspace workspace = new Workspace();
        workspace.setName(name);
        workspace.setDescription(name + " workspace");
        workspace.setOwner(owner);

        return workspaceRepository.saveAndFlush(workspace);
    }

    private Dashboard createDashboard(
            String title, Workspace workspace) {

        Dashboard dashboard = new Dashboard();
        dashboard.setTitle(title);
        dashboard.setDescription(title + " description");
        dashboard.setWorkspace(workspace);

        return dashboardRepository.saveAndFlush(dashboard);
    }

    // 1. Verify dashboard is saved with the correct workspace
    @Test
    void testDashboardIsAssociatedWithCorrectWorkspace() {

        Dashboard savedDashboard =
                createDashboard("Sales Dashboard", workspaceA);

        entityManager.flush();
        entityManager.clear();

        Dashboard foundDashboard = dashboardRepository
                .findById(savedDashboard.getId())
                .orElseThrow();

        assertNotNull(foundDashboard.getWorkspace());
        assertEquals(
                workspaceA.getId(),
                foundDashboard.getWorkspace().getId());
    }

    // 2. Verify dashboards are filtered by workspace
    @Test
    void testFindDashboardsByWorkspace() {

        createDashboard("Sales Dashboard", workspaceA);
        createDashboard("Inventory Dashboard", workspaceA2);
        createDashboard("Marketing Dashboard", workspaceB);

        List<Dashboard> result = dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_Email(
                        workspaceA.getId(),
                        "usera@test.com");

        assertEquals(1, result.size());
        assertEquals("Sales Dashboard", result.get(0).getTitle());
    }

    // 3. Verify another user cannot retrieve dashboard by owner email
    @Test
    void testDashboardOwnershipIsolation() {

        Dashboard dashboard =
                createDashboard("Private Dashboard", workspaceA);

        Optional<Dashboard> ownerResult = dashboardRepository
                .findByIdAndWorkspace_Owner_Email(
                        dashboard.getId(),
                        "usera@test.com");

        Optional<Dashboard> otherUserResult = dashboardRepository
                .findByIdAndWorkspace_Owner_Email(
                        dashboard.getId(),
                        "userb@test.com");

        assertTrue(ownerResult.isPresent());
        assertTrue(otherUserResult.isEmpty());
    }

    // 4. Verify search is restricted to the requested workspace
    @Test
    void testDashboardSearchWithinWorkspace() {

        createDashboard("Sales Dashboard", workspaceA);
        createDashboard("Sales Analytics", workspaceA2);

        List<Dashboard> result = dashboardRepository
                .findByWorkspace_IdAndWorkspace_Owner_EmailAndTitleContainingIgnoreCase(
                        workspaceA.getId(),
                        "usera@test.com",
                        "Sales");

        assertEquals(1, result.size());
        assertEquals("Sales Dashboard", result.get(0).getTitle());
    }

    // 5. Verify workspace ownership is persisted
    @Test
    void testWorkspaceOwnerRelationship() {

        entityManager.flush();
        entityManager.clear();

        Workspace foundWorkspace = workspaceRepository
                .findById(workspaceA.getId())
                .orElseThrow();

        assertEquals(
                "usera@test.com",
                foundWorkspace.getOwner().getEmail());
    }
}
