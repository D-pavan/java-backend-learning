package com.userhub.users.web.controller.avatar;

import java.io.IOException;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.userhub.users.config.properties.AvatarProperties;
import com.userhub.users.dto.avatar.response.AvatarContent;
import com.userhub.users.dto.user.response.UserResponse;
import com.userhub.users.exception.request.RequestTooLargeException;
import com.userhub.users.service.avatar.AvatarService;

/** Raw image body in, raw bytes out. The type is detected from the bytes. */
@RestController
@RequestMapping("/api/users/{id}/avatar")
public class AvatarController {

    private final AvatarService avatarService;
    private final AvatarProperties properties;

    public AvatarController(AvatarService avatarService, AvatarProperties properties) {
        this.avatarService = avatarService;
        this.properties = properties;
    }

    @PutMapping
    public UserResponse upload(@PathVariable long id, HttpServletRequest request) throws IOException {
        return avatarService.upload(id, readBody(request));
    }

    // The avatar URL carries ?v=<upload time>, so caching never serves a stale picture.
    @GetMapping
    public ResponseEntity<byte[]> get(@PathVariable long id) {
        AvatarContent avatar = avatarService.get(id);
        byte[] data = avatar.data();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(avatar.mediaType()))
                .contentLength(data.length)
                .cacheControl(CacheControl.maxAge(properties.cacheMaxAge()).cachePrivate())
                .header("Content-Disposition", ContentDisposition.inline().build().toString())
                .body(data);
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@PathVariable long id) {
        avatarService.delete(id);
        return ResponseEntity.noContent().build();
    }

    // Reads at most max-size + 1 bytes; @RequestBody byte[] would buffer any size.
    private byte[] readBody(HttpServletRequest request) throws IOException {
        long max = properties.maxSize().toBytes();
        if (request.getContentLengthLong() > max) {
            throw new RequestTooLargeException(max);
        }
        byte[] data = request.getInputStream().readNBytes(Math.toIntExact(max + 1));
        if (data.length > max) {
            throw new RequestTooLargeException(max);
        }
        return data;
    }
}
