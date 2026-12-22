package com.k955.subnet.service.impl;

import com.k955.subnet.dtos.UserProfile.DetailedUserProfileResponse;
import com.k955.subnet.dtos.UserProfile.PublicUserProfileResponse;
import com.k955.subnet.dtos.UserProfile.UpdateUserProfileRequest;
import com.k955.subnet.entity.UserProfile;
import com.k955.subnet.enums.UserProfile.AvatarType;
import com.k955.subnet.exception.BadRequestException;
import com.k955.subnet.exception.ErrorCode;
import com.k955.subnet.exception.ResourceNotFoundException;
import com.k955.subnet.exception.PayloadTooLargeException;
import com.k955.subnet.mapper.UserProfileMapper;
import com.k955.subnet.repository.UserProfileRepository;
import com.k955.subnet.security.JwtAuthUtil;
import com.k955.subnet.service.S3StorageService;
import com.k955.subnet.service.UserProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {

    private final UserProfileRepository userProfileRepository;
    private final JwtAuthUtil jwtAuthUtil;
    private final UserProfileMapper userProfileMapper;
    private final S3StorageService s3StorageService;

    @Override
    @Transactional(readOnly = true)
    public DetailedUserProfileResponse getUserProfile() {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        UserProfile userProfile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_PROFILE_NOT_FOUND, "The User Profile associated with your account cannot be loaded at the moment. Try Later!"
                ));

        return userProfileMapper.toDetailedUserProfileResponse(userProfile);
    }

    @Override
    @Transactional
    public DetailedUserProfileResponse updateUserProfile(UpdateUserProfileRequest updateUserProfileRequest) {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        UserProfile userProfile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_PROFILE_NOT_FOUND, "The User Profile associated with your account cannot be loaded at the moment. Try Later!"
                ));

        if(updateUserProfileRequest.username() != null && !updateUserProfileRequest.username().isBlank()) {
            userProfile.setUsername(updateUserProfileRequest.username());
        }

        if (updateUserProfileRequest.bio() != null) {
            userProfile.setBio(
                    updateUserProfileRequest.bio().isBlank() ? null : updateUserProfileRequest.bio().trim()
            );
        }

        if (updateUserProfileRequest.website() != null) {
            userProfile.setWebsite(
                    updateUserProfileRequest.website().isBlank() ? null : updateUserProfileRequest.website().trim()
            );
        }

        if (updateUserProfileRequest.location() != null) {
            userProfile.setLocation(
                    updateUserProfileRequest.location().isBlank() ? null : updateUserProfileRequest.location().trim()
            );
        }

        if (updateUserProfileRequest.customStatus() != null) {
            userProfile.setCustomStatus(
                    updateUserProfileRequest.customStatus().isBlank() ? null : updateUserProfileRequest.customStatus().trim()
            );
        }

        UserProfile saved = userProfileRepository.save(userProfile);

        return userProfileMapper.toDetailedUserProfileResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicUserProfileResponse viewPublicUserProfile(UUID userId) {
        UserProfile userProfile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_PROFILE_NOT_FOUND, "The User Profile associated with your account cannot be loaded at the moment. Try Later!"
                ));

        return userProfileMapper.toPublicUserProfileResponse(userProfile);
    }

    @Override
    @Transactional
    public DetailedUserProfileResponse uploadCustomAvatar(MultipartFile avatar) {
        validateImage(avatar, MAX_AVATAR_SIZE);

        UUID userId = jwtAuthUtil.getCurrentUserId();

        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_PROFILE_NOT_FOUND, "The User Profile associated with your account cannot be loaded at the moment. Try Later!"
                ));

        String oldAvatarKey = profile.getAvatarKey();

        String newAvatarKey = s3StorageService.uploadFile(
                avatar, "user-profiles/avatars/" + profile.getUser().getId()
        );

        try {
            profile.setAvatarKey(newAvatarKey);
            profile.setAvatarType(AvatarType.CUSTOM);

            userProfileRepository.saveAndFlush(profile);
        } catch (RuntimeException exception) {
            s3StorageService.deleteFile(newAvatarKey);
            throw exception;
        }

        if (oldAvatarKey != null) {
            s3StorageService.deleteFile(oldAvatarKey);
        }

        return userProfileMapper.toDetailedUserProfileResponse(profile);
    }

    @Override
    @Transactional
    public void removeCustomAvatar() {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_PROFILE_NOT_FOUND, "The User Profile associated with your account cannot be loaded at the moment. Try Later!"
                ));

        if (profile.getAvatarType() != AvatarType.CUSTOM) {
            return;
        }

        String oldAvatarKey = profile.getAvatarKey();

        profile.setAvatarKey(null);
        profile.setAvatarType(AvatarType.GENERATED);

        userProfileRepository.saveAndFlush(profile);

        if (oldAvatarKey != null) {
            s3StorageService.deleteFile(oldAvatarKey);
        }

    }

    @Override
    @Transactional
    public DetailedUserProfileResponse uploadProfileBanner(MultipartFile profileBanner) {
        validateImage(profileBanner, MAX_BANNER_SIZE);

        UUID userId = jwtAuthUtil.getCurrentUserId();

        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_PROFILE_NOT_FOUND, "The User Profile associated with your account cannot be loaded at the moment. Try Later!"
                ));

        String oldBannerKey = profile.getBannerKey();

        String newBannerKey = s3StorageService.uploadFile(
                profileBanner, "user-profiles/banners/" + profile.getUser().getId()
        );

        try {
            profile.setBannerKey(newBannerKey);
            userProfileRepository.saveAndFlush(profile);
        } catch (RuntimeException exception) {
            s3StorageService.deleteFile(newBannerKey);
            throw exception;
        }

        if (oldBannerKey != null) {
            s3StorageService.deleteFile(oldBannerKey);
        }

        return userProfileMapper.toDetailedUserProfileResponse(profile);
    }

    @Override
    @Transactional
    public void removeProfileBanner() {
        UUID userId = jwtAuthUtil.getCurrentUserId();

        UserProfile profile = userProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.USER_PROFILE_NOT_FOUND, "The User Profile associated with your account cannot be loaded at the moment. Try Later!"
                ));

        String oldBannerKey = profile.getBannerKey();

        if (oldBannerKey == null) {
            return;
        }

        profile.setBannerKey(null);

        userProfileRepository.saveAndFlush(profile);

        s3StorageService.deleteFile(oldBannerKey);
    }

    /// Util Methods

    private static final long MAX_AVATAR_SIZE = 5 * 1024 * 1024; // 5 MB
    private static final long MAX_BANNER_SIZE = 8 * 1024 * 1024; // 8 MB

    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private void validateImage(MultipartFile file, long maxSize) {

        if (file == null || file.isEmpty()) {
            throw new BadRequestException(
                    ErrorCode.EMPTY_FILE, "Choose an image file before uploading."
            );
        }

        if (file.getSize() > maxSize) {
            throw new PayloadTooLargeException(
                    ErrorCode.PAYLOAD_TOO_LARGE, "The image exceeds the maximum allowed file size."
            );
        }

        String contentType = file.getContentType();

        if (contentType == null || !ALLOWED_IMAGE_TYPES.contains(contentType.toLowerCase())) {

            throw new BadRequestException(
                    ErrorCode.INVALID_PARAMETER, "Upload a JPEG, PNG, or WebP image."
            );
        }
    }

}
