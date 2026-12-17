package com.ownly.backend.security;

import java.util.List;

public record UserPrincipal(
        String userId,
        String username,
        String email,
        List<String> roles
) {}
