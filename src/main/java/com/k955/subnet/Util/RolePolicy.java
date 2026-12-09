package com.k955.subnet.Util;

import com.k955.subnet.enums.WorkspaceMember.Role;
import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class RolePolicy {

    public boolean canInvite(Role inviter, Role invitee) {
        return switch (inviter) {
            case OWNER -> Set.of(Role.ADMIN, Role.MEMBER).contains(invitee);
            case ADMIN -> Set.of(Role.MEMBER).contains(invitee);
            case MEMBER -> false;
        };
    }

    public boolean canRemoveMember(Role remover, Role toBeRemoved) {
        return switch (remover) {
            case OWNER -> Set.of(Role.ADMIN, Role.MEMBER).contains(toBeRemoved);
            case ADMIN -> Set.of(Role.MEMBER).contains(toBeRemoved);
            case MEMBER -> false;
        };
    }

    public boolean canPinMessage(com.k955.subnet.enums.ChannelMember.Role role) {
        return switch (role) {
            case ADMIN, MODERATOR -> true;
            case MEMBER -> false;
        };
    }

    public boolean canCreateWorkspaceEvent(Role role) {
        return switch (role) {
            case ADMIN, OWNER -> true;
            case MEMBER -> false;
        };
    }

    public boolean canEditEventStatus(Role role) {
        return switch (role) {
            case ADMIN, OWNER -> true;
            case MEMBER -> false;
        };
    }

    public boolean canManageMeetings(Role role) {
        return switch (role) {
            case ADMIN, OWNER -> true;
            case MEMBER -> false;
        };
    }

    public boolean canManageBoard(Role role, boolean isCreator) {
        if (isCreator) {
            return true;
        }
        return switch (role) {
            case ADMIN, OWNER -> true;
            case MEMBER -> false;
        };
    }

    public boolean canDeleteBoard(Role role) {
        return switch (role) {
            case ADMIN, OWNER -> true;
            case MEMBER -> false;
        };
    }

}
