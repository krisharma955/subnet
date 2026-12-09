package com.k955.subnet.repository;

import com.k955.subnet.entity.WorkspaceBoard;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface WorkspaceBoardRepository extends JpaRepository<WorkspaceBoard, UUID> {

    List<WorkspaceBoard> findAllByWorkspaceId(UUID workspaceId);

    Page<WorkspaceBoard> findAllByWorkspaceId(UUID workspaceId, Pageable pageable);

    Page<WorkspaceBoard> findAllByWorkspaceIdAndNameContainingIgnoreCase(UUID workspaceId, String name, Pageable pageable);

    Optional<WorkspaceBoard> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    @Query("SELECT b FROM WorkspaceBoard b JOIN FETCH b.createdBy JOIN FETCH b.workspace WHERE b.id = :id AND b.workspace.id = :workspaceId")
    Optional<WorkspaceBoard> findByIdAndWorkspaceIdWithDetails(@Param("id") UUID id, @Param("workspaceId") UUID workspaceId);
}
