package com.zhitu.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * 启动时的数据库结构自检。
 *
 * 背景：数据库结构落后于代码时（例如新增了 skill_assessment 列，
 * 但用户只重启了后端、没有重新执行 schema.sql），
 * 所有涉及该表的查询都会抛 "Unknown column"，用户看到的是一大段看不懂的 SQL 报错。
 *
 * 这里把问题消灭在启动阶段：检测并补齐缺失的列，并打印清晰日志。
 * 只处理「新增列」这一类向后兼容的变更；更复杂的迁移仍以 database/schema.sql 为准。
 */
@Component
@Order(1)
public class SchemaMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SchemaMigration.class);

    /**
     * 表名 / 列名 / 列定义，与 database/schema.sql 的幂等迁移段保持一致。
     * 后续再加字段时，两处都补上即可。
     */
    private static final String[][] REQUIRED_COLUMNS = {
        {"student_profile", "skill_assessment", "TEXT"},
        {"user_settings", "api_key", "VARCHAR(255)"},
        {"user_settings", "api_url", "VARCHAR(255)"},
        {"user_settings", "model", "VARCHAR(100)"},
        {"notification", "is_read", "TINYINT(1) DEFAULT 0"},
        {"growth_record", "evidence_url", "VARCHAR(500)"},
        {"competition", "recommend_days", "INT DEFAULT 30"},
        {"study_plan", "source", "VARCHAR(16) DEFAULT 'AI'"}
    };

    private static final String CREATE_STUDY_CHECKIN =
        "CREATE TABLE IF NOT EXISTS study_checkin ("
        + "id BIGINT NOT NULL AUTO_INCREMENT,"
        + "user_id BIGINT NOT NULL,"
        + "course_id BIGINT,"
        + "content TEXT,"
        + "minutes INT DEFAULT 0,"
        + "created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
        + "PRIMARY KEY (id))";

    private static final String CREATE_COMPETITION_PLAN =
        "CREATE TABLE IF NOT EXISTS competition_plan ("
        + "id BIGINT NOT NULL AUTO_INCREMENT,"
        + "user_id BIGINT NOT NULL,"
        + "competition_id BIGINT NOT NULL,"
        + "competition_name VARCHAR(200),"
        + "grade VARCHAR(20) NOT NULL,"
        + "created_at DATETIME DEFAULT CURRENT_TIMESTAMP,"
        + "PRIMARY KEY (id),"
        + "UNIQUE KEY competition_plan__uk_user_comp (user_id, competition_id))";

    private final DataSource dataSource;

    public SchemaMigration(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public void run(ApplicationArguments args) {
        try (Connection conn = dataSource.getConnection()) {
            int added = 0;
            for (String[] column : REQUIRED_COLUMNS) {
                String table = column[0];
                String name = column[1];
                if (!tableExists(conn, table) || columnExists(conn, table, name)) {
                    continue;
                }
                try (Statement statement = conn.createStatement()) {
                    statement.executeUpdate("ALTER TABLE `" + table + "` ADD COLUMN `" + name + "` " + column[2]);
                    log.warn("数据库缺少列 {}.{}，已自动补齐", table, name);
                    added++;
                }
            }
            if (added > 0) {
                log.warn("本次启动共自动补齐 {} 个缺失的列。"
                       + "建议同时更新 database/schema.sql 以便其它环境保持一致。", added);
            } else {
                log.info("数据库结构自检通过");
            }
            ensureStudyCheckin(conn);
            ensureCompetitionPlan(conn);
        } catch (Exception e) {
            // 自检失败不应阻止应用启动：数据库连不上时，
            // 业务查询会给出更具体、更易定位的错误
            log.warn("数据库结构自检未完成：{}", e.getMessage());
        }
    }

    /**
     * 学习打卡流水表：老版本只有 learning_record（按课程累计，会覆盖内容），
     * 升级后新增 study_checkin 保存每一次打卡。这里负责建表，并把已有学习记录
     * 回填成流水，保证老用户升级后页面立刻能看到历史打卡。
     */
    private void ensureStudyCheckin(Connection conn) {
        try (Statement statement = conn.createStatement()) {
            statement.executeUpdate(CREATE_STUDY_CHECKIN);
        } catch (Exception e) {
            log.warn("创建 study_checkin 表失败：{}", e.getMessage());
            return;
        }
        try (Statement statement = conn.createStatement();
             ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM study_checkin")) {
            if (rs.next() && rs.getLong(1) > 0) {
                return;
            }
        } catch (Exception e) {
            log.warn("统计 study_checkin 失败：{}", e.getMessage());
            return;
        }
        boolean hasLearningRecord;
        try {
            hasLearningRecord = tableExists(conn, "learning_record");
        } catch (Exception e) {
            log.warn("检查 learning_record 表失败：{}", e.getMessage());
            return;
        }
        if (!hasLearningRecord) {
            return;
        }
        List<Object[]> rows = new ArrayList<>();
        try (Statement statement = conn.createStatement();
             ResultSet rs = statement.executeQuery(
                 "SELECT user_id, course_id, notes, study_minutes, created_at FROM learning_record ORDER BY id")) {
            while (rs.next()) {
                rows.add(new Object[]{
                    rs.getLong("user_id"),
                    rs.getObject("course_id"),
                    rs.getString("notes"),
                    rs.getInt("study_minutes"),
                    rs.getTimestamp("created_at")
                });
            }
        } catch (Exception e) {
            log.warn("读取 learning_record 失败：{}", e.getMessage());
            return;
        }
        if (rows.isEmpty()) {
            return;
        }
        String sql = "INSERT INTO study_checkin (user_id, course_id, content, minutes, created_at) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            for (Object[] row : rows) {
                ps.setLong(1, (Long) row[0]);
                if (row[1] == null) {
                    ps.setNull(2, java.sql.Types.BIGINT);
                } else {
                    ps.setLong(2, ((Number) row[1]).longValue());
                }
                ps.setString(3, (String) row[2]);
                ps.setInt(4, ((Number) row[3]).intValue());
                if (row[4] == null) {
                    ps.setTimestamp(5, new java.sql.Timestamp(System.currentTimeMillis()));
                } else {
                    ps.setTimestamp(5, (java.sql.Timestamp) row[4]);
                }
                ps.addBatch();
            }
            ps.executeBatch();
            log.info("已将 {} 条历史学习记录回填为打卡流水（study_checkin）", rows.size());
        } catch (Exception e) {
            log.warn("回填 study_checkin 失败：{}", e.getMessage());
        }
    }

    /** 竞赛加入四年规划（按学年归档）表：老库升级时自动创建，已有数据不受影响 */
    private void ensureCompetitionPlan(Connection conn) {
        try (Statement statement = conn.createStatement()) {
            statement.executeUpdate(CREATE_COMPETITION_PLAN);
        } catch (Exception e) {
            log.warn("创建 competition_plan 表失败：{}", e.getMessage());
        }
    }

    private boolean tableExists(Connection conn, String table) throws Exception {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getTables(conn.getCatalog(), null, table, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private boolean columnExists(Connection conn, String table, String column) throws Exception {
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet rs = meta.getColumns(conn.getCatalog(), null, table, column)) {
            return rs.next();
        }
    }
}
