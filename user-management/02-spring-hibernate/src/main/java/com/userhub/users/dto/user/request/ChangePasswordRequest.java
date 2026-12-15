package com.userhub.users.dto.user.request;

public record ChangePasswordRequest(String currentPassword, String newPassword) {

    @Override
    public String toString() {
        return "ChangePasswordRequest{currentPassword=***, newPassword=***}";
    }
}
