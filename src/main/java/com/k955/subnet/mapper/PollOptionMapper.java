package com.k955.subnet.mapper;

import com.k955.subnet.dtos.Poll.PollOptionRequest;
import com.k955.subnet.entity.PollOption;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PollOptionMapper {

    PollOption toPollOption(PollOptionRequest pollOptionRequest);

}
