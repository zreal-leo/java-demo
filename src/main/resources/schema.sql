CREATE TABLE roadshow (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    organizer_code VARCHAR(32) NOT NULL,
    starts_at DATETIME(3) NOT NULL
);

CREATE TABLE roadshow_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    roadshow_id BIGINT NOT NULL,
    event_type VARCHAR(40) NOT NULL,
    FOREIGN KEY (roadshow_id) REFERENCES roadshow (id)
);
