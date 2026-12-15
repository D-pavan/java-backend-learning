package com.userhub.users.repository.avatar;

import org.springframework.data.jpa.repository.JpaRepository;

import com.userhub.users.model.avatar.Avatar;

public interface AvatarRepository extends JpaRepository<Avatar, Long> {
}
