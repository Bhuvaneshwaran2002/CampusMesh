package com.campusmesh.config;

import com.campusmesh.service.UserService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AdminBootstrapRunnerTest {
    private final UserService userService = mock(UserService.class);

    @Test
    void provisionsAdminThroughUserService() {
        when(userService.createUser("admin", "secret", "Admin Person", "ADMIN"))
                .thenReturn(1);

        new AdminBootstrapRunner(userService, "admin", "secret", "Admin Person")
                .run(null);

        verify(userService).createUser("admin", "secret", "Admin Person", "ADMIN");
    }

    @Test
    void refusesMissingConfigurationWithoutCallingService() {
        AdminBootstrapRunner runner = new AdminBootstrapRunner(userService, "", "secret", "Admin Person");

        assertThrows(IllegalStateException.class, () -> runner.run(null));

        verify(userService, never()).createUser("", "secret", "Admin Person", "ADMIN");
    }

    @Test
    void refusesExistingUsername() {
        when(userService.createUser("admin", "secret", "Admin Person", "ADMIN"))
                .thenReturn(-5);

        assertThrows(IllegalStateException.class,
                () -> new AdminBootstrapRunner(userService, "admin", "secret", "Admin Person").run(null));
    }

    @Test
    void bootstrapSkipsAnExistingAdministrator(){
        when(userService.hasAdministrator()).thenReturn(true);
        new AdminBootstrapRunner(userService,"another","test fixture","Another").run(null);
        verify(userService,never()).createUser("another","test fixture","Another","ADMIN");
    }
}
