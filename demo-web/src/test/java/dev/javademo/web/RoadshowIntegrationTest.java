package dev.javademo.web;

import dev.javademo.api.CreateRoadshowRequest;
import dev.javademo.service.RoadshowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataAccessException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RoadshowIntegrationTest {
    private static final String ROADSHOWS = "/api/roadshows";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RoadshowService roadshows;

    @Test
    void listsRoadshowsAndTreatsLikeWildcardsAsText() throws Exception {
        mvc.perform(get(ROADSHOWS).param("keyword", "JAVA").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].title").value("Java 27 Roadshow"))
                .andExpect(jsonPath("$.data.total").value(1));
        mvc.perform(get(ROADSHOWS).param("keyword", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items").isEmpty());
    }

    @Test
    void createsRoadshowAndCommitsItsAuditEntry() throws Exception {
        String location = mvc.perform(post(ROADSHOWS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"  Release Roadshow  ","organizerCode":"engineering","startsAt":"2027-02-02T10:00:00"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.data.title").value("Release Roadshow"))
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.title").value("Release Roadshow"));

        long id = Long.parseLong(location.substring(ROADSHOWS.length() + 1));
        assertThat(jdbc.queryForObject("SELECT event_type FROM roadshow_audit WHERE roadshow_id = ?",
                String.class, id)).isEqualTo("CREATED");
    }

    @Test
    void validatesInputsAndReportsMissingRows() throws Exception {
        mvc.perform(post(ROADSHOWS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"title":"","organizerCode":"engineering","startsAt":"2027-02-02T10:00:00"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        mvc.perform(get(ROADSHOWS).param("page", "0")).andExpect(status().isBadRequest());
        mvc.perform(get(ROADSHOWS + "/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ROADSHOW_NOT_FOUND"));
    }

    @Test
    void rollsBackRoadshowWhenAuditInsertFails() {
        // 让第二条真实 SQL 失败，检验第一条 INSERT 是否随事务回滚。
        jdbc.execute("ALTER TABLE roadshow_audit RENAME COLUMN event_type TO unavailable_event_type");
        try {
            var request = new CreateRoadshowRequest("Rollback Roadshow", "engineering",
                    LocalDateTime.of(2027, 2, 2, 10, 0));
            assertThatThrownBy(() -> roadshows.create(request)).isInstanceOf(DataAccessException.class);
        } finally {
            jdbc.execute("ALTER TABLE roadshow_audit RENAME COLUMN unavailable_event_type TO event_type");
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM roadshow WHERE title = ?", Long.class,
                "Rollback Roadshow")).isZero();
    }
}
