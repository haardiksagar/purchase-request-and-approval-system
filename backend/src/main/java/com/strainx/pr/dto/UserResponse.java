package com.strainx.pr.dto;

import com.strainx.pr.model.enums.UserRole;

public record UserResponse(Long id, String fullName, UserRole role) {}
