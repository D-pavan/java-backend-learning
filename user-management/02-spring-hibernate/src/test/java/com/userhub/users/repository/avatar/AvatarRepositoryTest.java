package com.userhub.users.repository.avatar;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import com.userhub.users.model.avatar.Avatar;
import com.userhub.users.model.avatar.AvatarImage;
import com.userhub.users.model.avatar.ImageType;
import com.userhub.users.model.user.Role;
import com.userhub.users.model.user.User;
import com.userhub.users.repository.user.UserRepository;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AvatarRepositoryTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3};

    @Autowired
    private AvatarRepository avatars;

    @Autowired
    private AvatarImageRepository images;

    @Autowired
    private UserRepository users;

    @Autowired
    private TestEntityManager em;

    @Test
    void imageSharesTheAvatarsIdAndKeepsItsBytes() {
        Instant uploadedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        Avatar avatar = avatars.save(new Avatar(ImageType.PNG, PNG.length, uploadedAt));
        images.save(new AvatarImage(avatar, PNG));
        flushAndClear();

        AvatarImage image = images.findById(avatar.getId()).orElseThrow();
        assertThat(image.getId()).isEqualTo(avatar.getId());
        assertThat(image.getData()).isEqualTo(PNG);

        Avatar loaded = avatars.findById(avatar.getId()).orElseThrow();
        assertThat(loaded.getType()).isEqualTo(ImageType.PNG);
        assertThat(loaded.getSizeBytes()).isEqualTo(PNG.length);
        assertThat(loaded.getUploadedAt()).isEqualTo(uploadedAt);
    }

    @Test
    void deletingAnAvatarDeletesItsImageAndUnlinksTheUser() {
        Avatar avatar = avatars.save(new Avatar(ImageType.PNG, PNG.length, Instant.now()));
        images.save(new AvatarImage(avatar, PNG));
        User ann = new User("Ann", "ann@example.com", "hash", Role.USER);
        ann.setAvatar(avatar);
        long userId = users.save(ann).getId();
        long avatarId = avatar.getId();
        flushAndClear();

        avatars.deleteById(avatarId);
        flushAndClear();

        assertThat(images.findById(avatarId)).isEmpty();                          // ON DELETE CASCADE
        assertThat(users.findById(userId).orElseThrow().getAvatar()).isNull();   // ON DELETE SET NULL
    }

    private void flushAndClear() {
        em.flush();
        em.clear();
    }
}
