package org.openats.infrastructure.security;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;
import org.mybatis.spring.SqlSessionTemplate;
import org.openats.infrastructure.config.MybatisPlusConfig;
import org.openats.infrastructure.security.authorization.PermissionChecker;
import org.openats.modules.notification.message.controller.MessageController;
import org.openats.modules.notification.message.dto.MessageQueryDTO;
import org.openats.modules.notification.message.mapper.MessageMapper;
import org.openats.modules.notification.message.repository.MessageRepository;
import org.openats.modules.notification.message.service.MessageService;
import org.openats.modules.notification.message.vo.MessageVO;
import org.openats.modules.permission.api.StaffTestIdentity;
import org.openats.modules.system.table.controller.TableColumnController;
import org.openats.modules.system.table.dto.TableColumnItemDTO;
import org.openats.modules.system.table.dto.TableColumnUpdateDTO;
import org.openats.modules.system.table.mapper.TableColumnMapper;
import org.openats.modules.system.table.service.TableColumnService;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;

/** Real controllers, services and mapper XML. Read back committed rows independently of MyBatis. */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PersonalDataPostgresTest {
    private IsolatedPostgres postgres;
    private final AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();
    private JdbcTemplate db;

    @BeforeAll
    void setUp(@TempDir Path temp) throws Exception {
        postgres = new IsolatedPostgres(temp);
        var source = postgres.start();
        db = new JdbcTemplate(source);
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(source);
        factory.setPlugins(new MybatisPlusConfig().paginationInterceptor());
        factory.setMapperLocations(new ClassPathResource("mapper/notification/message/MessageMapper.xml"),
                new ClassPathResource("mapper/system/table/TableColumnMapper.xml"));
        var session = new SqlSessionTemplate(factory.getObject());
        context.registerBean(MessageMapper.class, () -> session.getMapper(MessageMapper.class));
        context.registerBean(TableColumnMapper.class, () -> session.getMapper(TableColumnMapper.class));
        context.register(PermissionChecker.class, MessageRepository.class, MessageService.class,
                MessageController.class, TableColumnService.class, TableColumnController.class);
        context.refresh();
    }

    @AfterEach
    void clearIdentity() {
        StaffTestIdentity.clear();
    }

    @AfterAll
    void tearDown() throws Exception {
        try {
            context.close();
        } finally {
            if (postgres != null) postgres.close();
        }
    }

    @Test
    void inboxIsScopedToRecipientAndType() {
        var inbox = context.getBean(MessageController.class);
        db.update("""
                INSERT INTO t_message (message_id, message_type, receiver_user_type, receiver_user_id, title, content)
                VALUES (71, 1, 1, 201, 'A', 'one'), (72, 1, 1, 302, 'B', 'two'),
                       (73, 1, 9, 201, 'Other type', 'three'), (74, 1, 1, 201, 'A', 'four')
                """);
        StaffTestIdentity.login(201, false, null);
        assertEquals(List.of(74L, 71L), inboxIds(inbox, 302L));
        assertEquals(2L, inbox.getUnreadCount().getData());

        // The endpoint intentionally returns OK when no row belongs to the caller.
        var before = messages();
        assertTrue(inbox.updateReadFlag(72L).getOk());
        assertTrue(inbox.updateReadFlag(73L).getOk());
        assertEquals(before, messages());

        assertTrue(inbox.updateReadFlag(71L).getOk());
        assertEquals(1L, inbox.getUnreadCount().getData());
        assertEquals(List.of(71L), db.queryForList(
                "SELECT message_id FROM t_message WHERE read_flag AND read_time IS NOT NULL", Long.class));
        var after = messages();
        assertEquals(before.subList(1, 4), after.subList(1, 4));
        assertTrue(inbox.updateReadFlag(71L).getOk());
        assertEquals(after, messages());

        StaffTestIdentity.login(302, true, null);
        assertEquals(List.of(72L), inboxIds(inbox, 201L));
        assertEquals(1L, inbox.getUnreadCount().getData());
        assertTrue(inbox.updateReadFlag(74L).getOk());
        assertEquals(after, messages());
        assertTrue(inbox.updateReadFlag(72L).getOk());
        assertEquals(0L, inbox.getUnreadCount().getData());
    }

    private static List<Long> inboxIds(MessageController inbox, long otherId) {
        var query = new MessageQueryDTO();
        query.setPageNum(1L);
        query.setPageSize(10L);
        query.setReceiverUserType(9);
        query.setReceiverUserId(otherId);
        return inbox.query(query).getData().getList().stream().map(MessageVO::getMessageId).toList();
    }

    private List<Map<String, Object>> messages() {
        // xmin also detects a redundant UPDATE within the same timestamp second.
        return db.queryForList("SELECT xmin::text, * FROM t_message ORDER BY message_id");
    }

    @Test
    void columnPreferencesAreScopedToEmployeeAndTable() {
        var table = context.getBean(TableColumnController.class);
        StaffTestIdentity.login(201, false, null);
        save(table, 12, "first");
        save(table, 13, "other-table");
        var original = preferences();
        assertEquals(List.of("first", "other-table"), keys());

        StaffTestIdentity.login(302, true, null);
        assertNull(table.getColumns(12).getData());
        assertTrue(table.deleteTableColumn(12).getOk());
        assertEquals(original, preferences());
        save(table, 12, "second");
        assertEquals(List.of("first", "other-table", "second"), keys());
        save(table, 12, "changed");
        assertEquals(List.of("first", "other-table", "changed"), keys());
        assertEquals(original, preferences().subList(0, 2));
        assertTrue(table.deleteTableColumn(12).getOk());
        assertEquals(original, preferences());

        StaffTestIdentity.login(201, false, null);
        assertTrue(table.getColumns(12).getData().contains("first"));
        assertTrue(table.deleteTableColumn(12).getOk());
        assertEquals(List.of(original.get(1)), preferences());
    }

    private static void save(TableColumnController table, int id, String key) {
        var column = new TableColumnItemDTO();
        column.setColumnKey(key);
        column.setShowFlag(true);
        column.setSort(1);
        var form = new TableColumnUpdateDTO();
        form.setTableId(id);
        form.setColumnList(List.of(column));
        assertTrue(table.updateTableColumn(form).getOk());
        assertTrue(table.getColumns(id).getData().contains(key));
    }

    private List<Map<String, Object>> preferences() {
        return db.queryForList("SELECT xmin::text, * FROM t_table_column ORDER BY user_id, table_id");
    }

    private List<String> keys() {
        return db.queryForList("""
                SELECT columns::jsonb -> 0 ->> 'columnKey'
                FROM t_table_column ORDER BY user_id, table_id
                """, String.class);
    }
}
