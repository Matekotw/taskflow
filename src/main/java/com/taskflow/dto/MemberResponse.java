package com.taskflow.dto;

import com.taskflow.entity.ProjectMember;
import com.taskflow.entity.ProjectRole;

public record MemberResponse(
        Long userId,
        String username,
        ProjectRole role
) {

    public static MemberResponse from(ProjectMember member) {
        return new MemberResponse(member.getUser().getId(), member.getUser().getUsername(), member.getRole());
    }
}
