package dev.javademo.dao.domain;

import java.time.LocalDateTime;

public class Roadshow {
    private Long id;
    private final String title;
    private final String organizerCode;
    private final LocalDateTime startsAt;

    public Roadshow(Long id, String title, String organizerCode, LocalDateTime startsAt) {
        this.id = id;
        this.title = title;
        this.organizerCode = organizerCode;
        this.startsAt = startsAt;
    }

    public Long getId() {
        return id;
    }

    // 主键由数据库生成，MyBatis 在插入后用这个 setter 回填。
    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public String getOrganizerCode() {
        return organizerCode;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }
}
