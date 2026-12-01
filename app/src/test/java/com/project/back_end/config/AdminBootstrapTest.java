package com.project.back_end.config;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.project.back_end.models.Admin;
import com.project.back_end.repo.AdminRepository;
import org.junit.jupiter.api.Test;

class AdminBootstrapTest {
    private final AdminRepository admins = mock(AdminRepository.class);
    private final AdminBootstrap bootstrap = new AdminBootstrap();

    @Test
    void createsFirstAdminOnlyWhenConfiguredAndDatabaseIsEmpty() throws Exception {
        bootstrap.initializeAdmin(admins, "admin", "example-password").run(null);
        verify(admins).save(any(Admin.class));
        reset(admins);
        when(admins.count()).thenReturn(1L);
        bootstrap.initializeAdmin(admins, "admin", "example-password").run(null);
        verify(admins, never()).save(any(Admin.class));
    }

    @Test
    void rejectsIncompleteConfiguration() {
        assertThrows(IllegalStateException.class,
                () -> bootstrap.initializeAdmin(admins, "admin", "").run(null));
        verifyNoInteractions(admins);
    }
}
