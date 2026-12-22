package com.k955.subnet.repository;

import com.k955.subnet.entity.WorkspaceMember;
import com.k955.subnet.enums.WorkspaceMember.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface WorkspaceMemberRepository extends JpaRepository<WorkspaceMember, UUID> {

    Optional<WorkspaceMember> findByWorkspaceIdAndUserId(UUID workspaceId, UUID userId);

    boolean existsByWorkspaceIdAndUserEmail(UUID workspaceId, @NotBlank @Email String email);

    Page<WorkspaceMember> findAllByWorkspaceId(UUID workspaceId, Pageable pageable);

    List<WorkspaceMember> findAllByWorkspaceIdAndRoleIn(UUID workspaceId, Collection<Role> roles);

    boolean existsByWorkspaceIdAndUserId(UUID id, UUID userId);

    void deleteAllByWorkspaceId(UUID workspaceId);

}
