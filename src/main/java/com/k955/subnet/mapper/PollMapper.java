package com.k955.subnet.mapper;

import com.k955.subnet.dtos.Poll.PollResponse;
import com.k955.subnet.entity.Poll;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PollMapper {

    PollResponse toPollResponse(Poll poll);

}
