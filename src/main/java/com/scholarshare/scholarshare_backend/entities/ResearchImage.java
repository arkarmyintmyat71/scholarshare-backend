package com.scholarshare.scholarshare_backend.entities;

import jakarta.persistence.*;
import lombok.*;

/**
 * The research cover picture bytes, kept in their own table so research lists never load them.
 * One-to-one with {@link ResearchFile}: this table's primary key is also the foreign key to ResearchFile.
 */
@Entity
@Table(name = "research_images")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResearchImage {

    /** Same value as the owning ResearchFile's id (filled in automatically by @MapsId). */
    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "research_file_id")
    private ResearchFile researchFile;

    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;
}
