package com.k955.subnet.service;

import com.k955.subnet.dtos.UserProfile.DetailedUserProfileResponse;
import com.k955.subnet.dtos.UserProfile.PublicUserProfileResponse;
import com.k955.subnet.dtos.UserProfile.UpdateUserProfileRequest;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface UserProfileService {

    DetailedUserProfileResponse getUserProfile();

    DetailedUserProfileResponse updateUserProfile(@Valid UpdateUserProfileRequest updateUserProfileRequest);

    PublicUserProfileResponse viewPublicUserProfile(UUID userId);

    DetailedUserProfileResponse uploadCustomAvatar(MultipartFile avatar);

    void removeCustomAvatar();

    DetailedUserProfileResponse uploadProfileBanner(MultipartFile profileBanner);

    void removeProfileBanner();

}
