package com.k955.subnet.mapper;

import com.k955.subnet.dtos.UserProfile.DetailedUserProfileResponse;
import com.k955.subnet.dtos.UserProfile.PublicUserProfileResponse;
import com.k955.subnet.entity.UserProfile;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserProfileMapper {

    DetailedUserProfileResponse toDetailedUserProfileResponse(UserProfile userProfile);

    PublicUserProfileResponse toPublicUserProfileResponse(UserProfile userProfile);

}
