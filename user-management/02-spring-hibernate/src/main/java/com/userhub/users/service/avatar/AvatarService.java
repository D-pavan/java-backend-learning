package com.userhub.users.service.avatar;

import java.time.Clock;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authorization.method.HandleAuthorizationDenied;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.userhub.users.aop.logging.LogEvent;
import com.userhub.users.dto.avatar.response.AvatarContent;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.exception.avatar.AvatarNotFoundException;
import com.userhub.users.exception.user.UserNotFoundException;
import com.userhub.users.mapper.user.UserMapper;
import com.userhub.users.model.avatar.Avatar;
import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.avatar.AvatarImageRepository;
import com.userhub.users.repository.avatar.AvatarRepository;
import com.userhub.users.repository.user.UserRepository;
import com.userhub.users.security.access.DeniedMessage;
import com.userhub.users.security.access.DeniedMessageHandler;
import com.userhub.users.validation.avatar.AvatarPolicy;

/** Profile pictures. Old ones are removed through orphanRemoval on User.avatar. */
@Service
@Transactional
@HandleAuthorizationDenied(handlerClass = DeniedMessageHandler.class)
public class AvatarService {

    private final UserRepository userRepository;
    private final AvatarRepository avatarRepository;
    private final AvatarImageRepository avatarImageRepository;
    private final AvatarPolicy avatarPolicy;
    private final Clock clock;

    public AvatarService(UserRepository userRepository, AvatarRepository avatarRepository,
                         AvatarImageRepository avatarImageRepository, AvatarPolicy avatarPolicy, Clock clock) {
        this.userRepository = userRepository;
        this.avatarRepository = avatarRepository;
        this.avatarImageRepository = avatarImageRepository;
        this.avatarPolicy = avatarPolicy;
        this.clock = clock;
    }

    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    @DeniedMessage("You can only update your own account")
    @LogEvent("Set the profile picture of user #{#id} (#{#result.avatar.mediaType}, #{#result.avatar.sizeBytes} bytes)")
    public UserResponse upload(long id, byte[] data) {
        ImageType type = avatarPolicy.check(data);
        User user = find(id);

        Avatar avatar = avatarRepository.save(new Avatar(type, data.length, clock.instant()));
        avatarImageRepository.save(new AvatarImage(avatar, data));
        user.setAvatar(avatar);                       // the old picture, if any, is now an orphan: deleted
        userRepository.saveAndFlush(user);            // write now, so the response has the new updatedAt
        return UserMapper.toResponse(user);
    }

    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    @DeniedMessage("You can only view your own account")
    @Transactional(readOnly = true)
    public AvatarContent get(long id) {
        Avatar avatar = requireAvatar(find(id), id);
        AvatarImage image = avatarImageRepository.findById(avatar.getId())
                .orElseThrow(() -> new AvatarNotFoundException(id));
        return new AvatarContent(avatar.getType().mediaType(), image.getData());
    }

    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    @DeniedMessage("You can only update your own account")
    @LogEvent("Removed the profile picture of user #{#id}")
    public void delete(long id) {
        User user = find(id);
        requireAvatar(user, id);
        user.setAvatar(null);                         // orphan: deleted at commit
    }

    private User find(long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }

    private static Avatar requireAvatar(User user, long id) {
        if (!user.hasAvatar()) {
            throw new AvatarNotFoundException(id);
        }
        return user.getAvatar();
    }
}
