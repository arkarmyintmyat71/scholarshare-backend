package com.scholarshare.scholarshare_backend.entities;

import jakarta.persistence.*;
import lombok.*;

/**
 * The category photo bytes, kept in their own table so the category list never loads them.
 * One-to-one with {@link Category}: this table's primary key is also the foreign key to Category.
 */
@Entity
@Table(name = "category_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoryImage {

    /** Same value as the owning Category's id (filled in automatically by @MapsId). */
    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "category_id")
    private Category category;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;
}
