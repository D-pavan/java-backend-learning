package com.userhub.users.repository.avatar;

import org.springframework.data.jpa.repository.JpaRepository;

import com.userhub.users.model.avatar.AvatarImage;

public interface AvatarImageRepository extends JpaRepository<AvatarImage, Long> {
}
