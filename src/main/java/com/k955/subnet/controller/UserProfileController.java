package com.k955.subnet.controller;

import com.k955.subnet.dtos.UserProfile.DetailedUserProfileResponse;
import com.k955.subnet.dtos.UserProfile.PublicUserProfileResponse;
import com.k955.subnet.dtos.UserProfile.UpdateUserProfileRequest;
import com.k955.subnet.service.UserProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;

    @GetMapping("/me")
    public ResponseEntity<DetailedUserProfileResponse> getUserProfile() {
        return ResponseEntity.ok(userProfileService.getUserProfile());
    }

    @PatchMapping("/me")
    public ResponseEntity<DetailedUserProfileResponse> updateUserProfile(@Valid @RequestBody UpdateUserProfileRequest updateUserProfileRequest) {
        return ResponseEntity.ok(userProfileService.updateUserProfile(updateUserProfileRequest));
    }

    @GetMapping("/{userId}/profile")
    public ResponseEntity<PublicUserProfileResponse> viewPublicUserProfile(@PathVariable UUID userId) {
        return ResponseEntity.ok(userProfileService.viewPublicUserProfile(userId));
    }

    @PutMapping(
            value = "/me/avatar",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<DetailedUserProfileResponse> uploadCustomAvatar(@RequestPart("avatar") MultipartFile avatar) {
        return ResponseEntity.ok(userProfileService.uploadCustomAvatar(avatar));
    }

    @DeleteMapping("/me/avatar")
    public ResponseEntity<Void> removeCustomAvatar() {
        userProfileService.removeCustomAvatar();
        return ResponseEntity.noContent().build();
    }

    @PutMapping(
            value = "/me/banner",
            consumes = MediaType.MULTIPART_FORM_DATA_VALUE
    )
    public ResponseEntity<DetailedUserProfileResponse> uploadProfileBanner(@RequestPart("profileBanner") MultipartFile profileBanner) {
        return ResponseEntity.ok(userProfileService.uploadProfileBanner(profileBanner));
    }

    @DeleteMapping("/me/banner")
    public ResponseEntity<Void> removeProfileBanner() {
        userProfileService.removeProfileBanner();
        return ResponseEntity.noContent().build();
    }

}
