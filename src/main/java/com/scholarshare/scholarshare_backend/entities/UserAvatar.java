package com.scholarshare.scholarshare_backend.entities;

import jakarta.persistence.*;
import lombok.*;

/**
 * The profile photo bytes, kept out of "users" so the user lookup on every request never loads a blob.
 * One-to-one with {@link User}: this table's primary key is also the foreign key to User.
 */
@Entity
@Table(name = "user_avatars")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserAvatar {

    /** Same value as the owning User's id (filled in automatically by @MapsId). */
    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;
}
