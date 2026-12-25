package com.scholarshare.scholarshare_backend.entities;

import jakarta.persistence.*;
import lombok.*;

/**
 * The research document bytes, kept in their own table so loading a ResearchFile (lists, details,
 * edits) never loads a file of up to 10 MB. Only download and upload touch this table.
 * One-to-one with {@link ResearchFile}: this table's primary key is also the foreign key to ResearchFile.
 */
@Entity
@Table(name = "research_file_contents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResearchFileContent {

    /** Same value as the owning ResearchFile's id (filled in automatically by @MapsId). */
    @Id
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "research_file_id")
    private ResearchFile researchFile;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] data;
}
