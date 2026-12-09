package com.k955.subnet.mapper;

import com.k955.subnet.dtos.Board.BoardDocumentResponse;
import com.k955.subnet.dtos.Board.BoardResponse;
import com.k955.subnet.dtos.Board.BoardVersionResponse;
import com.k955.subnet.entity.BoardDocument;
import com.k955.subnet.entity.BoardVersion;
import com.k955.subnet.entity.WorkspaceBoard;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BoardMapper {

    @Mapping(source = "board.workspace.id", target = "workspaceId")
    @Mapping(source = "board.createdBy.id", target = "createdById")
    @Mapping(source = "board.createdBy.name", target = "createdByName")
    @Mapping(source = "latestRevision", target = "latestRevision")
    BoardResponse toBoardResponse(WorkspaceBoard board, Long latestRevision);

    @Mapping(source = "board.id", target = "boardId")
    @Mapping(source = "updatedBy.id", target = "updatedBy")
    BoardDocumentResponse toBoardDocumentResponse(BoardDocument document);

    @Mapping(source = "board.id", target = "boardId")
    @Mapping(source = "createdBy.id", target = "createdBy")
    BoardVersionResponse toBoardVersionResponse(BoardVersion version);
}
