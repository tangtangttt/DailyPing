package com.dailyping.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 父母（长辈）：每个长辈独立二维码。
 */
@Data
@Entity
public class Parent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "family_id", nullable = false)
    private Family family;

    /** 称呼：如「张妈妈」「张爸爸」 */
    @Column(nullable = false)
    private String name;

    /** 关系：MOTHER / FATHER / OTHER */
    @Column(nullable = false)
    private String relation;

    /** 打卡Token，作为二维码内容的一部分，扫码后直接识别身份 */
    @Column(nullable = false, unique = true)
    private String checkinToken;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Checkin> checkins = new ArrayList<>();
}
