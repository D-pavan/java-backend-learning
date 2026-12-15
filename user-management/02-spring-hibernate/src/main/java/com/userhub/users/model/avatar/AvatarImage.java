package com.userhub.users.model.avatar;

import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Entity
@Table(name = "avatar_images")
public class AvatarImage {

    @Id
    private Long id;

    // Same id as its avatar; removed with it by ON DELETE CASCADE.
    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "avatar_id")
    private Avatar avatar;

    @NotNull(message = "image is required")
    @Size(min = 1, message = "image is required")
    @Lob
    @Column(nullable = false, columnDefinition = "mediumblob")
    private byte[] data;

    protected AvatarImage() {
    }

    public AvatarImage(Avatar avatar, byte[] data) {
        this.avatar = Objects.requireNonNull(avatar, "avatar");
        this.data = Objects.requireNonNull(data, "data").clone();
    }

    public Long getId() {
        return id;
    }

    public Avatar getAvatar() {
        return avatar;
    }

    public byte[] getData() {
        return data.clone();
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof AvatarImage other && id != null && id.equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return AvatarImage.class.hashCode();
    }

    @Override
    public String toString() {
        return "AvatarImage{avatarId=" + id + ", " + data.length + " bytes}";
    }
}
