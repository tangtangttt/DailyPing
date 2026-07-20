package com.dailyping.model;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 家庭：一个子女对应一个家庭，可包含多位父母。
 */
@Data
@Entity
public class Family {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 子女昵称（父母端页面会显示「给 XXX 报平安」） */
    @Column(nullable = false)
    private String childName;

    /** 子女联系方式（可选，用于温馨提醒复制文案） */
    private String childContact;

    /** 家庭访问Token（用于子女端访问 /home/{token}） */
    @Column(nullable = false, unique = true)
    private String accessToken;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "family", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Parent> parents = new ArrayList<>();
}
