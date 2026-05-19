package org.project.projectstep1zanix.Security;

import java.util.List;

import org.project.projectstep1zanix.Users.Role;

public record WhoAmIResponse(
        Long userId,
        Long guestId,
        Long managerId,
        String username,
        String email,
        Role role,
        List<Role> roles
) {
}
