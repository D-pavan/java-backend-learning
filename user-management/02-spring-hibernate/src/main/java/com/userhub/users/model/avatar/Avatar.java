package com.userhub.users.model.avatar;

import java.time.Instant;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** Picture metadata. The bytes are in AvatarImage, so user lists never load images. */
@Entity
@Table(name = "avatars")
public class Avatar {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "image type is required")
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "image_type", nullable = false, length = 10)
    private ImageType type;

    @Positive(message = "image size must be positive")
    @Column(name = "size_bytes", nullable = false)
    private int sizeBytes;

    @NotNull(message = "upload time is required")
    @Column(name = "uploaded_at", nullable = false)
    private Instant uploadedAt;

    protected Avatar() {
    }

    public Avatar(ImageType type, int sizeBytes, Instant uploadedAt) {
        this.type = Objects.requireNonNull(type, "type");
        this.sizeBytes = sizeBytes;
        this.uploadedAt = Objects.requireNonNull(uploadedAt, "uploadedAt");
    }

    public Long getId() {
        return id;
    }

    public ImageType getType() {
        return type;
    }

    public int getSizeBytes() {
        return sizeBytes;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Avatar other && id != null && id.equals(other.getId()));
    }

    @Override
    public int hashCode() {
        return Avatar.class.hashCode();
    }

    @Override
    public String toString() {
        return "Avatar{id=" + id + ", " + type + ", " + sizeBytes + " bytes}";
    }
}
